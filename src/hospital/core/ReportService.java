package hospital.core;

import edu.princeton.cs.algs4.MaxPQ;
import edu.princeton.cs.algs4.Merge;
import hospital.model.Patient;
import hospital.model.WaitingTimeComparator;

import java.util.ArrayList;
import java.util.List;

/**
 * Report helpers that order treated patients by waiting time.
 * Demonstrates two different approaches:
 * <ul>
 *   <li>complete ordering with the algs4 Merge sort (O(n log n), stable), and</li>
 *   <li>top-k longest waits with the algs4 MaxPQ (O(n + k log n)).</li>
 * </ul>
 */
public final class ReportService {

    private ReportService() {
    }

    /**
     * Wrapper whose natural ordering is "longest waiting time first" so that the
     * Comparable-based algs4 sorting algorithms can be used directly.
     */
    private static final class WaitingTimeEntry implements Comparable<WaitingTimeEntry> {
        private final Patient patient;

        WaitingTimeEntry(Patient patient) {
            this.patient = patient;
        }

        @Override
        public int compareTo(WaitingTimeEntry other) {
            int result = Integer.compare(other.patient.getWaitingTime(), this.patient.getWaitingTime());
            if (result != 0) {
                return result;
            }
            result = Integer.compare(this.patient.getUrgency(), other.patient.getUrgency());
            if (result != 0) {
                return result;
            }
            return this.patient.getId().compareTo(other.patient.getId());
        }
    }

    /**
     * Returns the treated patients sorted by waiting time, longest wait first
     * (ties: more urgent first, then patient ID). Uses algs4 Merge.sort.
     */
    public static List<Patient> longestWaitsFirst(List<Patient> treatedPatients) {
        if (treatedPatients == null) {
            throw new IllegalArgumentException("Patient list must not be null.");
        }
        WaitingTimeEntry[] entries = new WaitingTimeEntry[treatedPatients.size()];
        for (int i = 0; i < treatedPatients.size(); i++) {
            Patient patient = treatedPatients.get(i);
            if (patient == null || !patient.isTreated()) {
                throw new IllegalArgumentException("All patients must be treated.");
            }
            entries[i] = new WaitingTimeEntry(patient);
        }
        Merge.sort(entries);                     // algs4 top-down mergesort: O(n log n)
        List<Patient> ordered = new ArrayList<>(entries.length);
        for (WaitingTimeEntry entry : entries) {
            ordered.add(entry.patient);
        }
        return ordered;
    }

    /**
     * Returns the up-to-k longest waiting treated patients using algs4 MaxPQ.
     * Ties are resolved by urgency (more urgent first) and then patient ID.
     */
    public static List<Patient> topLongestWaits(List<Patient> treatedPatients, int k) {
        if (treatedPatients == null) {
            throw new IllegalArgumentException("Patient list must not be null.");
        }
        if (k < 0) {
            throw new IllegalArgumentException("k must not be negative: " + k);
        }
        MaxPQ<Patient> maxPQ = new MaxPQ<>(new WaitingTimeComparator());
        for (Patient patient : treatedPatients) {
            if (patient == null || !patient.isTreated()) {
                throw new IllegalArgumentException("All patients must be treated.");
            }
            maxPQ.insert(patient);
        }
        List<Patient> result = new ArrayList<>(Math.min(k, maxPQ.size()));
        for (int i = 0; i < k && !maxPQ.isEmpty(); i++) {
            result.add(maxPQ.delMax());
        }
        return result;
    }
}
