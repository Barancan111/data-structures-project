package hospital.model;

/**
 * Lifecycle of a patient inside the emergency department simulation.
 */
public enum PatientStatus {
    /** Registered with the system, but the arrival time has not been reached yet. */
    SCHEDULED,
    /** Arrived and currently waiting to be treated. */
    WAITING,
    /** Treated by the doctor; waiting time and treatment start are recorded. */
    TREATED
}
