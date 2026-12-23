package hospital.model;

import java.util.Comparator;

/**
 * Priority order used by the emergency department waiting room
 * (the Java Comparator required by the project brief).
 *
 * <p>Ordering rules:
 * <ol>
 *   <li>lower urgency number first (1 = critical is treated before 5 = non-urgent);</li>
 *   <li>if urgency is equal, the patient who arrived earlier goes first;</li>
 *   <li>if both are equal, patient ID is used as a deterministic tie-breaker.</li>
 * </ol>
 * This comparator defines a total order on patients, so the binary heap order is unique.
 */
public final class PatientComparator implements Comparator<Patient> {

    @Override
    public int compare(Patient first, Patient second) {
        int result = Integer.compare(first.getUrgency(), second.getUrgency());
        if (result != 0) {
            return result;
        }
        result = Integer.compare(first.getArrivalTime(), second.getArrivalTime());
        if (result != 0) {
            return result;
        }
        return first.getId().compareTo(second.getId());
    }
}
