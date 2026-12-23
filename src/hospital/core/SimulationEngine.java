package hospital.core;

import edu.princeton.cs.algs4.MinPQ;
import edu.princeton.cs.algs4.Queue;
import hospital.model.ArrivalComparator;
import hospital.model.Patient;
import hospital.structures.PatientQueue;

import java.util.ArrayList;
import java.util.List;

public final class SimulationEngine {
    private SimulationEngine() {
    }

    public static SimulationResult run(List<Patient> stream, PatientQueue queue, String policyName) {
        if (stream == null) {
            throw new IllegalArgumentException("Patient stream must not be null.");
        }
        if (queue == null) {
            throw new IllegalArgumentException("Patient queue must not be null.");
        }
        if (policyName == null || policyName.trim().isEmpty()) {
            throw new IllegalArgumentException("Policy name must not be blank.");
        }
        if (!queue.isEmpty()) {
            throw new IllegalArgumentException("The patient queue must be empty before a simulation starts.");
        }

        MinPQ<Patient> arrivals = new MinPQ<>(new ArrivalComparator());
        for (Patient patient : stream) {
            if (patient == null) {
                throw new IllegalArgumentException("Patient stream must not contain null.");
            }
            arrivals.insert(patient.copy());
        }

        Queue<Patient> treated = new Queue<>();
        int clock = 0;

        while (!arrivals.isEmpty() || !queue.isEmpty()) {
            if (queue.isEmpty() && !arrivals.isEmpty() && clock < arrivals.min().getArrivalTime()) {
                clock = arrivals.min().getArrivalTime();
            }

            while (!arrivals.isEmpty() && arrivals.min().getArrivalTime() <= clock) {
                Patient arriving = arrivals.delMin();
                arriving.markWaiting();
                queue.add(arriving);
            }

            Patient next = queue.removeNext();
            int startTime = Math.max(clock, next.getArrivalTime());
            next.markTreated(startTime);
            clock = next.getFinishTime();
            treated.enqueue(next);
        }

        List<Patient> treatedList = new ArrayList<>(treated.size());
        for (Patient patient : treated) {
            treatedList.add(patient);
        }
        return new SimulationResult(policyName, queue.implementationName(), treatedList);
    }
}
