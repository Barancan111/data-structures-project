package hospital.core;

import hospital.model.Patient;
import hospital.model.PatientComparator;
import hospital.structures.Algs4MinPQAdapter;
import hospital.structures.BinaryHeapPriorityQueue;
import hospital.structures.FifoPatientQueue;

import java.util.List;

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
