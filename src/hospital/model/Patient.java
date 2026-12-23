package hospital.model;

import java.util.Objects;

/**
 * A patient record in the Hospital Patient Priority Management System.
 *
 * <p>Each patient has an ID, a name, an urgency level (1 = critical ... 5 = non-urgent),
 * an arrival time (minutes since 08:00) and a status. The fields ID, name, urgency and
 * arrival time are immutable. Status, treatment start time and waiting time are filled in
 * while the simulation runs.</p>
 *
 * <p>Simulation model: the treatment (service) time depends on the urgency level:
 * level 1 = 30 min, level 2 = 20 min, level 3 = 15 min, level 4 = 10 min, level 5 = 5 min.
 * Waiting time = treatment start time - arrival time.</p>
 */
public class Patient {

    public static final int MIN_URGENCY = 1;
    public static final int MAX_URGENCY = 5;

    /** Treatment minutes for urgency levels 1..5 (index 0 is unused). */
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

    /**
     * Creates a new patient. The patient starts with status SCHEDULED.
     *
     * @throws IllegalArgumentException if any field is missing or outside its valid range
     */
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

    /** Checks that an urgency value is in the range 1..5. */
    public static void validateUrgency(int urgency) {
        if (urgency < MIN_URGENCY || urgency > MAX_URGENCY) {
            throw new IllegalArgumentException("Urgency must be between " + MIN_URGENCY + " and "
                    + MAX_URGENCY + ", but was " + urgency + ".");
        }
    }

    /** Human-readable label for an urgency level. */
    public static String urgencyLabel(int urgency) {
        validateUrgency(urgency);
        return URGENCY_LABELS[urgency];
    }

    /** Assumed treatment duration in minutes for the given urgency level. */
    public static int serviceTimeForUrgency(int urgency) {
        validateUrgency(urgency);
        return SERVICE_MINUTES[urgency];
    }

    /**
     * Returns a fresh, untreated copy of this patient. Used by the simulation engine so
     * that batch simulations never modify the original dataset objects.
     */
    public Patient copy() {
        return new Patient(id, name, urgency, arrivalTime);
    }

    /** Marks the patient as arrived and waiting in the queue. */
    public void markWaiting() {
        if (status == PatientStatus.TREATED) {
            throw new IllegalStateException("Treated patient " + id + " cannot re-enter the waiting room.");
        }
        status = PatientStatus.WAITING;
    }

    /** Marks the patient as treated and records the waiting time. */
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

    /** Treatment start time in minutes since 08:00, or -1 if not treated yet. */
    public int getTreatmentStartTime() {
        return treatmentStartTime;
    }

    /** Waiting time in minutes, or -1 if not treated yet. */
    public int getWaitingTime() {
        return waitingTime;
    }

    /** Treatment duration in minutes for this patient's urgency level. */
    public int getServiceTime() {
        return serviceTimeForUrgency(urgency);
    }

    /** Time at which the treatment finishes (only valid after treatment). */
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
