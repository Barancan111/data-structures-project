package hospital.core;

import hospital.model.Patient;
import hospital.model.PatientStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable outcome of one complete simulation run (or of the interactive session).
 * It stores the treated patients and the waiting-time statistics per urgency level.
 */
public class SimulationResult {

    private final String policyName;
    private final String queueImplementation;
    private final List<Patient> treatedPatients;
    private final int[] countByUrgency = new int[Patient.MAX_URGENCY + 1];
    private final long[] totalWaitByUrgency = new long[Patient.MAX_URGENCY + 1];
    private final int[] maxWaitByUrgency = new int[Patient.MAX_URGENCY + 1];
    private final int totalWaitingTime;
    private final int maxWaitingTime;
    private final int completionTime;

    /**
     * @param policyName         description of the policy (e.g. "Priority queue")
     * @param queueImplementation name of the queue implementation used
     * @param treatedPatients    treated patients in the order they were treated
     */
    public SimulationResult(String policyName, String queueImplementation, List<Patient> treatedPatients) {
        if (policyName == null || queueImplementation == null || treatedPatients == null) {
            throw new IllegalArgumentException("Policy name, implementation name and patient list are required.");
        }
        List<Patient> copy = new ArrayList<>(treatedPatients.size());
        int totalWait = 0;
        int maxWait = 0;
        int maxFinish = 0;
        for (Patient patient : treatedPatients) {
            if (patient == null) {
                throw new IllegalArgumentException("Treated patient list must not contain null.");
            }
            if (patient.getStatus() != PatientStatus.TREATED || patient.getWaitingTime() < 0) {
                throw new IllegalArgumentException("Patient " + patient.getId() + " has not been treated.");
            }
            copy.add(patient);
            int level = patient.getUrgency();
            countByUrgency[level]++;
            totalWaitByUrgency[level] += patient.getWaitingTime();
            maxWaitByUrgency[level] = Math.max(maxWaitByUrgency[level], patient.getWaitingTime());
            totalWait += patient.getWaitingTime();
            maxWait = Math.max(maxWait, patient.getWaitingTime());
            maxFinish = Math.max(maxFinish, patient.getFinishTime());
        }
        this.policyName = policyName;
        this.queueImplementation = queueImplementation;
        this.treatedPatients = Collections.unmodifiableList(copy);
        this.totalWaitingTime = totalWait;
        this.maxWaitingTime = maxWait;
        this.completionTime = maxFinish;
    }

    public String getPolicyName() {
        return policyName;
    }

    public String getQueueImplementation() {
        return queueImplementation;
    }

    /** Treated patients in treatment order (unmodifiable). */
    public List<Patient> getTreatedPatients() {
        return treatedPatients;
    }

    public int getTreatedCount() {
        return treatedPatients.size();
    }

    /** Number of treated patients at a given urgency level. */
    public int getCount(int urgency) {
        Patient.validateUrgency(urgency);
        return countByUrgency[urgency];
    }

    /** Average waiting time (minutes) of treated patients at a given urgency level. */
    public double getAverageWait(int urgency) {
        Patient.validateUrgency(urgency);
        if (countByUrgency[urgency] == 0) {
            return 0.0;
        }
        return (double) totalWaitByUrgency[urgency] / countByUrgency[urgency];
    }

    /** Maximum waiting time (minutes) of treated patients at a given urgency level. */
    public int getMaxWait(int urgency) {
        Patient.validateUrgency(urgency);
        return maxWaitByUrgency[urgency];
    }

    /** Number of treated patients whose urgency is in [from, to]. */
    public int getCount(int from, int to) {
        validateRange(from, to);
        int sum = 0;
        for (int level = from; level <= to; level++) {
            sum += countByUrgency[level];
        }
        return sum;
    }

    /** Average waiting time of treated patients whose urgency is in [from, to]. */
    public double getAverageWait(int from, int to) {
        validateRange(from, to);
        int count = 0;
        long sum = 0;
        for (int level = from; level <= to; level++) {
            count += countByUrgency[level];
            sum += totalWaitByUrgency[level];
        }
        return count == 0 ? 0.0 : (double) sum / count;
    }

    /** Maximum waiting time of treated patients whose urgency is in [from, to]. */
    public int getMaxWait(int from, int to) {
        validateRange(from, to);
        int max = 0;
        for (int level = from; level <= to; level++) {
            max = Math.max(max, maxWaitByUrgency[level]);
        }
        return max;
    }

    public double getOverallAverageWait() {
        return treatedPatients.isEmpty() ? 0.0 : (double) totalWaitingTime / treatedPatients.size();
    }

    public int getOverallMaxWait() {
        return maxWaitingTime;
    }

    public int getTotalWaitingTime() {
        return totalWaitingTime;
    }

    /** Time (minutes since 08:00) at which the last treatment finished. */
    public int getCompletionTime() {
        return completionTime;
    }

    private static void validateRange(int from, int to) {
        if (from < Patient.MIN_URGENCY || to > Patient.MAX_URGENCY || from > to) {
            throw new IllegalArgumentException("Urgency range must satisfy 1 <= from <= to <= 5.");
        }
    }
}
