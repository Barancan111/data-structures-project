package hospital.structures;

import hospital.model.Patient;
import hospital.model.PatientComparator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

public class BinaryHeapPriorityQueue implements PatientQueue {
    private static final int INITIAL_CAPACITY = 16;

    private Patient[] heap;
    private int size;
    private final Comparator<Patient> comparator;
    private long comparisons;

    public BinaryHeapPriorityQueue(Comparator<Patient> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator must not be null.");
        }
        this.comparator = comparator;
        this.heap = new Patient[INITIAL_CAPACITY + 1];
        this.size = 0;
        this.comparisons = 0;
    }

    public BinaryHeapPriorityQueue() {
        this(new PatientComparator());
    }

    @Override
    public void add(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient must not be null.");
        }
        if (size == heap.length - 1) {
            resize(2 * (heap.length - 1));
        }
        heap[++size] = patient;
        swim(size);
    }

    @Override
    public Patient removeNext() {
        if (isEmpty()) {
            throw new NoSuchElementException("Priority queue underflow");
        }
        Patient highestPriority = heap[1];
        exchange(1, size);
        heap[size] = null;
        size--;
        sink(1);
        if ((heap.length - 1) > INITIAL_CAPACITY && size <= (heap.length - 1) / 4) {
            resize((heap.length - 1) / 2);
        }
        return highestPriority;
    }

    @Override
    public Patient peekNext() {
        if (isEmpty()) {
            throw new NoSuchElementException("Priority queue underflow");
        }
        return heap[1];
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public void clear() {
        Arrays.fill(heap, 1, size + 1, null);
        size = 0;
    }

    @Override
    public List<Patient> snapshotInOrder() {
        Patient[] copy = Arrays.copyOf(heap, size + 1);
        int remaining = size;
        List<Patient> ordered = new ArrayList<>(size);
        while (remaining > 0) {
            ordered.add(copy[1]);
            exchange(copy, 1, remaining);
            copy[remaining] = null;
            remaining--;
            sinkOn(copy, remaining, 1, false);
        }
        return ordered;
    }

    @Override
    public String implementationName() {
        return "Own binary min-heap (BinaryHeapPriorityQueue)";
    }

    public long getComparisons() {
        return comparisons;
    }

    public void resetComparisons() {
        comparisons = 0;
    }

    public boolean isMinHeapOrdered() {
        for (int child = 2; child <= size; child++) {
            if (comparator.compare(heap[child / 2], heap[child]) > 0) {
                return false;
            }
        }
        return true;
    }

    private void swim(int k) {
        while (k > 1) {
            int parent = k / 2;
            if (!greater(parent, k)) {
                break;
            }
            exchange(parent, k);
            k = parent;
        }
    }

    private void sink(int k) {
        sinkOn(heap, size, k, true);
    }

    private void sinkOn(Patient[] array, int heapSize, int k, boolean countComparisons) {
        while (2 * k <= heapSize) {
            int child = 2 * k;
            if (child < heapSize && compareForHeap(array, child, child + 1, countComparisons) > 0) {
                child++;
            }
            if (compareForHeap(array, k, child, countComparisons) <= 0) {
                break;
            }
            exchange(array, k, child);
            k = child;
        }
    }

    private boolean greater(int i, int j) {
        comparisons++;
        return comparator.compare(heap[i], heap[j]) > 0;
    }

    private int compareForHeap(Patient[] array, int i, int j, boolean countComparisons) {
        if (countComparisons) {
            comparisons++;
        }
        return comparator.compare(array[i], array[j]);
    }

    private void exchange(int i, int j) {
        exchange(heap, i, j);
    }

    private static void exchange(Patient[] array, int i, int j) {
        Patient temp = array[i];
        array[i] = array[j];
        array[j] = temp;
    }

    private void resize(int newCapacity) {
        Patient[] copy = new Patient[newCapacity + 1];
        for (int i = 1; i <= size; i++) {
            copy[i] = heap[i];
        }
        heap = copy;
    }
}
