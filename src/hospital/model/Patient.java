package hospital.model;

import java.util.Objects;

public class Patient {
    public static final int MIN_URGENCY = 1;
    public static final int MAX_URGENCY = 5;

    private static final int[] SERVICE_MINUTES = {0, 30, 20, 15, 10, 5};

    private static final String[] URGENCY_LABELS = {
        "", "Critical", "Emergency", "Urgent", "Standard", "Non-urgent"
    };

    private final String id;
    private final String name;
    private final int urgency;
    private final int arrivalTime;

    private PatientStatus status;
    private int treatmentStartTime;
    private int waitingTime;

    public Patient(String id, String name, int urgency, int arrivalTime) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID must not be blank.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient name must not be blank.");
        }
        validateUrgency(urgency);
        if (arrivalTime < 0) {
            throw new IllegalArgumentException("Arrival time must not be negative: " + arrivalTime);
        }
        this.id = id.trim();
        this.name = name.trim();
        this.urgency = urgency;
        this.arrivalTime = arrivalTime;
        this.status = PatientStatus.SCHEDULED;
        this.treatmentStartTime = -1;
        this.waitingTime = -1;
    }

    public static void validateUrgency(int urgency) {
        if (urgency < MIN_URGENCY || urgency > MAX_URGENCY) {
            throw new IllegalArgumentException("Urgency must be between " + MIN_URGENCY + " and "
                    + MAX_URGENCY + ", but was " + urgency + ".");
        }
    }

    public static String urgencyLabel(int urgency) {
        validateUrgency(urgency);
        return URGENCY_LABELS[urgency];
    }

    public static int serviceTimeForUrgency(int urgency) {
        validateUrgency(urgency);
        return SERVICE_MINUTES[urgency];
    }

    public Patient copy() {
        return new Patient(id, name, urgency, arrivalTime);
    }

    public void markWaiting() {
        if (status == PatientStatus.TREATED) {
            throw new IllegalStateException("Treated patient " + id + " cannot re-enter the waiting room.");
        }
        status = PatientStatus.WAITING;
    }

    public void markTreated(int treatmentStartTime) {
        if (status == PatientStatus.TREATED) {
            throw new IllegalStateException("Patient " + id + " was already treated.");
        }
        if (treatmentStartTime < arrivalTime) {
            throw new IllegalArgumentException("Treatment cannot start before arrival (start="
                    + treatmentStartTime + ", arrival=" + arrivalTime + ").");
        }
        this.treatmentStartTime = treatmentStartTime;
        this.waitingTime = treatmentStartTime - arrivalTime;
        this.status = PatientStatus.TREATED;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getUrgency() {
        return urgency;
    }

    public int getArrivalTime() {
        return arrivalTime;
    }

    public PatientStatus getStatus() {
        return status;
    }

    public int getTreatmentStartTime() {
        return treatmentStartTime;
    }

    public int getWaitingTime() {
        return waitingTime;
    }

    public int getServiceTime() {
        return serviceTimeForUrgency(urgency);
    }

    public int getFinishTime() {
        if (status != PatientStatus.TREATED) {
            throw new IllegalStateException("Patient " + id + " has not been treated yet.");
        }
        return treatmentStartTime + getServiceTime();
    }

    public String getUrgencyLabel() {
        return urgencyLabel(urgency);
    }

    public boolean isTreated() {
        return status == PatientStatus.TREATED;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Patient)) {
            return false;
        }
        Patient that = (Patient) other;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("%s (%s, urgency %d - %s, arrival minute %d, status %s)",
                id, name, urgency, urgencyLabel(urgency), arrivalTime, status);
    }
}
