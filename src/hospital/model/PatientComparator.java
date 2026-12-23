package hospital.model;

import java.util.Comparator;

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
