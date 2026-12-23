package hospital.core;

import edu.princeton.cs.algs4.MinPQ;
import edu.princeton.cs.algs4.Queue;
import edu.princeton.cs.algs4.SeparateChainingHashST;
import hospital.model.ArrivalComparator;
import hospital.model.Patient;
import hospital.model.PatientComparator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Interactive emergency department waiting-room manager.
 *
 * <p>Data structures from the Princeton algs4 library:
 * <ul>
 *   <li>{@link MinPQ} with {@link PatientComparator} - the waiting room, ordered by
 *       urgency first and arrival time second (highest priority = min);</li>
 *   <li>{@link MinPQ} with {@link ArrivalComparator} - patients registered for a future
 *       arrival time (not admitted to the waiting room yet);</li>
 *   <li>{@link Queue} - FIFO log of treated patients;</li>
 *   <li>{@link SeparateChainingHashST} - hash symbol table ("HashST" role in the brief)
 *       mapping patient IDs to patient records for O(1) average lookup.</li>
 * </ul>
 *
 * <p>The clock starts at 08:00 (minute 0). Patients arrive when the clock reaches their
 * arrival time, and each treatment advances the clock by the urgency-dependent service time.
 */
public final class HospitalPrioritySystem {

    private SeparateChainingHashST<String, Patient> records;
    private MinPQ<Patient> waitingRoom;
    private MinPQ<Patient> scheduledArrivals;
    private Queue<Patient> treatedLog;
    private int clock;

    public HospitalPrioritySystem() {
        clear();
    }

    /** Trims and upper-cases a patient ID; rejects null or blank IDs. */
    public static String normalizeId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("Patient ID must not be null.");
        }
        String normalized = id.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Patient ID must not be blank.");
        }
        return normalized;
    }

    /** Removes all patients and resets the clock to 08:00. */
    public void clear() {
        records = new SeparateChainingHashST<>();
        waitingRoom = new MinPQ<>(new PatientComparator());
        scheduledArrivals = new MinPQ<>(new ArrivalComparator());
        treatedLog = new Queue<>();
        clock = 0;
    }

    /**
     * Replaces the current state with a fresh copy of the given dataset.
     * The whole list is validated first, so an invalid dataset leaves the current state
     * untouched.
     *
     * @throws IllegalArgumentException if the list contains null, invalid data or duplicate IDs
     */
    public void loadPatients(List<Patient> patients) {
        if (patients == null) {
            throw new IllegalArgumentException("Patient list must not be null.");
        }
        SeparateChainingHashST<String, Patient> newRecords = new SeparateChainingHashST<>();
        MinPQ<Patient> newScheduled = new MinPQ<>(new ArrivalComparator());
        for (Patient patient : patients) {
            if (patient == null) {
                throw new IllegalArgumentException("Patient list must not contain null entries.");
            }
            String id = normalizeId(patient.getId());
            if (newRecords.contains(id)) {
                throw new IllegalArgumentException("Duplicate patient ID in dataset: " + id);
            }
            Patient stored = new Patient(id, patient.getName(), patient.getUrgency(), patient.getArrivalTime());
            newRecords.put(id, stored);
            newScheduled.insert(stored);
        }
        records = newRecords;
        scheduledArrivals = newScheduled;
        waitingRoom = new MinPQ<>(new PatientComparator());
        treatedLog = new Queue<>();
        clock = 0;
        admitArrivals();
    }

    /**
     * Registers one new patient. If the patient has already arrived by the current clock
     * time, the patient enters the priority waiting room immediately; otherwise the
     * patient waits in the scheduled-arrivals queue.
     *
     * @return the stored patient record
     * @throws IllegalArgumentException if the patient is invalid or the ID already exists
     */
    public Patient registerPatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient must not be null.");
        }
        String id = normalizeId(patient.getId());
        if (records.contains(id)) {
            throw new IllegalArgumentException("A patient with ID " + id + " is already registered.");
        }
        Patient stored = new Patient(id, patient.getName(), patient.getUrgency(), patient.getArrivalTime());
        records.put(id, stored);
        if (stored.getArrivalTime() <= clock) {
            stored.markWaiting();
            waitingRoom.insert(stored);
        } else {
            scheduledArrivals.insert(stored);
        }
        return stored;
    }

    /** Admits every scheduled patient whose arrival time has been reached. */
    private void admitArrivals() {
        while (!scheduledArrivals.isEmpty() && scheduledArrivals.min().getArrivalTime() <= clock) {
            Patient arriving = scheduledArrivals.delMin();
            arriving.markWaiting();
            waitingRoom.insert(arriving);
        }
    }

    /**
     * Treats the next patient in the waiting room (most urgent, then earliest arrival).
     * If the waiting room is empty but future arrivals exist, the clock jumps to the next
     * arrival. Returns null when there is nobody left to treat.
     */
    public Patient treatNext() {
        admitArrivals();
        if (waitingRoom.isEmpty()) {
            if (scheduledArrivals.isEmpty()) {
                return null;
            }
            clock = Math.max(clock, scheduledArrivals.min().getArrivalTime());
            admitArrivals();
        }
        Patient next = waitingRoom.delMin();
        int startTime = Math.max(clock, next.getArrivalTime());
        next.markTreated(startTime);
        clock = next.getFinishTime();
        treatedLog.enqueue(next);
        return next;
    }

    /** Current waiting room in priority order (algs4 MinPQ iterator returns ascending order). */
    public List<Patient> getWaitingList() {
        admitArrivals();
        List<Patient> ordered = new ArrayList<>(waitingRoom.size());
        for (Patient patient : waitingRoom) {
            ordered.add(patient);
        }
        return ordered;
    }

    /** Treated patients in the order they were treated (FIFO log). */
    public List<Patient> getTreatedPatients() {
        List<Patient> ordered = new ArrayList<>(treatedLog.size());
        for (Patient patient : treatedLog) {
            ordered.add(patient);
        }
        return ordered;
    }

    /** All registered patients sorted by arrival time (used for full-shift comparisons). */
    public List<Patient> getAllPatientsByArrival() {
        List<Patient> all = new ArrayList<>(records.size());
        for (String key : records.keys()) {
            all.add(records.get(key));
        }
        all.sort(new ArrivalComparator());
        return all;
    }

    /** Fast lookup by ID; returns null when no such patient exists. */
    public Patient findPatient(String id) {
        if (id == null) {
            return null;
        }
        String normalized = id.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return null;
        }
        return records.get(normalized);
    }

    /**
     * 1-based position of a waiting patient in priority order, or -1 if the patient is
     * unknown, still scheduled, or already treated.
     */
    public int getWaitingPosition(String id) {
        Patient patient = findPatient(id);
        if (patient == null) {
            return -1;
        }
        List<Patient> waiting = getWaitingList();
        for (int i = 0; i < waiting.size(); i++) {
            if (waiting.get(i) == patient) {
                return i + 1;
            }
        }
        return -1;
    }

    /** Simulated clock in minutes since 08:00. */
    public int getCurrentTime() {
        return clock;
    }

    public int getWaitingCount() {
        admitArrivals();
        return waitingRoom.size();
    }

    public int getScheduledCount() {
        admitArrivals();
        return scheduledArrivals.size();
    }

    public int getTreatedCount() {
        return treatedLog.size();
    }

    public int getRegisteredCount() {
        return records.size();
    }
}
