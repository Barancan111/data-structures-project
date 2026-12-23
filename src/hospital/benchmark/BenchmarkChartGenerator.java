package hospital.benchmark;

import hospital.core.ComparisonResult;
import hospital.core.PolicyComparison;
import hospital.core.SimulationResult;
import hospital.io.PatientCsvReader;
import hospital.model.Patient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Generates the SVG charts used in the technical report directly from real program output:
 * <ul>
 *   <li>{@code chart_wait_by_urgency.svg} - priority queue vs FIFO average waiting time per
 *       urgency level (computed with {@link PolicyComparison} on the bundled dataset);</li>
 *   <li>{@code chart_queue_processing.svg} - insert-all + remove-all time of the own binary
 *       heap, algs4 MinPQ and FIFO queue for growing N (from {@code benchmark_results.csv});</li>
 *   <li>{@code chart_simulation_time.svg} - end-to-end simulation time, priority vs FIFO;</li>
 *   <li>{@code chart_heap_comparisons.svg} - measured comparator calls of the own heap vs.
 *       the theoretical reference curve c * N * log2(N).</li>
 * </ul>
 *
 * <p>Usage: {@code BenchmarkChartGenerator [patientsCsv] [benchmarkCsv] [outputDirectory]}
 * <br>Defaults: {@code data/patients.csv}, {@code results/benchmark_results.csv}, {@code results}.</p>
 */
public final class BenchmarkChartGenerator {

    private static final String FONT = "Segoe UI, Arial, Helvetica, sans-serif";
    private static final String PRIORITY_COLOR = "#1f5fa8";
    private static final String FIFO_COLOR = "#e07b1a";
    private static final String OWN_COLOR = "#1f5fa8";
    private static final String ALGS4_COLOR = "#2e8b57";
    private static final String MEASURED_COLOR = "#1f5fa8";
    private static final String REFERENCE_COLOR = "#c0392b";
    private static final String GRID_COLOR = "#e3e6ea";
    private static final String AXIS_COLOR = "#3b3f45";
    private static final String TEXT_COLOR = "#22262b";
    private static final String MUTED_COLOR = "#5b6470";

    private static final int WIDTH = 960;
    private static final int HEIGHT = 560;
    private static final int PLOT_LEFT = 86;
    private static final int PLOT_RIGHT = 910;
    private static final int PLOT_TOP = 114;
    private static final int PLOT_BOTTOM = 474;

    private BenchmarkChartGenerator() {
    }

    /** One row of benchmark_results.csv (subset of columns used for charts). */
    static final class BenchmarkRow {
        int n;
        double ownInsertMs;
        double ownRemoveMs;
        double algs4InsertMs;
        double algs4RemoveMs;
        double fifoAddMs;
        double fifoRemoveMs;
        double prioritySimulationMs;
        double fifoSimulationMs;
        long ownHeapComparisons;

        double ownTotalMs() {
            return ownInsertMs + ownRemoveMs;
        }

        double algs4TotalMs() {
            return algs4InsertMs + algs4RemoveMs;
        }

        double fifoTotalMs() {
            return fifoAddMs + fifoRemoveMs;
        }
    }

