package hospital.model;

import java.util.Comparator;

public final class WaitingTimeComparator implements Comparator<Patient> {
    @Override
    public int compare(Patient first, Patient second) {
        int result = Integer.compare(first.getWaitingTime(), second.getWaitingTime());
        if (result != 0) {
            return result;
        }

        result = Integer.compare(second.getUrgency(), first.getUrgency());
        if (result != 0) {
            return result;
        }

        return second.getId().compareTo(first.getId());
    }
}
