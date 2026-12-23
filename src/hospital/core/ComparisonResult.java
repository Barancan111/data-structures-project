package hospital.core;

import hospital.model.Patient;

import java.util.List;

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

    public SimulationResult getPriorityResult() {
        return priorityResult;
    }

    public SimulationResult getFifoResult() {
        return fifoResult;
    }

    public SimulationResult getAlgs4PriorityResult() {
        return algs4PriorityResult;
    }

    public boolean isPriorityMatchesAlgs4() {
        return priorityMatchesAlgs4;
    }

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
