package hospital.test;

import hospital.benchmark.PerformanceBenchmark;
import hospital.core.ComparisonResult;
import hospital.core.HospitalPrioritySystem;
import hospital.core.PolicyComparison;
import hospital.core.ReportService;
import hospital.core.SimulationEngine;
import hospital.core.SimulationResult;
import hospital.io.PatientCsvReader;
import hospital.io.PatientDatasetGenerator;
import hospital.model.ArrivalComparator;
import hospital.model.Patient;
import hospital.model.PatientComparator;
import hospital.model.PatientStatus;
import hospital.model.WaitingTimeComparator;
import hospital.structures.Algs4MinPQAdapter;
import hospital.structures.BinaryHeapPriorityQueue;
import hospital.structures.FifoPatientQueue;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Stream;

/**
 * Self-contained test suite (no external test framework required).
 * Run with: {@code java -cp "out/classes;lib/algs4.jar" hospital.test.HospitalSystemTest}
 * from the project root directory.
 *
 * <p>It covers normal operations, edge cases, dataset requirements, the interactive
 * system, both simulation policies, reporting, CSV validation and the benchmark.</p>
 */
public class HospitalSystemTest {

    private static int passed = 0;
    private static int failed = 0;

    private interface TestCase {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        long startNanos = System.nanoTime();
        System.out.println("Running Hospital Patient Priority Management System tests ...");
        System.out.println("================================================================================");
        run("01 - Patient validation, status transitions and service times", HospitalSystemTest::testPatientValidation);
        run("02 - PatientComparator, ArrivalComparator and WaitingTimeComparator ordering",
                HospitalSystemTest::testComparatorOrdering);
        run("03 - Own binary heap returns patients in priority order", HospitalSystemTest::testOwnHeapPriorityOrder);
        run("04 - Own binary heap: resizing, duplicates, clear and underflow", HospitalSystemTest::testOwnHeapResizingAndDuplicates);
        run("05 - Own binary heap: snapshotInOrder is non-destructive", HospitalSystemTest::testOwnHeapSnapshot);
        run("06 - Own binary heap agrees with algs4 MinPQ on random data", HospitalSystemTest::testOwnHeapAgreesWithAlgs4);
        run("07 - FIFO queue returns patients in arrival order", HospitalSystemTest::testFifoQueue);
        run("08 - Crafted simulation: priority queue vs FIFO waiting times", HospitalSystemTest::testCraftedSimulation);
        run("09 - Simulation statistics, empty input and edge cases", HospitalSystemTest::testSimulationStatisticsAndEdgeCases);
        run("10 - HospitalPrioritySystem workflow: register, look up, treat, load", HospitalSystemTest::testHospitalSystemWorkflow);
        run("11 - Interactive system matches the batch simulation engine", HospitalSystemTest::testHospitalSystemMatchesEngine);
        run("12 - Policy comparison on the generated dataset", HospitalSystemTest::testPolicyComparisonOnDataset);
        run("13 - Generated dataset properties and data/patients.csv", HospitalSystemTest::testGeneratedDatasetProperties);
        run("14 - CSV reader: valid, headerless, empty and round-trip files", HospitalSystemTest::testCsvReaderValid);
        run("15 - CSV reader: malformed input and missing file", HospitalSystemTest::testCsvReaderInvalid);
        run("16 - ReportService: Merge.sort ordering and MaxPQ top-k", HospitalSystemTest::testReportServiceOrdering);
        run("17 - Performance benchmark smoke test", HospitalSystemTest::testBenchmarkSmoke);
        System.out.println("================================================================================");
        System.out.println("Tests passed: " + passed + ", failed: " + failed + ", total: " + (passed + failed));
        System.out.printf(Locale.ROOT, "Total test-suite execution time: %.2f s (includes one benchmark smoke run)%n",
                (System.nanoTime() - startNanos) / 1_000_000_000.0);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------
    // 1. Patient model,
    // ------------------------------------------------------------------

    private static void testPatientValidation() {
        Patient patient = new Patient(" P001 ", " Ali Yilmaz ", 1, 10);
        assertEquals("P001", patient.getId(), "ID should be trimmed");
        assertEquals("Ali Yilmaz", patient.getName(), "name should be trimmed");
        assertEquals(1, patient.getUrgency(), "urgency");
        assertEquals(10, patient.getArrivalTime(), "arrival time");
        assertEquals(PatientStatus.SCHEDULED, patient.getStatus(), "new patient must be SCHEDULED");
        assertEquals(-1, patient.getWaitingTime(), "waiting time before treatment");
        assertEquals(-1, patient.getTreatmentStartTime(), "start time before treatment");
        assertEquals(30, patient.getServiceTime(), "service time for urgency 1");

        int[] expectedServiceTimes = {0, 30, 20, 15, 10, 5};
        String[] expectedLabels = {"", "Critical", "Emergency", "Urgent", "Standard", "Non-urgent"};
        for (int level = 1; level <= 5; level++) {
            assertEquals(expectedServiceTimes[level], Patient.serviceTimeForUrgency(level), "service time for level " + level);
            assertEquals(expectedLabels[level], Patient.urgencyLabel(level), "label for level " + level);
        }

        expectThrows(IllegalArgumentException.class, () -> new Patient("P002", "X", 0, 0));
        expectThrows(IllegalArgumentException.class, () -> new Patient("P002", "X", 6, 0));
        expectThrows(IllegalArgumentException.class, () -> new Patient("   ", "X", 1, 0));
        expectThrows(IllegalArgumentException.class, () -> new Patient(null, "X", 1, 0));
        expectThrows(IllegalArgumentException.class, () -> new Patient("P002", "   ", 1, 0));
        expectThrows(IllegalArgumentException.class, () -> new Patient("P002", null, 1, 0));
        expectThrows(IllegalArgumentException.class, () -> new Patient("P002", "X", 1, -1));

        // Treatment before arrival must be rejected.
        expectThrows(IllegalArgumentException.class, () -> patient.markTreated(5));
        patient.markWaiting();
        assertEquals(PatientStatus.WAITING, patient.getStatus(), "markWaiting");
        patient.markTreated(25);
        assertEquals(PatientStatus.TREATED, patient.getStatus(), "markTreated");
        assertEquals(15, patient.getWaitingTime(), "waiting time = 25 - 10");
        assertEquals(25, patient.getTreatmentStartTime(), "treatment start");
        assertEquals(55, patient.getFinishTime(), "finish time = 25 + 30");
        expectThrows(IllegalStateException.class, patient::markWaiting);
        expectThrows(IllegalStateException.class, () -> patient.markTreated(30));

        Patient copy = patient.copy();
        assertEquals(PatientStatus.SCHEDULED, copy.getStatus(), "copy must be untreated");
        assertEquals(-1, copy.getWaitingTime(), "copy waiting time");
        assertEquals("P001", copy.getId(), "copy ID");
        assertEquals(patient, copy, "equals compares IDs");
    }

