package hospital.model;

import java.util.Comparator;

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
