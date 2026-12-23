package hospital.model;

import java.util.Comparator;

/**
 * Ordering used with algs4 MaxPQ to report the longest waiting times:
 * longer waiting time is "greater" (so it is removed first by delMax),
 * ties are broken by more urgent first, then smaller patient ID first.
 * Only meaningful for treated patients (waiting time >= 0).
 */
public final class WaitingTimeComparator implements Comparator<Patient> {

    @Override
    public int compare(Patient first, Patient second) {
        // Larger waiting time = greater element, because MaxPQ removes the greatest.
        int result = Integer.compare(first.getWaitingTime(), second.getWaitingTime());
        if (result != 0) {
            return result;
        }
        // Same waiting time: the more urgent patient (smaller urgency number) is greater.
        result = Integer.compare(second.getUrgency(), first.getUrgency());
        if (result != 0) {
            return result;
        }
        // Same waiting time and urgency: deterministic order by ID.
        return second.getId().compareTo(first.getId());
    }
}