    // ------------------------------------------------------------------
    // 2. Comparators
    // ------------------------------------------------------------------

    private static void testComparatorOrdering() {
        Patient a = new Patient("P2", "A", 2, 10);
        Patient b = new Patient("P1", "B", 1, 50);
        Patient c = new Patient("P3", "C", 2, 5);
        Patient d = new Patient("P0", "D", 2, 10);
        Patient e = new Patient("P2", "E", 2, 10);   // same key as a for PatientComparator

        PatientComparator priority = new PatientComparator();
        check(priority.compare(b, a) < 0, "lower urgency value comes first");
        check(priority.compare(c, a) < 0, "same urgency: earlier arrival comes first");
        check(priority.compare(d, a) < 0, "same urgency and arrival: smaller ID comes first");
        assertEquals(0, priority.compare(a, e), "identical key fields give comparator result 0");

        List<Patient> byPriority = new ArrayList<>(List.of(a, b, c, d, e));
        byPriority.sort(priority);
        assertIdList(byPriority, "P1", "P3", "P0", "P2", "P2");

        ArrivalComparator arrival = new ArrivalComparator();
        List<Patient> byArrival = new ArrayList<>(List.of(a, b, c, d, e));
        byArrival.sort(arrival);
        assertIdList(byArrival, "P3", "P0", "P2", "P2", "P1");

        Patient w1 = treated("A1", "A", 3, 0, 20);   // wait 20
        Patient w2 = treated("B1", "B", 3, 0, 30);   // wait 30
        Patient w3 = treated("C1", "C", 1, 0, 30);   // wait 30, more urgent
        Patient w4 = treated("D1", "D", 4, 0, 10);   // wait 10

        WaitingTimeComparator waiting = new WaitingTimeComparator();
        // MaxPQ removes the "greatest" element first, so a longer wait must compare as greater.
        check(waiting.compare(w1, w4) > 0, "longer wait must be greater (removed first by MaxPQ)");
        check(waiting.compare(w2, w1) > 0, "30 min wait is greater than 20 min wait");
        check(waiting.compare(w3, w2) > 0, "equal wait: more urgent patient is greater (comes first)");
        check(waiting.compare(w2, w3) < 0, "equal wait: less urgent patient is smaller");
        check(waiting.compare(w2, w2) == 0, "same patient is equal");

        // Ascending natural order is therefore the reverse of the report order.
        List<Patient> ascending = new ArrayList<>(List.of(w1, w2, w3, w4));
        ascending.sort(waiting);
        assertIdList(ascending, "D1", "A1", "B1", "C1");

        // MaxPQ returns them longest-wait-first.
        edu.princeton.cs.algs4.MaxPQ<Patient> maxPQ = new edu.princeton.cs.algs4.MaxPQ<>(waiting);
        for (Patient patient : List.of(w1, w2, w3, w4)) {
            maxPQ.insert(patient);
        }
        List<String> removalOrder = new ArrayList<>();
        while (!maxPQ.isEmpty()) {
            removalOrder.add(maxPQ.delMax().getId());
        }
        assertEquals(List.of("C1", "B1", "A1", "D1"), removalOrder, "MaxPQ removal order");
    }

    // ------------------------------------------------------------------
    // 3-6. Student-written binary heap
    // ------------------------------------------------------------------

    private static void testOwnHeapPriorityOrder() {
        Random random = new Random(7);
        PatientComparator comparator = new PatientComparator();
        BinaryHeapPriorityQueue heap = new BinaryHeapPriorityQueue(comparator);
        List<Patient> expected = new ArrayList<>();

        check(heap.isEmpty(), "new heap must be empty");
        assertEquals(0, heap.size(), "new heap size");

        for (int i = 0; i < 60; i++) {
            Patient patient = new Patient(String.format(Locale.ROOT, "T%03d", i), "Test " + i,
                    1 + random.nextInt(5), random.nextInt(100));
            expected.add(patient);
            heap.add(patient);
            assertEquals(i + 1, heap.size(), "size after insert " + i);
            check(heap.isMinHeapOrdered(), "min-heap property broken after insert " + i);
        }
        expected.sort(comparator);

        Patient previous = null;
        int removed = 0;
        while (!heap.isEmpty()) {
            Patient peeked = heap.peekNext();
            Patient next = heap.removeNext();
            check(peeked == next, "peekNext must return the same object as removeNext");
            if (previous != null) {
                check(comparator.compare(previous, next) <= 0, "priority order violated at removal " + removed);
            }
            assertEquals(expected.get(removed).getId(), next.getId(), "wrong patient at removal " + removed);
            previous = next;
            removed++;
            assertEquals(60 - removed, heap.size(), "size after removal " + removed);
            check(heap.isMinHeapOrdered(), "min-heap property broken after removal " + removed);
        }
        assertEquals(60, removed, "every inserted patient must be removed exactly once");
        expectThrows(NoSuchElementException.class, heap::removeNext);
        expectThrows(NoSuchElementException.class, heap::peekNext);
        check(heap.getComparisons() > 0, "comparator calls should be counted");
    }

    private static void testOwnHeapResizingAndDuplicates() {
        BinaryHeapPriorityQueue heap = new BinaryHeapPriorityQueue(new PatientComparator());

        // 300 patients with equal urgency and arrival: order is determined by ID.
        for (int i = 0; i < 300; i++) {
            heap.add(new Patient(String.format(Locale.ROOT, "Q%03d", i), "Same Key", 3, 10));
        }
        assertEquals(300, heap.size(), "size after growth");
        check(heap.isMinHeapOrdered(), "heap ordered after growth");

        // Remove 295 --> the backing array shrinks below its initial size and grows back later.
        for (int i = 0; i < 295; i++) {
            assertEquals(String.format(Locale.ROOT, "Q%03d", i), heap.removeNext().getId(), "order during shrink " + i);
        }
        assertEquals(5, heap.size(), "size after shrinking");
        check(heap.isMinHeapOrdered(), "heap ordered after shrink");

        for (int i = 300; i < 400; i++) {
            heap.add(new Patient(String.format(Locale.ROOT, "Q%03d", i), "Same Key", 3, 10));
        }
        assertEquals(105, heap.size(), "size after growing again");
        for (int i = 295; i < 400; i++) {
            assertEquals(String.format(Locale.ROOT, "Q%03d", i), heap.removeNext().getId(), "order after regrow " + i);
        }
        check(heap.isEmpty(), "heap must be empty");

        // Inserting the same object several times is allowed (duplicate keys).
        Patient duplicate = new Patient("Z1", "Duplicate", 2, 5);
        heap.add(duplicate);
        heap.add(duplicate);
        heap.add(duplicate);
        assertEquals(3, heap.size(), "duplicate insert size");
        check(heap.isMinHeapOrdered(), "heap ordered with duplicate keys");
        for (int i = 0; i < 3; i++) {
            Patient removed = heap.removeNext();
            check(removed == duplicate, "duplicate object must be removed");
        }
        check(heap.isEmpty(), "heap empty after duplicates");

        heap.add(new Patient("C1", "C", 1, 0));
        heap.add(new Patient("C2", "C", 5, 100));
        heap.clear();
        check(heap.isEmpty(), "heap must be empty after clear");
        assertEquals(0, heap.size(), "size after clear");
        expectThrows(NoSuchElementException.class, heap::removeNext);
        expectThrows(IllegalArgumentException.class, () -> heap.add(null));
    }

