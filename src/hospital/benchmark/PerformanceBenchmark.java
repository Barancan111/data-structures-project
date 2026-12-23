package hospital.benchmark;

import edu.princeton.cs.algs4.Stopwatch;
import hospital.core.SimulationEngine;
import hospital.core.SimulationResult;
import hospital.io.PatientDatasetGenerator;
import hospital.model.Patient;
import hospital.model.PatientComparator;
import hospital.structures.Algs4MinPQAdapter;
import hospital.structures.BinaryHeapPriorityQueue;
import hospital.structures.FifoPatientQueue;
import hospital.structures.PatientQueue;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Empirical performance evaluation for the Hospital Patient Priority Management System.
 *
 * <p>For several dataset sizes N the benchmark measures (median of repeated trials):
 * <ul>
 *   <li>insert-all and remove-all time of the student's {@link BinaryHeapPriorityQueue};</li>
 *   <li>insert-all and remove-all time of the library {@link Algs4MinPQAdapter};</li>
 *   <li>add-all and remove-all time of the FIFO {@link FifoPatientQueue};</li>
 *   <li>the time of a complete priority-policy simulation and a complete FIFO simulation;</li>
 *   <li>the number of comparator calls made by the student's heap (to verify O(log n)
 *       comparisons per operation and O(n log n) overall).</li>
 * </ul>
 *
 * <p>Timing uses the algs4 {@link Stopwatch}, whose resolution is one millisecond. To get
 * meaningful numbers for small and medium N, every measurement is repeated several times
 * inside one stopwatch window (the number of repetitions is chosen so that roughly
 * {@value #TARGET_WORK} queue operations are executed), and the elapsed time is divided by
 * the number of repetitions. The reported value is the median over all trials.</p>
 *
 * <p>Results are printed as a table and written to {@code results/benchmark_results.csv}.</p>
 */
public final class PerformanceBenchmark {

    public static final int[] DEFAULT_SIZES = {1_000, 2_000, 4_000, 8_000, 16_000, 32_000, 64_000};
    public static final int DEFAULT_TRIALS = 5;
    public static final String DEFAULT_OUTPUT = "results/benchmark_results.csv";

    /** Target number of element operations per measurement window (n * repeats). */
    static final int TARGET_WORK = 120_000;
    static final int MAX_REPEATS = 250;

    private static final int WARMUP_PATIENTS = 2_000;
    private static final int WARMUP_REPETITIONS = 2;

    private PerformanceBenchmark() {
    }

    /** One benchmark row: median timings (milliseconds) for a dataset of size n. */
    public static final class Row {
        public final int n;
        public final double ownInsertMs;
        public final double ownRemoveMs;
        public final double algs4InsertMs;
        public final double algs4RemoveMs;
        public final double fifoAddMs;
        public final double fifoRemoveMs;
        public final double prioritySimulationMs;
        public final double fifoSimulationMs;
        public final long ownHeapComparisons;
        public final int repeats;

        Row(int n, double ownInsertMs, double ownRemoveMs, double algs4InsertMs, double algs4RemoveMs,
            double fifoAddMs, double fifoRemoveMs, double prioritySimulationMs, double fifoSimulationMs,
            long ownHeapComparisons, int repeats) {
            this.n = n;
            this.ownInsertMs = ownInsertMs;
            this.ownRemoveMs = ownRemoveMs;
            this.algs4InsertMs = algs4InsertMs;
            this.algs4RemoveMs = algs4RemoveMs;
            this.fifoAddMs = fifoAddMs;
            this.fifoRemoveMs = fifoRemoveMs;
            this.prioritySimulationMs = prioritySimulationMs;
            this.fifoSimulationMs = fifoSimulationMs;
            this.ownHeapComparisons = ownHeapComparisons;
            this.repeats = repeats;
        }
    }

    private static final class TrialResult {
        double ownInsertMs;
        double ownRemoveMs;
        double algs4InsertMs;
        double algs4RemoveMs;
        double fifoAddMs;
        double fifoRemoveMs;
        double prioritySimulationMs;
        double fifoSimulationMs;
        long ownHeapComparisons;
    }

    /**
     * Runs the benchmark.
     *
     * @param sizes     dataset sizes N (each must be >= 1)
     * @param trials    number of timed repetitions per size (median is reported; must be >= 1)
     * @param csvOutput optional CSV output path; may be null
     * @param out       stream for the console table; may be null to suppress output
     * @return one row per requested size
     */
    public static List<Row> run(int[] sizes, int trials, Path csvOutput, PrintStream out) {
        if (sizes == null || sizes.length == 0) {
            throw new IllegalArgumentException("At least one dataset size is required.");
        }
        for (int size : sizes) {
            if (size < 1) {
                throw new IllegalArgumentException("Dataset sizes must be positive: " + size);
            }
        }
        if (trials < 1) {
            throw new IllegalArgumentException("Number of trials must be at least 1: " + trials);
        }

        if (out != null) {
            out.println("Warming up the JVM (" + WARMUP_REPETITIONS + " x " + WARMUP_PATIENTS + " patients) ...");
        }
        List<Patient> warmupPatients = PatientDatasetGenerator.generate(WARMUP_PATIENTS, 1L);
        for (int i = 0; i < WARMUP_REPETITIONS; i++) {
            runTrial(warmupPatients, 1);
        }

        List<Row> rows = new ArrayList<>(sizes.length);
        for (int n : sizes) {
            List<Patient> patients = PatientDatasetGenerator.generate(n, 2026L);
            int repeats = repeatsFor(n);
            double[] ownInsert = new double[trials];
            double[] ownRemove = new double[trials];
            double[] algs4Insert = new double[trials];
            double[] algs4Remove = new double[trials];
            double[] fifoAdd = new double[trials];
            double[] fifoRemove = new double[trials];
            double[] prioritySim = new double[trials];
            double[] fifoSim = new double[trials];
            long[] comparisons = new long[trials];

            for (int t = 0; t < trials; t++) {
                TrialResult result = runTrial(patients, repeats);
                ownInsert[t] = result.ownInsertMs;
                ownRemove[t] = result.ownRemoveMs;
                algs4Insert[t] = result.algs4InsertMs;
                algs4Remove[t] = result.algs4RemoveMs;
                fifoAdd[t] = result.fifoAddMs;
                fifoRemove[t] = result.fifoRemoveMs;
                prioritySim[t] = result.prioritySimulationMs;
                fifoSim[t] = result.fifoSimulationMs;
                comparisons[t] = result.ownHeapComparisons;
            }
            rows.add(new Row(n, median(ownInsert), median(ownRemove), median(algs4Insert), median(algs4Remove),
                    median(fifoAdd), median(fifoRemove), median(prioritySim), median(fifoSim),
                    median(comparisons), repeats));
        }

        if (out != null) {
            printTable(rows, trials, out);
        }
        if (csvOutput != null) {
            writeCsv(csvOutput, rows, trials);
            if (out != null) {
                out.println("Benchmark CSV written to " + csvOutput.toAbsolutePath());
            }
        }
        return rows;
    }

    /** Number of inner repetitions used to amortize the millisecond resolution of Stopwatch. */
    static int repeatsFor(int n) {
        int repeats = (TARGET_WORK + n - 1) / n;
        if (repeats < 1) {
            repeats = 1;
        }
        return Math.min(repeats, MAX_REPEATS);
    }

    private static TrialResult runTrial(List<Patient> patients, int repeats) {
        TrialResult result = new TrialResult();

        // 1) Student-written binary heap: time building, then time draining the built heaps.
        BinaryHeapPriorityQueue[] ownHeaps = new BinaryHeapPriorityQueue[repeats];
        Stopwatch watch = new Stopwatch();
        for (int r = 0; r < repeats; r++) {
            BinaryHeapPriorityQueue heap = new BinaryHeapPriorityQueue(new PatientComparator());
            for (Patient patient : patients) {
                heap.add(patient);
            }
            ownHeaps[r] = heap;
        }
        result.ownInsertMs = watch.elapsedTime() * 1000.0 / repeats;

        watch = new Stopwatch();
        long comparisons = 0;
        for (int r = 0; r < repeats; r++) {
            BinaryHeapPriorityQueue heap = ownHeaps[r];
            ownHeaps[r] = null;
            while (!heap.isEmpty()) {
                heap.removeNext();
            }
            comparisons = heap.getComparisons();
        }
        result.ownRemoveMs = watch.elapsedTime() * 1000.0 / repeats;
        result.ownHeapComparisons = comparisons;

        // 2) Library algs4 MinPQ through the same PatientQueue interface.
        Algs4MinPQAdapter[] libraryHeaps = new Algs4MinPQAdapter[repeats];
        watch = new Stopwatch();
        for (int r = 0; r < repeats; r++) {
            Algs4MinPQAdapter heap = new Algs4MinPQAdapter(new PatientComparator());
            for (Patient patient : patients) {
                heap.add(patient);
            }
            libraryHeaps[r] = heap;
        }
        result.algs4InsertMs = watch.elapsedTime() * 1000.0 / repeats;

        watch = new Stopwatch();
        for (int r = 0; r < repeats; r++) {
            Algs4MinPQAdapter heap = libraryHeaps[r];
            libraryHeaps[r] = null;
            while (!heap.isEmpty()) {
                heap.removeNext();
            }
        }
        result.algs4RemoveMs = watch.elapsedTime() * 1000.0 / repeats;

        // 3) Library algs4 Queue (FIFO).
        FifoPatientQueue[] fifoQueues = new FifoPatientQueue[repeats];
        watch = new Stopwatch();
        for (int r = 0; r < repeats; r++) {
            FifoPatientQueue queue = new FifoPatientQueue();
            for (Patient patient : patients) {
                queue.add(patient);
            }
            fifoQueues[r] = queue;
        }
        result.fifoAddMs = watch.elapsedTime() * 1000.0 / repeats;

        watch = new Stopwatch();
        for (int r = 0; r < repeats; r++) {
            FifoPatientQueue queue = fifoQueues[r];
            fifoQueues[r] = null;
            while (!queue.isEmpty()) {
                queue.removeNext();
            }
        }
        result.fifoRemoveMs = watch.elapsedTime() * 1000.0 / repeats;

        // 4) Full shift simulations (priority policy with the own heap vs. FIFO baseline).
        watch = new Stopwatch();
        int priorityTreated = 0;
        for (int r = 0; r < repeats; r++) {
            SimulationResult priorityRun = SimulationEngine.run(patients,
                    new BinaryHeapPriorityQueue(new PatientComparator()), "Priority benchmark");
            priorityTreated = priorityRun.getTreatedCount();
        }
        result.prioritySimulationMs = watch.elapsedTime() * 1000.0 / repeats;
        if (priorityTreated != patients.size()) {
            throw new IllegalStateException("Priority simulation did not treat every patient.");
        }

        watch = new Stopwatch();
        int fifoTreated = 0;
        for (int r = 0; r < repeats; r++) {
            SimulationResult fifoRun = SimulationEngine.run(patients, new FifoPatientQueue(), "FIFO benchmark");
            fifoTreated = fifoRun.getTreatedCount();
        }
        result.fifoSimulationMs = watch.elapsedTime() * 1000.0 / repeats;
        if (fifoTreated != patients.size()) {
            throw new IllegalStateException("FIFO simulation did not treat every patient.");
        }
        return result;
    }

    private static double median(double[] values) {
        double[] copy = Arrays.copyOf(values, values.length);
        Arrays.sort(copy);
        int middle = copy.length / 2;
        if (copy.length % 2 == 1) {
            return copy[middle];
        }
        return (copy[middle - 1] + copy[middle]) / 2.0;
    }

    private static long median(long[] values) {
        long[] copy = Arrays.copyOf(values, values.length);
        Arrays.sort(copy);
        int middle = copy.length / 2;
        if (copy.length % 2 == 1) {
            return copy[middle];
        }
        return (copy[middle - 1] + copy[middle]) / 2;
    }

    private static void printTable(List<Row> rows, int trials, PrintStream out) {
        out.println();
        out.println("BENCHMARK RESULTS - median of " + trials + " trial(s), times in milliseconds (ms)");
        out.println("Own = BinaryHeapPriorityQueue (student implementation); Alg = algs4 MinPQ; FIFO = algs4 Queue;");
        out.println("Each timing is the average over R inner repetitions (algs4 Stopwatch, 1 ms resolution).");
        out.println("OwnCmp = comparator calls made by the own heap for insert-all + remove-all of one run.");
        out.printf(Locale.ROOT, "%8s %7s %10s %10s %10s %10s %10s %10s %10s %10s %12s%n",
                "N", "R", "OwnIns", "OwnRem", "AlgIns", "AlgRem", "FIFOAdd", "FIFORem", "PQSim", "FIFOSim", "OwnCmp");
        for (Row row : rows) {
            out.printf(Locale.ROOT, "%8d %7d %10.4f %10.4f %10.4f %10.4f %10.4f %10.4f %10.4f %10.4f %12d%n",
                    row.n, row.repeats, row.ownInsertMs, row.ownRemoveMs, row.algs4InsertMs, row.algs4RemoveMs,
                    row.fifoAddMs, row.fifoRemoveMs, row.prioritySimulationMs, row.fifoSimulationMs,
                    row.ownHeapComparisons);
        }
    }

    private static void writeCsv(Path path, List<Row> rows, int trials) {
        try {
            Path absolute = path.toAbsolutePath();
            if (absolute.getParent() != null) {
                Files.createDirectories(absolute.getParent());
            }
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                writer.write("# median of " + trials + " trial(s); times in milliseconds");
                writer.newLine();
                writer.write("n,repeats,ownHeapInsertMs,ownHeapRemoveMs,algs4MinPQInsertMs,algs4MinPQRemoveMs,"
                        + "fifoQueueAddMs,fifoQueueRemoveMs,prioritySimulationMs,fifoSimulationMs,ownHeapComparisons");
                writer.newLine();
                for (Row row : rows) {
                    writer.write(String.format(Locale.ROOT,
                            "%d,%d,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%d%n",
                            row.n, row.repeats, row.ownInsertMs, row.ownRemoveMs, row.algs4InsertMs,
                            row.algs4RemoveMs, row.fifoAddMs, row.fifoRemoveMs, row.prioritySimulationMs,
                            row.fifoSimulationMs, row.ownHeapComparisons));
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not write benchmark CSV: " + exception.getMessage(), exception);
        }
    }

    /** Runs the default benchmark and writes {@code results/benchmark_results.csv}. */
    public static List<Row> runDefault(PrintStream out) {
        return run(DEFAULT_SIZES, DEFAULT_TRIALS, Paths.get(DEFAULT_OUTPUT), out);
    }

    public static void main(String[] args) {
        try {
            System.out.println("Running performance benchmark: N = " + Arrays.toString(DEFAULT_SIZES)
                    + ", trials = " + DEFAULT_TRIALS + ", inner target work = " + TARGET_WORK);
            long startNanos = System.nanoTime();
            runDefault(System.out);
            double totalSeconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;
            System.out.printf(Locale.ROOT, "Total benchmark wall-clock time: %.2f s%n", totalSeconds);
        } catch (RuntimeException exception) {
            System.err.println("Benchmark failed: " + exception.getMessage());
            System.exit(1);
        }
    }
}