    public static void main(String[] args) {
        try {
            Path patientsCsv = Paths.get(args.length >= 1 ? args[0] : "data/patients.csv");
            Path benchmarkCsv = Paths.get(args.length >= 2 ? args[1] : "results/benchmark_results.csv");
            Path outputDir = Paths.get(args.length >= 3 ? args[2] : "results");
            Files.createDirectories(outputDir);

            List<Patient> patients = PatientCsvReader.read(patientsCsv);
            ComparisonResult comparison = PolicyComparison.compare(patients);
            write(outputDir.resolve("chart_wait_by_urgency.svg"), waitByUrgencyChart(comparison));

            List<BenchmarkRow> rows = readBenchmarkCsv(benchmarkCsv);
            write(outputDir.resolve("chart_queue_processing.svg"), queueProcessingChart(rows));
            write(outputDir.resolve("chart_simulation_time.svg"), simulationTimeChart(rows));
            write(outputDir.resolve("chart_heap_comparisons.svg"), heapComparisonsChart(rows));

            System.out.println("Charts written to " + outputDir.toAbsolutePath());
            System.out.println("  chart_wait_by_urgency.svg   (N = " + patients.size() + " patients)");
            System.out.println("  chart_queue_processing.svg  (" + rows.size() + " dataset sizes)");
            System.out.println("  chart_simulation_time.svg   (" + rows.size() + " dataset sizes)");
            System.out.println("  chart_heap_comparisons.svg  (" + rows.size() + " dataset sizes)");
        } catch (IOException | RuntimeException exception) {
            System.err.println("Chart generation failed: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static void write(Path path, String svg) throws IOException {
        Files.write(path, svg.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------
    // Chart 1: average waiting time per urgency level
    // ------------------------------------------------------------------

    static String waitByUrgencyChart(ComparisonResult comparison) {
        SimulationResult priority = comparison.getPriorityResult();
        SimulationResult fifo = comparison.getFifoResult();

        double maxValue = 0.0;
        for (int level = Patient.MIN_URGENCY; level <= Patient.MAX_URGENCY; level++) {
            maxValue = Math.max(maxValue, priority.getAverageWait(level));
            maxValue = Math.max(maxValue, fifo.getAverageWait(level));
        }
        double yMax = niceCeiling(maxValue, 5);
        int tickCount = 5;

        StringBuilder sb = new StringBuilder();
        startSvg(sb, "Average waiting time by urgency level - priority queue vs FIFO",
                "Triage cuts waiting for critical and emergency patients; lower-urgency patients wait longer (intended trade-off).");
        legendItem(sb, 590, 72, PRIORITY_COLOR, "Priority queue (own binary heap)");
        legendItem(sb, 590, 87, FIFO_COLOR, "FIFO queue (algs4 Queue)");

        drawGrid(sb, 0, yMax, tickCount, "%.0f", "min");

        double left = PLOT_LEFT;
        double right = PLOT_RIGHT;
        double top = PLOT_TOP;
        double bottom = PLOT_BOTTOM;
        double plotWidth = right - left;
        double plotHeight = bottom - top;
        double groupWidth = plotWidth / 5.0;
        double barWidth = 54;
        double barGap = 10;

        for (int level = Patient.MIN_URGENCY; level <= Patient.MAX_URGENCY; level++) {
            double center = left + groupWidth * (level - 1 + 0.5);
            double pqValue = priority.getAverageWait(level);
            double fifoValue = fifo.getAverageWait(level);
            double pqHeight = plotHeight * pqValue / yMax;
            double fifoHeight = plotHeight * fifoValue / yMax;
            double pqX = center - barGap / 2 - barWidth;
            double fifoX = center + barGap / 2;

            append(sb, String.format(Locale.ROOT,
                    "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" fill=\"%s\" rx=\"2\"/>%n",
                    pqX, bottom - pqHeight, barWidth, pqHeight, PRIORITY_COLOR));
            append(sb, String.format(Locale.ROOT,
                    "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" fill=\"%s\" rx=\"2\"/>%n",
                    fifoX, bottom - fifoHeight, barWidth, fifoHeight, FIFO_COLOR));

            text(sb, pqX + barWidth / 2, bottom - pqHeight - 6, formatMinutes(pqValue), 12, "middle", "bold", TEXT_COLOR);
            text(sb, fifoX + barWidth / 2, bottom - fifoHeight - 6, formatMinutes(fifoValue), 12, "middle", "bold", TEXT_COLOR);

            text(sb, center, bottom + 20, urgencyTitle(level), 13, "middle", "bold", TEXT_COLOR);
            text(sb, center, bottom + 37, Patient.urgencyLabel(level), 12, "middle", "normal", MUTED_COLOR);
        }

        // X axis line
        append(sb, String.format(Locale.ROOT,
                "<line x1=\"%.1f\" y1=\"%.1f\" x2=\"%.1f\" y2=\"%.1f\" stroke=\"%s\" stroke-width=\"1.5\"/>%n",
                left, bottom, right, bottom, AXIS_COLOR));

        text(sb, 28, (top + bottom) / 2, "Average waiting time (minutes)", 13, "middle", "bold", MUTED_COLOR, -90);
        text(sb, (left + right) / 2, HEIGHT - 22, "Urgency level (1 = Critical ... 5 = Non-urgent)",
                13, "middle", "bold", MUTED_COLOR);
        text(sb, 40, HEIGHT - 6,
                "Dataset: " + comparison.getPriorityResult().getTreatedCount()
                        + " patients (data/patients.csv, seed 2026); one doctor; average waiting time = treatment start - arrival.",
                11, "start", "normal", MUTED_COLOR);
        endSvg(sb);
        return sb.toString();
    }

    private static String urgencyTitle(int level) {
        return "Level " + level;
    }

    // ------------------------------------------------------------------
    // Chart 2: queue processing time (insert + remove)
    // ------------------------------------------------------------------

    static String queueProcessingChart(List<BenchmarkRow> rows) {
        double[] own = new double[rows.size()];
        double[] algs4 = new double[rows.size()];
        double[] fifo = new double[rows.size()];
        double maxValue = 0.0;
        for (int i = 0; i < rows.size(); i++) {
            own[i] = rows.get(i).ownTotalMs();
            algs4[i] = rows.get(i).algs4TotalMs();
            fifo[i] = rows.get(i).fifoTotalMs();
            maxValue = Math.max(maxValue, Math.max(own[i], Math.max(algs4[i], fifo[i])));
        }
        double yMax = niceCeiling(maxValue, 5);

        StringBuilder sb = new StringBuilder();
        startSvg(sb, "Time to insert all N patients and remove them all",
                "Median of 5 trials, algs4 Stopwatch, times in milliseconds. FIFO is O(1) per operation; binary heaps are O(log N).");
        legendItem(sb, 420, 74, OWN_COLOR, "Own binary heap");
        legendItem(sb, 550, 74, ALGS4_COLOR, "algs4 MinPQ");
        legendItem(sb, 660, 74, FIFO_COLOR, "FIFO (algs4 Queue)");

        drawGrid(sb, 0, yMax, 5, "%.0f", "ms");
        drawSeries(sb, rows, fifo, yMax, FIFO_COLOR, -10, false, true);
        drawSeries(sb, rows, own, yMax, OWN_COLOR, -10, true, true);
        drawSeries(sb, rows, algs4, yMax, ALGS4_COLOR, -10, false, false);

        text(sb, 28, (PLOT_TOP + PLOT_BOTTOM) / 2, "Elapsed time (ms)", 13, "middle", "bold", MUTED_COLOR, -90);
        text(sb, (PLOT_LEFT + PLOT_RIGHT) / 2, HEIGHT - 22, "Number of patients N (logarithmic spacing, each step doubles N)",
                13, "middle", "bold", MUTED_COLOR);
        text(sb, 40, HEIGHT - 6,
                "Source: results/benchmark_results.csv. Measurement per point = median over trials of (insert-all time + remove-all time).",
                11, "start", "normal", MUTED_COLOR);
        endSvg(sb);
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Chart 3: end-to-end simulation time
    // ------------------------------------------------------------------

    static String simulationTimeChart(List<BenchmarkRow> rows) {
        double[] priority = new double[rows.size()];
        double[] fifo = new double[rows.size()];
        double maxValue = 0.0;
        for (int i = 0; i < rows.size(); i++) {
            priority[i] = rows.get(i).prioritySimulationMs;
            fifo[i] = rows.get(i).fifoSimulationMs;
            maxValue = Math.max(maxValue, Math.max(priority[i], fifo[i]));
        }
        double yMax = niceCeiling(maxValue, 5);

        StringBuilder sb = new StringBuilder();
        startSvg(sb, "End-to-end shift simulation time: priority queue vs FIFO queue",
                "Median of 5 trials, algs4 Stopwatch, times in milliseconds. Same patient stream and same simulation engine; only the waiting-room queue differs.");
        legendItem(sb, 560, 72, PRIORITY_COLOR, "Priority policy (own binary heap)");
        legendItem(sb, 560, 87, FIFO_COLOR, "FIFO policy (algs4 Queue)");

        drawGrid(sb, 0, yMax, 5, "%.0f", "ms");
        drawSeries(sb, rows, fifo, yMax, FIFO_COLOR, -26, false, true);
        drawSeries(sb, rows, priority, yMax, PRIORITY_COLOR, -10, true, true);

        text(sb, 28, (PLOT_TOP + PLOT_BOTTOM) / 2, "Elapsed time (ms)", 13, "middle", "bold", MUTED_COLOR, -90);
        text(sb, (PLOT_LEFT + PLOT_RIGHT) / 2, HEIGHT - 22, "Number of patients N (logarithmic spacing, each step doubles N)",
                13, "middle", "bold", MUTED_COLOR);
        text(sb, 40, HEIGHT - 6,
                "Source: results/benchmark_results.csv (columns prioritySimulationMs, fifoSimulationMs).",
                11, "start", "normal", MUTED_COLOR);
        endSvg(sb);
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Chart 4: comparator calls of the own heap vs. N log N
    // ------------------------------------------------------------------

    static String heapComparisonsChart(List<BenchmarkRow> rows) {
        double[] measured = new double[rows.size()];
        double[] reference = new double[rows.size()];
        double c = 0.0;
        double maxValue = 0.0;
        for (int i = 0; i < rows.size(); i++) {
            int n = rows.get(i).n;
            measured[i] = rows.get(i).ownHeapComparisons;
            c += measured[i] / (n * log2(n));
            maxValue = Math.max(maxValue, measured[i]);
        }
        c /= rows.size();
        for (int i = 0; i < rows.size(); i++) {
            int n = rows.get(i).n;
            reference[i] = c * n * log2(n);
            maxValue = Math.max(maxValue, reference[i]);
        }
        double yMax = niceCeiling(maxValue, 5);

        StringBuilder sb = new StringBuilder();
        startSvg(sb, "Own binary heap: measured comparator calls grow like N log N",
                "Comparator calls counted by BinaryHeapPriorityQueue for insert-all + remove-all, compared with the reference curve c * N * log2(N).");
        legendItem(sb, 560, 72, MEASURED_COLOR, "Measured comparator calls (own heap)");
        legendItem(sb, 560, 87, REFERENCE_COLOR, "Reference c * N * log2(N), c = " + formatDouble(c, 2));

        drawGrid(sb, 0, yMax, 5, "%.0f", "");
        append(sb, String.format(Locale.ROOT,
                "<polyline fill=\"none\" stroke=\"%s\" stroke-width=\"2.5\" stroke-dasharray=\"8 5\" points=\"%s\"/>%n",
                REFERENCE_COLOR, polylinePoints(rows, reference, yMax)));
        drawSeries(sb, rows, measured, yMax, MEASURED_COLOR, -12, true, true);

        text(sb, 28, (PLOT_TOP + PLOT_BOTTOM) / 2, "Comparator calls", 13, "middle", "bold", MUTED_COLOR, -90);
        text(sb, (PLOT_LEFT + PLOT_RIGHT) / 2, HEIGHT - 22, "Number of patients N (logarithmic spacing, each step doubles N)",
                13, "middle", "bold", MUTED_COLOR);
        text(sb, 40, HEIGHT - 6,
                "Source: results/benchmark_results.csv (column ownHeapComparisons). A near-constant ratio measured / (N log2 N) confirms O(N log N) total, O(log N) per operation.",
                11, "start", "normal", MUTED_COLOR);
        endSvg(sb);
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Drawing helpers
    // ------------------------------------------------------------------

    private static void startSvg(StringBuilder sb, String title, String subtitle) {
        append(sb, String.format(Locale.ROOT,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\" role=\"img\" aria-label=\"%s\">%n",
                WIDTH, HEIGHT, WIDTH, HEIGHT, escape(title)));
        append(sb, String.format(Locale.ROOT,
                "<rect x=\"0\" y=\"0\" width=\"%d\" height=\"%d\" fill=\"#ffffff\"/>%n", WIDTH, HEIGHT));
        append(sb, String.format(Locale.ROOT,
                "<rect x=\"0\" y=\"0\" width=\"%d\" height=\"6\" fill=\"%s\"/>%n", WIDTH, PRIORITY_COLOR));
        text(sb, 40, 38, title, 21, "start", "bold", TEXT_COLOR);
        // Simple wrap for long subtitles: split at " | " or just place as one line (font 12.5 fits 960px width).
        text(sb, 40, 62, subtitle, 12, "start", "normal", MUTED_COLOR);
    }

    private static void endSvg(StringBuilder sb) {
        append(sb, "</svg>");
    }

    private static void legendItem(StringBuilder sb, double x, double y, String color, String label) {
        append(sb, String.format(Locale.ROOT,
                "<rect x=\"%.1f\" y=\"%.1f\" width=\"14\" height=\"10\" fill=\"%s\" rx=\"2\"/>%n", x, y, color));
        text(sb, x + 20, y + 9, label, 12, "start", "normal", TEXT_COLOR);
    }

    /** Draws horizontal grid lines, y-axis tick labels and the vertical axis. */
    private static void drawGrid(StringBuilder sb, double yMin, double yMax, int tickCount, String numberFormat, String unit) {
        append(sb, String.format(Locale.ROOT,
                "<rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\" fill=\"#fbfcfd\" stroke=\"%s\" stroke-width=\"1\"/>%n",
                PLOT_LEFT, PLOT_TOP, PLOT_RIGHT - PLOT_LEFT, PLOT_BOTTOM - PLOT_TOP, GRID_COLOR));
        for (int i = 0; i <= tickCount; i++) {
            double value = yMin + (yMax - yMin) * i / tickCount;
            double y = PLOT_BOTTOM - (PLOT_BOTTOM - PLOT_TOP) * i / tickCount;
            append(sb, String.format(Locale.ROOT,
                    "<line x1=\"%d\" y1=\"%.1f\" x2=\"%d\" y2=\"%.1f\" stroke=\"%s\" stroke-width=\"1\"%s/>%n",
                    PLOT_LEFT, y, PLOT_RIGHT, y, GRID_COLOR, i == 0 ? " stroke-dasharray=\"none\"" : ""));
            String label = String.format(Locale.ROOT, numberFormat, value);
            text(sb, PLOT_LEFT - 10, y + 4, label, 11.5, "end", "normal", MUTED_COLOR);
        }
        append(sb, String.format(Locale.ROOT,
                "<line x1=\"%d\" y1=\"%d\" x2=\"%d\" y2=\"%d\" stroke=\"%s\" stroke-width=\"1.5\"/>%n",
                PLOT_LEFT, PLOT_TOP, PLOT_LEFT, PLOT_BOTTOM, AXIS_COLOR));
        // X axis baseline
        append(sb, String.format(Locale.ROOT,
                "<line x1=\"%d\" y1=\"%d\" x2=\"%d\" y2=\"%d\" stroke=\"%s\" stroke-width=\"1.5\"/>%n",
                PLOT_LEFT, PLOT_BOTTOM, PLOT_RIGHT, PLOT_BOTTOM, AXIS_COLOR));
        if (!unit.isEmpty()) {
            text(sb, PLOT_LEFT - 10, PLOT_TOP - 8, unit, 11, "end", "bold", MUTED_COLOR);
        }
    }

    private static double xForIndex(int index, int count) {
        if (count <= 1) {
            return (PLOT_LEFT + PLOT_RIGHT) / 2.0;
        }
        return PLOT_LEFT + (PLOT_RIGHT - PLOT_LEFT) * index / (double) (count - 1);
    }

    private static String polylinePoints(List<BenchmarkRow> rows, double[] values, double yMax) {
        StringBuilder points = new StringBuilder();
        double plotHeight = PLOT_BOTTOM - PLOT_TOP;
        for (int i = 0; i < rows.size(); i++) {
            double x = xForIndex(i, rows.size());
            double y = PLOT_BOTTOM - plotHeight * values[i] / yMax;
            if (i > 0) {
                points.append(' ');
            }
            points.append(String.format(Locale.ROOT, "%.1f,%.1f", x, y));
        }
        return points.toString();
    }

    /**
     * Draws one data series as a polyline with circular markers, the N labels on the x axis
     * and optional value labels at every marker.
     */
    private static void drawSeries(StringBuilder sb, List<BenchmarkRow> rows, double[] values, double yMax,
                                   String color, double labelOffset, boolean drawXTicks, boolean showLabels) {
        double plotHeight = PLOT_BOTTOM - PLOT_TOP;
        append(sb, String.format(Locale.ROOT,
                "<polyline fill=\"none\" stroke=\"%s\" stroke-width=\"2.5\" stroke-linejoin=\"round\" points=\"%s\"/>%n",
                color, polylinePoints(rows, values, yMax)));

        for (int i = 0; i < rows.size(); i++) {
            double x = xForIndex(i, rows.size());
            double y = PLOT_BOTTOM - plotHeight * values[i] / yMax;
            append(sb, String.format(Locale.ROOT,
                    "<circle cx=\"%.1f\" cy=\"%.1f\" r=\"4.5\" fill=\"#ffffff\" stroke=\"%s\" stroke-width=\"2.5\"/>%n",
                    x, y, color));
            if (showLabels) {
                text(sb, x, y + labelOffset, formatDouble(values[i], 1), 11, "middle", "bold", color);
            }
            if (drawXTicks) {
                append(sb, String.format(Locale.ROOT,
                        "<line x1=\"%.1f\" y1=\"%d\" x2=\"%.1f\" y2=\"%d\" stroke=\"%s\" stroke-width=\"1.5\"/>%n",
                        x, PLOT_BOTTOM, x, PLOT_BOTTOM + 5, AXIS_COLOR));
                text(sb, x, PLOT_BOTTOM + 20, String.valueOf(rows.get(i).n), 11.5, "middle", "normal", TEXT_COLOR);
            }
        }
    }

    // ------------------------------------------------------------------
    // Parsing and formatting helpers
    // ------------------------------------------------------------------

    static List<BenchmarkRow> readBenchmarkCsv(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("Benchmark CSV not found: " + path.toAbsolutePath()
                    + " (run hospital.benchmark.PerformanceBenchmark first)");
        }
        List<BenchmarkRow> rows = new ArrayList<>();
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        boolean headerSeen = false;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (!headerSeen) {
                headerSeen = true;   // skip header
                continue;
            }
            String[] parts = line.split(",");
            if (parts.length < 11) {
                throw new IOException("Unexpected benchmark CSV row: " + line);
            }
            BenchmarkRow row = new BenchmarkRow();
            row.n = Integer.parseInt(parts[0].trim());
            row.ownInsertMs = Double.parseDouble(parts[2].trim());
            row.ownRemoveMs = Double.parseDouble(parts[3].trim());
            row.algs4InsertMs = Double.parseDouble(parts[4].trim());
            row.algs4RemoveMs = Double.parseDouble(parts[5].trim());
            row.fifoAddMs = Double.parseDouble(parts[6].trim());
            row.fifoRemoveMs = Double.parseDouble(parts[7].trim());
            row.prioritySimulationMs = Double.parseDouble(parts[8].trim());
            row.fifoSimulationMs = Double.parseDouble(parts[9].trim());
            row.ownHeapComparisons = Long.parseLong(parts[10].trim());
            rows.add(row);
        }
        if (rows.isEmpty()) {
            throw new IOException("Benchmark CSV contains no data rows: " + path.toAbsolutePath());
        }
        return rows;
    }

    private static double niceCeiling(double value, int desiredTicks) {
        if (value <= 0) {
            return 1.0;
        }
        double rawStep = value / desiredTicks;
        double magnitude = Math.pow(10, Math.floor(Math.log10(rawStep)));
        double residual = rawStep / magnitude;
        double step;
        if (residual <= 1.0) {
            step = 1.0;
        } else if (residual <= 2.0) {
            step = 2.0;
        } else if (residual <= 2.5) {
            step = 2.5;
        } else if (residual <= 5.0) {
            step = 5.0;
        } else {
            step = 10.0;
        }
        step *= magnitude;
        return Math.ceil(value / step - 1e-9) * step;
    }

    private static double log2(double value) {
        return Math.log(value) / Math.log(2.0);
    }

    private static String formatMinutes(double value) {
        return formatDouble(value, 1);
    }

    private static String formatDouble(double value, int decimals) {
        if (Math.abs(value - Math.rint(value)) < 0.005) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static void append(StringBuilder sb, String text) {
        sb.append(text);
    }

    private static void text(StringBuilder sb, double x, double y, String content, double size,
                             String anchor, String weight, String fill) {
        text(sb, x, y, content, size, anchor, weight, fill, 0);
    }

    private static void text(StringBuilder sb, double x, double y, String content, double size,
                             String anchor, String weight, String fill, double rotation) {
        append(sb, String.format(Locale.ROOT,
                "<text x=\"%.1f\" y=\"%.1f\" font-family=\"%s\" font-size=\"%.1f\" font-weight=\"%s\" fill=\"%s\" text-anchor=\"%s\"%s>%s</text>%n",
                x, y, FONT, size, weight, fill, anchor,
                rotation == 0.0 ? "" : String.format(Locale.ROOT, " transform=\"rotate(%.1f %.1f %.1f)\"", rotation, x, y),
                escape(content)));
    }
}