    private static void testOwnHeapSnapshot() {
        Random random = new Random(11);
        BinaryHeapPriorityQueue heap = new BinaryHeapPriorityQueue(new PatientComparator());
        for (int i = 0; i < 40; i++) {
            heap.add(new Patient(String.format(Locale.ROOT, "S%03d", i), "Snap " + i,
                    1 + random.nextInt(5), random.nextInt(100)));
        }
        long comparisonsBefore = heap.getComparisons();
        Patient peekBefore = heap.peekNext();
        check(heap.isMinHeapOrdered(), "heap ordered before snapshot");

        List<Patient> snapshot = heap.snapshotInOrder();
        assertEquals(comparisonsBefore, heap.getComparisons(), "snapshot must not change comparison statistics");
        assertEquals(40, heap.size(), "snapshot must not change size");
        check(heap.isMinHeapOrdered(), "snapshot must not change the heap");
        check(heap.peekNext() == peekBefore, "snapshot must not change peekNext");

        List<Patient> actual = new ArrayList<>();
        while (!heap.isEmpty()) {
            actual.add(heap.removeNext());
        }
        assertEquals(40, snapshot.size(), "snapshot size");
        for (int i = 0; i < 40; i++) {
            assertEquals(actual.get(i).getId(), snapshot.get(i).getId(), "snapshot order at index " + i);
        }
        check(heap.snapshotInOrder().isEmpty(), "snapshot of empty heap must be empty");
    }

    private static void testOwnHeapAgreesWithAlgs4() {
        Random random = new Random(99);
        BinaryHeapPriorityQueue ownHeap = new BinaryHeapPriorityQueue(new PatientComparator());
        Algs4MinPQAdapter libraryHeap = new Algs4MinPQAdapter(new PatientComparator());
        for (int i = 0; i < 300; i++) {
            // Only 5 urgency levels and 50 arrival values: many equal keys / ties.
            Patient patient = new Patient(String.format(Locale.ROOT, "R%03d", i), "Random " + i,
                    1 + random.nextInt(5), random.nextInt(50));
            ownHeap.add(patient);
            libraryHeap.add(patient);
        }
        assertEquals(libraryHeap.size(), ownHeap.size(), "same size");

        List<Patient> ownSnapshot = ownHeap.snapshotInOrder();
        List<Patient> librarySnapshot = libraryHeap.snapshotInOrder();
        assertEquals(300, ownSnapshot.size(), "own snapshot size");
        assertEquals(300, librarySnapshot.size(), "algs4 snapshot size");
        for (int i = 0; i < 300; i++) {
            assertEquals(librarySnapshot.get(i).getId(), ownSnapshot.get(i).getId(), "snapshot order at " + i);
        }

        while (!ownHeap.isEmpty() && !libraryHeap.isEmpty()) {
            Patient own = ownHeap.removeNext();
            Patient library = libraryHeap.removeNext();
            assertEquals(library.getId(), own.getId(), "removal order");
        }
        check(ownHeap.isEmpty() && libraryHeap.isEmpty(), "both queues must empty together");
    }

    // ------------------------------------------------------------------
    // 7. FIFO queue
    // ------------------------------------------------------------------

    private static void testFifoQueue() {
        FifoPatientQueue fifo = new FifoPatientQueue();
        check(fifo.isEmpty(), "new FIFO queue must be empty");
        assertEquals(0, fifo.size(), "new FIFO queue size");
        expectThrows(NoSuchElementException.class, fifo::removeNext);
        expectThrows(NoSuchElementException.class, fifo::peekNext);

        Patient a = new Patient("F1", "A", 2, 30);
        Patient b = new Patient("F2", "B", 1, 10);
        Patient c = new Patient("F3", "C", 3, 20);
        fifo.add(a);
        fifo.add(b);
        fifo.add(c);
        check(!fifo.isEmpty(), "queue not empty");
        assertEquals(3, fifo.size(), "size after adds");
        check(fifo.peekNext() == a, "FIFO must ignore urgency and keep insertion order");
        assertIdList(fifo.snapshotInOrder(), "F1", "F2", "F3");
        assertEquals(3, fifo.size(), "snapshot must be non-destructive");

        check(fifo.removeNext() == a, "first removed");
        check(fifo.removeNext() == b, "second removed");
        check(fifo.removeNext() == c, "third removed");
        check(fifo.isEmpty(), "FIFO empty after removals");
        expectThrows(NoSuchElementException.class, fifo::removeNext);

        fifo.add(a);
        fifo.add(b);
        fifo.clear();
        check(fifo.isEmpty(), "FIFO empty after clear");
        assertEquals(0, fifo.size(), "size after clear");
        expectThrows(IllegalArgumentException.class, () -> fifo.add(null));
        check(fifo.implementationName().contains("Queue"), "implementation name should mention Queue");
    }

    // ------------------------------------------------------------------
    // 8. Crafted simulation scenario
    // ------------------------------------------------------------------

