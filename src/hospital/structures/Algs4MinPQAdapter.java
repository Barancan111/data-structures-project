package hospital.structures;

import edu.princeton.cs.algs4.MinPQ;
import hospital.model.Patient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Adapter that exposes the Princeton algs4 {@link MinPQ} (binary heap) through the
 * {@link PatientQueue} interface, so it can be used interchangeably with the
 * student-written {@link BinaryHeapPriorityQueue} and the FIFO queue.
 */
public class Algs4MinPQAdapter implements PatientQueue {

    private final MinPQ<Patient> priorityQueue;

    public Algs4MinPQAdapter(Comparator<Patient> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator must not be null.");
        }
        this.priorityQueue = new MinPQ<>(comparator);
    }

    @Override
    public void add(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient must not be null.");
        }
        priorityQueue.insert(patient);
    }

    @Override
    public Patient removeNext() {
        if (priorityQueue.isEmpty()) {
            throw new NoSuchElementException("Priority queue underflow");
        }
        return priorityQueue.delMin();
    }

    @Override
    public Patient peekNext() {
        if (priorityQueue.isEmpty()) {
            throw new NoSuchElementException("Priority queue underflow");
        }
        return priorityQueue.min();
    }

    @Override
    public boolean isEmpty() {
        return priorityQueue.isEmpty();
    }

    @Override
    public int size() {
        return priorityQueue.size();
    }

    @Override
    public void clear() {
        while (!priorityQueue.isEmpty()) {
            priorityQueue.delMin();
        }
    }

    /**
     * algs4 MinPQ's iterator returns the keys in ascending order without modifying the
     * priority queue (it iterates over a private copy).
     */
    @Override
    public List<Patient> snapshotInOrder() {
        List<Patient> ordered = new ArrayList<>(priorityQueue.size());
        for (Patient patient : priorityQueue) {
            ordered.add(patient);
        }
        return ordered;
    }

    @Override
    public String implementationName() {
        return "algs4 MinPQ (binary heap)";
    }
}
