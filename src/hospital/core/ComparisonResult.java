package hospital.core;

import hospital.model.Patient;

import java.util.List;

/**
 * Holds the results of the required policy comparison on one patient stream.
 */
public class ComparisonResult {

    private final SimulationResult priorityResult;
    private final SimulationResult fifoResult;
    private final SimulationResult algs4PriorityResult;
    private final boolean priorityMatchesAlgs4;

    public ComparisonResult(SimulationResult priorityResult, SimulationResult fifoResult,
                            SimulationResult algs4PriorityResult) {
        if (priorityResult == null || fifoResult == null || algs4PriorityResult == null) {
            throw new IllegalArgumentException("All simulation results are required.");
        }
        this.priorityResult = priorityResult;
        this.fifoResult = fifoResult;
        this.algs4PriorityResult = algs4PriorityResult;
        this.priorityMatchesAlgs4 = sameTreatmentOutcome(priorityResult, algs4PriorityResult);
    }

    /** Result of the priority policy using the student-written binary heap. */
    public SimulationResult getPriorityResult() {
        return priorityResult;
    }

    /** Result of the ordinary FIFO policy using algs4 Queue. */
    public SimulationResult getFifoResult() {
        return fifoResult;
    }

    /** Result of the priority policy using the library algs4 MinPQ (verification run). */
    public SimulationResult getAlgs4PriorityResult() {
        return algs4PriorityResult;
    }

    /** True when the own binary heap and algs4 MinPQ produced identical order and waiting times. */
    public boolean isPriorityMatchesAlgs4() {
        return priorityMatchesAlgs4;
    }

    /** Compares treatment order, treatment start time and waiting time of two results. */
    public static boolean sameTreatmentOutcome(SimulationResult first, SimulationResult second) {
        List<Patient> a = first.getTreatedPatients();
        List<Patient> b = second.getTreatedPatients();
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            Patient x = a.get(i);
            Patient y = b.get(i);
            if (!x.getId().equals(y.getId())) {
                return false;
            }
            if (x.getTreatmentStartTime() != y.getTreatmentStartTime()) {
                return false;
            }
            if (x.getWaitingTime() != y.getWaitingTime()) {
                return false;
            }
        }
        return true;
    }
}