    private static void testCraftedSimulation() {
        // Urgency -> service time: 1->30, 2->20, 3->15, 4->10, 5->5.
        Patient p1 = new Patient("P1", "Standard One", 4, 0);
        Patient p2 = new Patient("P2", "Critical Two", 1, 10);
        Patient p3 = new Patient("P3", "Emergency Three", 2, 20);
        Patient p4 = new Patient("P4", "NonUrgent Four", 5, 0);
        Patient p5 = new Patient("P5", "Urgent Five", 3, 5);
        List<Patient> stream = new ArrayList<>(List.of(p1, p2, p3, p4, p5));

        SimulationResult priority = SimulationEngine.run(stream,
                new BinaryHeapPriorityQueue(new PatientComparator()), "Priority (own heap)");
        SimulationResult libraryPriority = SimulationEngine.run(stream,
                new Algs4MinPQAdapter(new PatientComparator()), "Priority (algs4 MinPQ)");
        SimulationResult fifo = SimulationEngine.run(stream, new FifoPatientQueue(), "FIFO");

        // Priority treatment order: P1 (u4,a0), P2 (u1,a10), P3 (u2,a20), P5 (u3,a5), P4 (u5,a0).
        assertIdList(priority.getTreatedPatients(), "P1", "P2", "P3", "P5", "P4");
        assertWaitSequence(priority, 0, 0, 20, 55, 75);
        // FIFO treatment order: P1 (a0), P4 (a0), P5 (a5), P2 (a10), P3 (a20).
        assertIdList(fifo.getTreatedPatients(), "P1", "P4", "P5", "P2", "P3");
        assertWaitSequence(fifo, 0, 10, 10, 20, 40);

        assertEquals(80, priority.getCompletionTime(), "priority completion time");
        assertEquals(80, fifo.getCompletionTime(), "FIFO completion time");
        assertEquals(150, priority.getTotalWaitingTime(), "priority total waiting time");
        assertEquals(80, fifo.getTotalWaitingTime(), "FIFO total waiting time");
        assertEquals(30.0, priority.getOverallAverageWait(), 1e-9, "priority overall average");
        assertEquals(16.0, fifo.getOverallAverageWait(), 1e-9, "FIFO overall average");

        // Critical patients = urgency levels 1-2.
        assertEquals(2, priority.getCount(1, 2), "critical count");
        assertEquals(10.0, priority.getAverageWait(1, 2), 1e-9, "priority critical average");
        assertEquals(20, priority.getMaxWait(1, 2), "priority critical max");
        assertEquals(30.0, fifo.getAverageWait(1, 2), 1e-9, "FIFO critical average");
        assertEquals(40, fifo.getMaxWait(1, 2), "FIFO critical max");

        // Level 1 patient waited 0 under priority and 20 under FIFO.
        assertEquals(0.0, priority.getAverageWait(1), 1e-9, "priority level 1 average");
        assertEquals(20.0, fifo.getAverageWait(1), 1e-9, "FIFO level 1 average");
        assertEquals(0, priority.getMaxWait(1), "priority level 1 max");
        assertEquals(20, fifo.getMaxWait(1), "FIFO level 1 max");
    }

    // ------------------------------------------------------------------
    // 9. Statistics and edge cases
    // ------------------------------------------------------------------

    private static void testSimulationStatisticsAndEdgeCases() {
        // Empty stream.
        SimulationResult empty = SimulationEngine.run(List.of(), new FifoPatientQueue(), "empty");
        assertEquals(0, empty.getTreatedCount(), "empty treated count");
        assertEquals(0.0, empty.getOverallAverageWait(), 1e-9, "empty overall average");
        assertEquals(0, empty.getOverallMaxWait(), "empty overall max");
        assertEquals(0, empty.getCompletionTime(), "empty completion");
        for (int level = 1; level <= 5; level++) {
            assertEquals(0, empty.getCount(level), "empty count level " + level);
            assertEquals(0.0, empty.getAverageWait(level), 1e-9, "empty average level " + level);
            assertEquals(0, empty.getMaxWait(level), "empty max level " + level);
        }
        assertEquals(0, empty.getCount(1, 2), "empty critical count");
        assertEquals(0.0, empty.getAverageWait(1, 2), 1e-9, "empty critical average");
        assertEquals(0, empty.getMaxWait(1, 2), "empty critical max");

        // Single patient arriving at minute 15 with urgency 2 (service 20).
        Patient solo = new Patient("S1", "Solo", 2, 15);
        SimulationResult single = SimulationEngine.run(List.of(solo),
                new BinaryHeapPriorityQueue(new PatientComparator()), "single");
        assertEquals(1, single.getTreatedCount(), "single treated count");
        Patient treatedSolo = single.getTreatedPatients().get(0);
        assertEquals(15, treatedSolo.getTreatmentStartTime(), "doctor waits for the only patient");
        assertEquals(0, treatedSolo.getWaitingTime(), "single patient waits 0");
        assertEquals(35, treatedSolo.getFinishTime(), "single finish = 15 + 20");
        assertEquals(35, single.getCompletionTime(), "single completion");
        assertEquals(0.0, single.getAverageWait(2), 1e-9, "single avg");
        assertEquals(PatientStatus.SCHEDULED, solo.getStatus(), "simulation must not modify original patients");

        // Invalid arguments.
        BinaryHeapPriorityQueue dirtyQueue = new BinaryHeapPriorityQueue(new PatientComparator());
        dirtyQueue.add(new Patient("D1", "Dirty", 1, 0));
        expectThrows(IllegalArgumentException.class, () -> SimulationEngine.run(List.of(), dirtyQueue, "dirty queue"));
        expectThrows(IllegalArgumentException.class, () -> SimulationEngine.run(null, new FifoPatientQueue(), "null stream"));
        expectThrows(IllegalArgumentException.class, () -> SimulationEngine.run(List.of(), null, "null queue"));
        expectThrows(IllegalArgumentException.class, () -> SimulationEngine.run(List.of(), new FifoPatientQueue(), "  "));

        // Manual statistics check.
        Patient a = treated("A", "Alpha", 1, 0, 0);    // wait 0,  finish 30
        Patient b = treated("B", "Beta", 1, 0, 30);    // wait 30, finish 60
        Patient c = treated("C", "Gamma", 3, 10, 60);  // wait 50, finish 75
        SimulationResult manual = new SimulationResult("manual", "test", List.of(a, b, c));
        assertEquals(2, manual.getCount(1), "count level 1");
        assertEquals(15.0, manual.getAverageWait(1), 1e-9, "average level 1");
        assertEquals(30, manual.getMaxWait(1), "max level 1");
        assertEquals(0, manual.getCount(2), "count level 2");
        assertEquals(0.0, manual.getAverageWait(2), 1e-9, "average level 2 is 0 for empty level");
        assertEquals(1, manual.getCount(3), "count level 3");
        assertEquals(50.0, manual.getAverageWait(3), 1e-9, "average level 3");
        assertEquals(50, manual.getMaxWait(3), "max level 3");
        assertEquals(2, manual.getCount(1, 2), "range count");
        assertEquals(15.0, manual.getAverageWait(1, 2), 1e-9, "range average");
        assertEquals(30, manual.getMaxWait(1, 2), "range max");
        assertEquals(80, manual.getTotalWaitingTime(), "total waiting time");
        assertEquals(80.0 / 3.0, manual.getOverallAverageWait(), 1e-9, "overall average");
        assertEquals(50, manual.getOverallMaxWait(), "overall max");
        assertEquals(75, manual.getCompletionTime(), "completion time");

        // Untreated patient cannot be part of a simulation result.
        expectThrows(IllegalArgumentException.class,
                () -> new SimulationResult("x", "y", List.of(new Patient("U1", "Untreated", 1, 0))));
        expectThrows(IllegalArgumentException.class, () -> manual.getAverageWait(0, 3));
        expectThrows(IllegalArgumentException.class, () -> manual.getAverageWait(4, 2));
        expectThrows(IllegalArgumentException.class, () -> manual.getMaxWait(6));
        expectThrows(IllegalArgumentException.class, () -> manual.getCount(0));
    }

