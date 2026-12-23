package hospital.core;

import hospital.model.Patient;
import hospital.model.PatientComparator;
import hospital.structures.Algs4MinPQAdapter;
import hospital.structures.BinaryHeapPriorityQueue;
import hospital.structures.FifoPatientQueue;

import java.util.List;

/**
 * Runs the required comparison: priority queue vs. ordinary FIFO queue on the same
 * patient stream. The priority policy is executed with the student-written binary heap,
 * with the algs4 MinPQ as an equivalence check, and the FIFO baseline uses algs4 Queue.
 */
public final class PolicyComparison {

    private PolicyComparison() {
    }

    public static ComparisonResult compare(List<Patient> stream) {
        if (stream == null) {
            throw new IllegalArgumentException("Patient stream must not be null.");
        }
        SimulationResult priority = SimulationEngine.run(stream,
                new BinaryHeapPriorityQueue(new PatientComparator()),
                "Priority queue (urgency, then arrival time) - own binary heap");
        SimulationResult fifo = SimulationEngine.run(stream,
                new FifoPatientQueue(),
                "FIFO queue (arrival order) - algs4 Queue");
        SimulationResult libraryPriority = SimulationEngine.run(stream,
                new Algs4MinPQAdapter(new PatientComparator()),
                "Priority queue - algs4 MinPQ");
        return new ComparisonResult(priority, fifo, libraryPriority);
    }
}
