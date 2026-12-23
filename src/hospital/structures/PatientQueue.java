package hospital.structures;

import hospital.model.Patient;

import java.util.List;

/**
 * Common abstraction for every waiting-room policy so that the same simulation engine
 * can process a patient stream with a priority queue or with a plain FIFO queue.
 */
public interface PatientQueue {

    /** Adds a patient to the queue. */
    void add(Patient patient);

    /**
     * Removes and returns the next patient according to the queue policy
     * (highest priority for a priority queue, earliest arrival for a FIFO queue).
     *
     * @throws java.util.NoSuchElementException if the queue is empty
     */
    Patient removeNext();

    /**
     * Returns (without removing) the next patient according to the queue policy.
     *
     * @throws java.util.NoSuchElementException if the queue is empty
     */
    Patient peekNext();

    boolean isEmpty();

    int size();

    /** Removes all patients from the queue. */
    void clear();

    /**
     * Returns the patients in the order they would be removed, without modifying the queue.
     */
    List<Patient> snapshotInOrder();

    /** Human-readable name of the underlying implementation (for reports). */
    String implementationName();
}