    // ------------------------------------------------------------------
    // 10. Interactive HospitalPrioritySystem
    // ------------------------------------------------------------------

    private static void testHospitalSystemWorkflow() {
        HospitalPrioritySystem system = new HospitalPrioritySystem();
        assertEquals(0, system.getRegisteredCount(), "new system registered");
        assertEquals(0, system.getCurrentTime(), "new system clock");
        assertNull(system.treatNext(), "empty system has nobody to treat");

        // Walk-in patient at minute 0 (urgency 4 -> service 10).
        Patient walkIn = system.registerPatient(new Patient("p0101", "Ayse Kaya", 4, 0));
        assertEquals("P0101", walkIn.getId(), "stored ID normalized to upper case");
        assertEquals(PatientStatus.WAITING, walkIn.getStatus(), "arrival 0 is waiting at clock 0");
        assertEquals(1, system.getWaitingPosition("p0101"), "walk-in position");
        assertTrue(system.findPatient("P0101") == walkIn, "lookup returns stored record");

        // Future arrival (urgency 1 -> service 30).
        Patient future = system.registerPatient(new Patient("P0102", "Mehmet Demir", 1, 15));
        assertEquals(PatientStatus.SCHEDULED, future.getStatus(), "future patient is SCHEDULED");
        assertEquals(2, system.getRegisteredCount(), "registered count");
        assertEquals(1, system.getWaitingCount(), "only the walk-in is waiting");
        assertEquals(1, system.getScheduledCount(), "one future arrival");
        assertEquals(-1, system.getWaitingPosition("P0102"), "scheduled patient has no waiting position");
        assertTrue(system.findPatient(" p0102 ") == future, "lookup normalizes ID");
        assertNull(system.findPatient("P9999"), "unknown ID returns null");
        assertNull(system.findPatient(null), "null ID returns null");
        assertEquals(1, system.getWaitingList().size(), "waiting list excludes scheduled patients");
        assertEquals("P0101", system.getWaitingList().get(0).getId(), "waiting list patient");

        expectThrows(IllegalArgumentException.class,
                () -> system.registerPatient(new Patient("p0101", "Duplicate", 1, 0)));

        // Treat P0101: start 0, wait 0, finish 10; P0102 is still scheduled.
        Patient t1 = system.treatNext();
        assertEquals("P0101", t1.getId(), "first treated");
        assertEquals(0, t1.getWaitingTime(), "P0101 wait");
        assertEquals(10, system.getCurrentTime(), "clock after P0101");
        assertEquals(1, system.getTreatedCount(), "treated count after first");
        assertEquals(0, system.getWaitingCount(), "waiting empty after first");
        assertEquals(PatientStatus.SCHEDULED, future.getStatus(), "P0102 not admitted yet");

        // New walk-in arriving exactly at the current clock (minute 10, urgency 5 -> 5 min).
        Patient walkIn2 = system.registerPatient(new Patient("P0103", "Can Aksoy", 5, 10));
        assertEquals(PatientStatus.WAITING, walkIn2.getStatus(), "arrival == clock is waiting");
        assertEquals(1, system.getWaitingPosition("P0103"), "walk-in 2 position");

        // Treat P0103: start 10, wait 0, finish 15. Clock reaches P0102's arrival.
        Patient t2 = system.treatNext();
        assertEquals("P0103", t2.getId(), "second treated");
        assertEquals(0, t2.getWaitingTime(), "P0103 wait");
        assertEquals(15, system.getCurrentTime(), "clock after P0103");

        // Now P0102 is admitted and treated immediately: start 15, wait 0, finish 45.
        Patient t3 = system.treatNext();
        assertEquals("P0102", t3.getId(), "third treated");
        assertEquals(PatientStatus.TREATED, future.getStatus(), "P0102 treated");
        assertEquals(0, t3.getWaitingTime(), "P0102 wait");
        assertEquals(45, system.getCurrentTime(), "clock after P0102");

        // Patient with arrival in the past (40 <= clock 45) enters the waiting room immediately.
        Patient past = system.registerPatient(new Patient("P0104", "Deniz Polat", 3, 40));
        assertEquals(PatientStatus.WAITING, past.getStatus(), "arrival in the past is waiting now");
        Patient later = system.registerPatient(new Patient("P0105", "Elif Kaya", 1, 50));
        assertEquals(PatientStatus.SCHEDULED, later.getStatus(), "arrival 50 is still scheduled at clock 45");
        assertEquals(1, system.getWaitingPosition("P0104"), "waiting position P0104");
        assertEquals(-1, system.getWaitingPosition("P0105"), "scheduled position P0105");

        Patient t4 = system.treatNext();
        assertEquals("P0104", t4.getId(), "fourth treated");
        assertEquals(5, t4.getWaitingTime(), "P0104 waited 45 - 40 = 5");
        assertEquals(60, system.getCurrentTime(), "clock after P0104");

        // Clock is 60, so P0105 (arrival 50) is admitted and waits 10 minutes.
        Patient t5 = system.treatNext();
        assertEquals("P0105", t5.getId(), "fifth treated");
        assertEquals(10, t5.getWaitingTime(), "P0105 waited 60 - 50 = 10");
        assertEquals(90, system.getCurrentTime(), "clock after P0105");
        assertNull(system.treatNext(), "nobody left");
        assertEquals(5, system.getTreatedCount(), "five treated in total");

        // A bad load (duplicate IDs) must not change the current state.
        List<Patient> duplicates = List.of(new Patient("X1", "A", 1, 0), new Patient(" x1 ", "B", 2, 5));
        expectThrows(IllegalArgumentException.class, () -> system.loadPatients(duplicates));
        assertEquals(5, system.getRegisteredCount(), "state preserved after failed load");
        assertEquals(5, system.getTreatedCount(), "treated log preserved after failed load");

        // A valid load replaces everything and resets the clock.
        system.loadPatients(List.of(new Patient("N1", "New One", 3, 20), new Patient("N2", "New Two", 1, 5)));
        assertEquals(2, system.getRegisteredCount(), "registered after reload");
        assertEquals(0, system.getCurrentTime(), "clock reset to 0");
        assertEquals(0, system.getWaitingCount(), "nobody arrived at minute 0");
        assertEquals(2, system.getScheduledCount(), "both scheduled");
        assertEquals(0, system.getTreatedCount(), "treated log cleared");

        Patient n2 = system.treatNext();   // clock jumps to 5, N2 service 30 -> finish 35
        assertEquals("N2", n2.getId(), "N2 treated first");
        assertEquals(0, n2.getWaitingTime(), "N2 wait");
        assertEquals(35, system.getCurrentTime(), "clock after N2");
        Patient n1 = system.treatNext();   // N1 arrived at 20, starts at 35, waits 15, service 15 -> finish 50
        assertEquals("N1", n1.getId(), "N1 treated second");
        assertEquals(15, n1.getWaitingTime(), "N1 wait = 35 - 20");
        assertEquals(50, system.getCurrentTime(), "clock after N1");
        assertNull(system.treatNext(), "no patients after reloaded stream is finished");

        system.clear();
        assertEquals(0, system.getRegisteredCount(), "clear registered");
        assertEquals(0, system.getCurrentTime(), "clear clock");
    }

