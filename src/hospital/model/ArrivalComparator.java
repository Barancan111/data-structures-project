package hospital.model;

import java.util.Comparator;

/**
 * Arrival order: earlier arrival first, ties broken by patient ID.
 * Used for the FIFO baseline queue and for the scheduled-arrival priority queue.
 */
public final class ArrivalComparator implements Comparator<Patient> {

    @Override
    public int compare(Patient first, Patient second) {
        int result = Integer.compare(first.getArrivalTime(), second.getArrivalTime());
        if (result != 0) {
            return result;
        }
        return first.getId().compareTo(second.getId());
    }
}
