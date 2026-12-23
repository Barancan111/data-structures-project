package hospital.structures;

import edu.princeton.cs.algs4.Queue;
import hospital.model.Patient;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Ordinary FIFO waiting line backed by the Princeton algs4 {@link Queue}.
 * It is the baseline policy used in the required priority queue vs. FIFO comparison.
 */
public class FifoPatientQueue implements PatientQueue {

    private final Queue<Patient> queue = new Queue<>();

    @Override
    public void add(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient must not be null.");
        }
        queue.enqueue(patient);
    }

    @Override
    public Patient removeNext() {
        if (queue.isEmpty()) {
            throw new NoSuchElementException("Queue underflow");
        }
        return queue.dequeue();
    }

    @Override
    public Patient peekNext() {
        if (queue.isEmpty()) {
            throw new NoSuchElementException("Queue underflow");
        }
        return queue.peek();
    }

    @Override
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    @Override
    public int size() {
        return queue.size();
    }

    @Override
    public void clear() {
        while (!queue.isEmpty()) {
            queue.dequeue();
        }
    }

    @Override
    public List<Patient> snapshotInOrder() {
        List<Patient> ordered = new ArrayList<>(queue.size());
        for (Patient patient : queue) {
            ordered.add(patient);
        }
        return ordered;
    }

    @Override
    public String implementationName() {
        return "algs4 Queue (linked-list FIFO)";
    }
}