    // ------------------------------------------------------------------
    // 11. Interactive system vs. simulation engine
    // ------------------------------------------------------------------

    private static void testHospitalSystemMatchesEngine() {
        List<Patient> dataset = PatientDatasetGenerator.generate(200, 2026L);
        HospitalPrioritySystem system = new HospitalPrioritySystem();
        system.loadPatients(dataset);

        List<String> interactiveIds = new ArrayList<>();
        List<Integer> interactiveWaits = new ArrayList<>();
        Patient next;
        while ((next = system.treatNext()) != null) {
            interactiveIds.add(next.getId());
            interactiveWaits.add(next.getWaitingTime());
        }
        assertEquals(200, system.getTreatedCount(), "interactive treated count");
        assertEquals(200, interactiveIds.size(), "interactive order size");

        SimulationResult libraryRun = SimulationEngine.run(dataset,
                new Algs4MinPQAdapter(new PatientComparator()), "algs4 MinPQ");
        assertEquals(200, libraryRun.getTreatedCount(), "batch treated count");
        for (int i = 0; i < 200; i++) {
            Patient batchPatient = libraryRun.getTreatedPatients().get(i);
            assertEquals(batchPatient.getId(), interactiveIds.get(i), "treatment order at " + i);
            assertEquals(batchPatient.getWaitingTime(), interactiveWaits.get(i).intValue(), "waiting time at " + i);
        }
        assertEquals(libraryRun.getOverallAverageWait(), system.getTreatedPatients().stream()
                .mapToInt(Patient::getWaitingTime).average().orElse(0.0), 1e-9, "same overall average wait");
    }

    // ------------------------------------------------------------------
    // 12. Policy comparison on the generated dataset
    // ------------------------------------------------------------------

    private static void testPolicyComparisonOnDataset() {
        List<Patient> dataset = PatientDatasetGenerator.generate(200, 2026L);
        ComparisonResult comparison = PolicyComparison.compare(dataset);

        assertTrue(comparison.isPriorityMatchesAlgs4(), "own binary heap must match algs4 MinPQ");
        SimulationResult priority = comparison.getPriorityResult();
        SimulationResult fifo = comparison.getFifoResult();

        assertEquals(200, priority.getTreatedCount(), "priority treated count");
        assertEquals(200, fifo.getTreatedCount(), "FIFO treated count");
        assertEquals(200, priority.getCount(1, 5), "all urgency levels counted");
        for (int level = 1; level <= 5; level++) {
            assertEquals(priority.getCount(level), fifo.getCount(level), "same patients per level " + level);
        }

        // Priority queue must help critical patients on this dataset.
        assertTrue(priority.getAverageWait(1, 2) < fifo.getAverageWait(1, 2),
                "priority policy should reduce average wait of critical patients");
        assertTrue(priority.getMaxWait(1, 2) < fifo.getMaxWait(1, 2),
                "priority policy should reduce maximum wait of critical patients");
        assertTrue(priority.getAverageWait(5) > fifo.getAverageWait(5),
                "non-urgent patients should wait longer under the priority policy");

        // The input dataset objects must remain untouched.
        for (Patient patient : dataset) {
            assertEquals(PatientStatus.SCHEDULED, patient.getStatus(), "dataset patient must stay SCHEDULED");
        }

        // Empty comparison.
        ComparisonResult empty = PolicyComparison.compare(List.of());
        assertEquals(0, empty.getPriorityResult().getTreatedCount(), "empty priority run");
        assertEquals(0, empty.getFifoResult().getTreatedCount(), "empty FIFO run");
        assertTrue(empty.isPriorityMatchesAlgs4(), "empty results match");
        assertEquals(0.0, empty.getPriorityResult().getOverallAverageWait(), 1e-9, "empty average");
    }

    // ------------------------------------------------------------------
    // 13. Generated dataset
    // ------------------------------------------------------------------

