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

public final class HospitalPrioritySystem {
    private SeparateChainingHashST<String, Patient> records;
    private MinPQ<Patient> waitingRoom;
    private MinPQ<Patient> scheduledArrivals;
    private Queue<Patient> treatedLog;
    private int clock;

    public HospitalPrioritySystem() {
        clear();
    }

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

    public void clear() {
        records = new SeparateChainingHashST<>();
        waitingRoom = new MinPQ<>(new PatientComparator());
        scheduledArrivals = new MinPQ<>(new ArrivalComparator());
        treatedLog = new Queue<>();
        clock = 0;
    }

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

    private void admitArrivals() {
        while (!scheduledArrivals.isEmpty() && scheduledArrivals.min().getArrivalTime() <= clock) {
            Patient arriving = scheduledArrivals.delMin();
            arriving.markWaiting();
            waitingRoom.insert(arriving);
        }
    }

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

    public List<Patient> getWaitingList() {
        admitArrivals();
        List<Patient> ordered = new ArrayList<>(waitingRoom.size());
        for (Patient patient : waitingRoom) {
            ordered.add(patient);
        }
        return ordered;
    }

    public List<Patient> getTreatedPatients() {
        List<Patient> ordered = new ArrayList<>(treatedLog.size());
        for (Patient patient : treatedLog) {
            ordered.add(patient);
        }
        return ordered;
    }

    public List<Patient> getAllPatientsByArrival() {
        List<Patient> all = new ArrayList<>(records.size());
        for (String key : records.keys()) {
            all.add(records.get(key));
        }
        all.sort(new ArrivalComparator());
        return all;
    }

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