    private static void testGeneratedDatasetProperties() throws Exception {
        List<Patient> hundred = PatientDatasetGenerator.generate(100, 123L);
        assertEquals(100, hundred.size(), "generator count 100");
        assertTrue(hundred.size() >= 100, "dataset must meet the minimum size of 100 patients");
        List<String> ids = new ArrayList<>();
        int previousArrival = -1;
        for (Patient patient : hundred) {
            assertTrue(!ids.contains(patient.getId()), "duplicate generated ID " + patient.getId());
            ids.add(patient.getId());
            assertTrue(patient.getArrivalTime() >= 0 && patient.getArrivalTime() < PatientDatasetGenerator.SHIFT_LENGTH_MINUTES,
                    "arrival inside the shift");
            assertTrue(patient.getArrivalTime() >= previousArrival, "arrivals must be sorted");
            previousArrival = patient.getArrivalTime();
            assertTrue(patient.getName() != null && !patient.getName().trim().isEmpty(), "name must not be blank");
            assertEquals(PatientStatus.SCHEDULED, patient.getStatus(), "generated status");
        }

        // Determinism: the same seed gives exactly the same records.
        List<Patient> repeat = PatientDatasetGenerator.generate(100, 123L);
        for (int i = 0; i < 100; i++) {
            assertEquals(hundred.get(i).getId(), repeat.get(i).getId(), "deterministic ID " + i);
            assertEquals(hundred.get(i).getName(), repeat.get(i).getName(), "deterministic name " + i);
            assertEquals(hundred.get(i).getUrgency(), repeat.get(i).getUrgency(), "deterministic urgency " + i);
            assertEquals(hundred.get(i).getArrivalTime(), repeat.get(i).getArrivalTime(), "deterministic arrival " + i);
        }

        List<Patient> dataset = PatientDatasetGenerator.generate(200, 2026L);
        int[] counts = new int[6];
        for (Patient patient : dataset) {
            counts[patient.getUrgency()]++;
        }
        for (int level = 1; level <= 5; level++) {
            assertTrue(counts[level] > 0, "default dataset should contain urgency level " + level);
        }
        assertEquals(200, dataset.size(), "default dataset size");

        expectThrows(IllegalArgumentException.class, () -> PatientDatasetGenerator.generate(0, 1L));
        expectThrows(IllegalArgumentException.class, () -> PatientDatasetGenerator.generate(-5, 1L));

        // The dataset shipped in the repository must satisfy the brief (>= 100 records).
        Path dataFile = Paths.get("data/patients.csv");
        assertTrue(Files.exists(dataFile), "data/patients.csv is missing - run the generator first");
        List<Patient> fromFile = PatientCsvReader.read(dataFile);
        assertTrue(fromFile.size() >= 100, "data/patients.csv must contain at least 100 patients");
        int previous = -1;
        List<String> fileIds = new ArrayList<>();
        for (Patient patient : fromFile) {
            assertTrue(!fileIds.contains(patient.getId()), "duplicate ID in data/patients.csv: " + patient.getId());
            fileIds.add(patient.getId());
            assertTrue(patient.getArrivalTime() >= previous, "data/patients.csv must be sorted by arrival time");
            previous = patient.getArrivalTime();
        }
    }

    // ------------------------------------------------------------------
    // 14-15. CSV reader
    // ------------------------------------------------------------------

    private static void testCsvReaderValid() throws Exception {
        Path temp = Files.createTempDirectory("hospital-csv-valid-");
        try {
            Path file = temp.resolve("patients.csv");
            String content = "\uFEFFid,name,urgency,arrivalTime\n\nP001,Ali Yilmaz,1,0\nP002,Ayse Kaya,3,15\n\nP003,Mehmet Demir,5,479\n";
            Files.write(file, content.getBytes(StandardCharsets.UTF_8));
            List<Patient> patients = PatientCsvReader.read(file);
            assertEquals(3, patients.size(), "three records");
            assertEquals("P001", patients.get(0).getId(), "first ID");
            assertEquals("Ali Yilmaz", patients.get(0).getName(), "first name");
            assertEquals(1, patients.get(0).getUrgency(), "first urgency");
            assertEquals(0, patients.get(0).getArrivalTime(), "first arrival");
            assertEquals("P003", patients.get(2).getId(), "last ID");
            assertEquals(5, patients.get(2).getUrgency(), "last urgency");
            assertEquals(479, patients.get(2).getArrivalTime(), "last arrival");

            // File without a header row.
            Path headerless = temp.resolve("headerless.csv");
            Files.write(headerless, "P010,Can Aksoy,2,10\n".getBytes(StandardCharsets.UTF_8));
            List<Patient> one = PatientCsvReader.read(headerless);
            assertEquals(1, one.size(), "headerless file record count");
            assertEquals("P010", one.get(0).getId(), "headerless ID");
            assertEquals(2, one.get(0).getUrgency(), "headerless urgency");

            // Empty file -> empty list.
            Path empty = temp.resolve("empty.csv");
            Files.write(empty, new byte[0]);
            assertTrue(PatientCsvReader.read(empty).isEmpty(), "empty CSV should give an empty list");

            // Writer/reader round trip.
            Path written = temp.resolve("nested").resolve("generated.csv");
            List<Patient> original = PatientDatasetGenerator.generate(25, 77L);
            PatientDatasetGenerator.writeCsv(written, original);
            List<Patient> readBack = PatientCsvReader.read(written);
            assertEquals(25, readBack.size(), "round-trip count");
            for (int i = 0; i < 25; i++) {
                assertEquals(original.get(i).getId(), readBack.get(i).getId(), "round-trip ID " + i);
                assertEquals(original.get(i).getName(), readBack.get(i).getName(), "round-trip name " + i);
                assertEquals(original.get(i).getUrgency(), readBack.get(i).getUrgency(), "round-trip urgency " + i);
                assertEquals(original.get(i).getArrivalTime(), readBack.get(i).getArrivalTime(), "round-trip arrival " + i);
            }
        } finally {
            deleteDirectory(temp);
        }
    }

    private static void testCsvReaderInvalid() throws Exception {
        Path temp = Files.createTempDirectory("hospital-csv-invalid-");
        try {
            String header = "id,name,urgency,arrivalTime\n";
            assertInvalidCsv(temp, "too_few_columns.csv", header + "P001,Ali,1\n", "line 2");
            assertInvalidCsv(temp, "too_many_columns.csv", header + "P001,Ali,1,10,extra\n", "line 2");
            assertInvalidCsv(temp, "bad_urgency_number.csv", header + "P001,Ali,high,10\n", "line 2");
            assertInvalidCsv(temp, "urgency_out_of_range.csv", header + "P001,Ali,6,10\n", "line 2");
            assertInvalidCsv(temp, "urgency_zero.csv", header + "P001,Ali,0,10\n", "line 2");
            assertInvalidCsv(temp, "bad_arrival_number.csv", header + "P001,Ali,1,ten\n", "line 2");
            assertInvalidCsv(temp, "negative_arrival.csv", header + "P001,Ali,1,-5\n", "line 2");
            assertInvalidCsv(temp, "blank_name.csv", header + "P001,   ,1,10\n", "line 2");
            assertInvalidCsv(temp, "blank_id.csv", header + "   ,Ali,1,10\n", "line 2");

            Path missing = temp.resolve("does_not_exist.csv");
            expectThrows(NoSuchFileException.class, () -> PatientCsvReader.read(missing));
            expectThrows(IllegalArgumentException.class, () -> PatientCsvReader.read((Path) null));
        } finally {
            deleteDirectory(temp);
        }
    }

    private static void assertInvalidCsv(Path directory, String fileName, String content, String expectedFragment)
            throws IOException {
        Path file = directory.resolve(fileName);
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        IllegalArgumentException exception = expectThrows(IllegalArgumentException.class, () -> PatientCsvReader.read(file));
        assertTrue(exception.getMessage() != null && exception.getMessage().contains(expectedFragment),
                "expected message containing '" + expectedFragment + "' but was: " + exception.getMessage());
    }

    // ------------------------------------------------------------------
    // 16. ReportService
    // ------------------------------------------------------------------

    private static void testReportServiceOrdering() {
        Patient a = treated("A", "Ann", 3, 0, 20);    // wait 20
        Patient b = treated("B", "Bob", 1, 5, 35);    // wait 30, urgency 1
        Patient c = treated("C", "Cem", 5, 0, 30);    // wait 30, urgency 5
        Patient d = treated("D", "Dan", 2, 10, 20);   // wait 10
        Patient e = treated("E", "Ece", 1, 0, 0);     // wait 0
        List<Patient> input = new ArrayList<>(List.of(a, b, c, d, e));

        List<Patient> ordered = ReportService.longestWaitsFirst(input);
        assertIdList(ordered, "B", "C", "A", "D", "E");
        assertIdList(input, "A", "B", "C", "D", "E");   // original list not modified

        assertIdList(ReportService.topLongestWaits(input, 2), "B", "C");
        assertIdList(ReportService.topLongestWaits(input, 10), "B", "C", "A", "D", "E");
        assertTrue(ReportService.topLongestWaits(input, 0).isEmpty(), "top 0 must be empty");

        Patient untreated = new Patient("U", "Untreated", 1, 0);
        expectThrows(IllegalArgumentException.class, () -> ReportService.longestWaitsFirst(List.of(untreated)));
        expectThrows(IllegalArgumentException.class, () -> ReportService.topLongestWaits(List.of(untreated), 1));
        expectThrows(IllegalArgumentException.class, () -> ReportService.topLongestWaits(input, -1));
        expectThrows(IllegalArgumentException.class, () -> ReportService.longestWaitsFirst(null));
    }

    // ------------------------------------------------------------------
    // 17. Benchmark smoke test
    // ------------------------------------------------------------------

    private static void testBenchmarkSmoke() throws Exception {
        Path temp = Files.createTempDirectory("hospital-benchmark-");
        PrintStream sink = new PrintStream(OutputStream.nullOutputStream());
        try {
            Path csv = temp.resolve("bench.csv");
            List<PerformanceBenchmark.Row> rows = PerformanceBenchmark.run(new int[]{128, 512}, 1, csv, sink);
            assertEquals(2, rows.size(), "two benchmark rows");
            for (int i = 0; i < rows.size(); i++) {
                PerformanceBenchmark.Row row = rows.get(i);
                assertEquals(i == 0 ? 128 : 512, row.n, "row size");
                checkFiniteNonNegative(row.ownInsertMs, "ownInsertMs");
                checkFiniteNonNegative(row.ownRemoveMs, "ownRemoveMs");
                checkFiniteNonNegative(row.algs4InsertMs, "algs4InsertMs");
                checkFiniteNonNegative(row.algs4RemoveMs, "algs4RemoveMs");
                checkFiniteNonNegative(row.fifoAddMs, "fifoAddMs");
                checkFiniteNonNegative(row.fifoRemoveMs, "fifoRemoveMs");
                checkFiniteNonNegative(row.prioritySimulationMs, "prioritySimulationMs");
                checkFiniteNonNegative(row.fifoSimulationMs, "fifoSimulationMs");
                assertTrue(row.ownHeapComparisons > 0, "comparisons must be positive");
            }
            assertTrue(rows.get(1).ownHeapComparisons > rows.get(0).ownHeapComparisons,
                    "more patients should cause more comparisons");

            List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
            assertEquals(4, lines.size(), "comment + header + 2 data rows");
            assertTrue(lines.get(1).startsWith("n,repeats,ownHeapInsertMs,ownHeapRemoveMs"), "CSV header");

            expectThrows(IllegalArgumentException.class, () -> PerformanceBenchmark.run(new int[0], 1, null, sink));
            expectThrows(IllegalArgumentException.class, () -> PerformanceBenchmark.run(new int[]{10}, 0, null, sink));
            expectThrows(IllegalArgumentException.class, () -> PerformanceBenchmark.run(new int[]{-1}, 1, null, sink));
        } finally {
            sink.close();
            deleteDirectory(temp);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void run(String name, TestCase test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable error) {
            failed++;
            System.out.println("[FAIL] " + name);
            error.printStackTrace(System.out);
        }
    }

    private static Patient treated(String id, String name, int urgency, int arrivalTime, int treatmentStart) {
        Patient patient = new Patient(id, name, urgency, arrivalTime);
        patient.markWaiting();
        patient.markTreated(treatmentStart);
        return patient;
    }

    private static void assertIdList(List<Patient> patients, String... expectedIds) {
        assertEquals(expectedIds.length, patients.size(), "patient count");
        for (int i = 0; i < expectedIds.length; i++) {
            assertEquals(expectedIds[i], patients.get(i).getId(), "patient ID at index " + i);
        }
    }

    private static void assertWaitSequence(SimulationResult result, int... expectedWaits) {
        List<Patient> treated = result.getTreatedPatients();
        assertEquals(expectedWaits.length, treated.size(), "treated count");
        for (int i = 0; i < expectedWaits.length; i++) {
            assertEquals(expectedWaits[i], treated.get(i).getWaitingTime(),
                    "waiting time of " + treated.get(i).getId() + " at index " + i);
        }
    }

    private static void checkFiniteNonNegative(double value, String label) {
        assertTrue(!Double.isNaN(value) && !Double.isInfinite(value) && value >= 0.0,
                label + " must be finite and non-negative but was " + value);
    }

    private static void deleteDirectory(Path directory) {
        if (directory == null || !Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException ignored) {
                    // best-effort cleanup of temporary test files
                }
            });
        } catch (IOException ignored) {
            // best-effort cleanup of temporary test files
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertNull(Object actual, String message) {
        if (actual != null) {
            throw new AssertionError(message + " - expected null but was: " + actual);
        }
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " - expected: " + expected + ", actual: " + actual);
        }
    }

    private static void assertEquals(double expected, double actual, double tolerance, String message) {
        if (Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(message + " - expected: " + expected + ", actual: " + actual);
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " - expected: " + expected + ", actual: " + actual);
        }
    }

    private static <T extends Throwable> T expectThrows(Class<T> expectedType, TestCase action) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (expectedType.isInstance(thrown)) {
                return expectedType.cast(thrown);
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName() + " but got "
                    + thrown.getClass().getSimpleName() + ": " + thrown.getMessage(), thrown);
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " but nothing was thrown");
    }
}
