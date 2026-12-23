package hospital.core;

import edu.princeton.cs.algs4.MinPQ;
import edu.princeton.cs.algs4.Queue;
import hospital.model.ArrivalComparator;
import hospital.model.Patient;
import hospital.structures.PatientQueue;

import java.util.ArrayList;
import java.util.List;

/**
 * Discrete-event emergency department simulation for a single doctor.
 *
 * <p>Model assumptions:
 * <ul>
 *   <li>The shift starts at 08:00 (minute 0). Each patient becomes available when the
 *       simulated clock reaches the patient's arrival time.</li>
 *   <li>Patients who have arrived but are not treated yet wait in the supplied
 *       {@link PatientQueue}: a priority queue (urgency, then arrival) or a FIFO queue.</li>
 *   <li>Whenever the doctor is free, the next patient is removed from the waiting queue and
 *       treated immediately. The treatment takes {@link Patient#getServiceTime()} minutes
 *       depending on urgency. A patient never waits a negative amount of time.</li>
 *   <li>If nobody is waiting, the clock jumps to the next arrival (the doctor is idle).</li>
 * </ul>
 * The engine only depends on the {@link PatientQueue} abstraction, so the exact same code
 * runs the priority policy and the FIFO baseline; only the queue implementation changes.
 */
public final class SimulationEngine {

    private SimulationEngine() {
    }

    /**
     * Runs one complete shift simulation.
     *
     * @param stream    original patient stream (not modified; every patient is copied)
     * @param queue     empty queue that defines the service policy
     * @param policyName label stored in the result
     * @return waiting-time statistics and treatment order
     */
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

        // Future arrivals are kept in an algs4 MinPQ ordered by arrival time (then ID).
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
            // If the waiting room is empty, the doctor is idle until the next patient arrives.
            if (queue.isEmpty() && !arrivals.isEmpty() && clock < arrivals.min().getArrivalTime()) {
                clock = arrivals.min().getArrivalTime();
            }

            // Admit every patient whose arrival time has been reached.
            while (!arrivals.isEmpty() && arrivals.min().getArrivalTime() <= clock) {
                Patient arriving = arrivals.delMin();
                arriving.markWaiting();
                queue.add(arriving);
            }

            // Serve the next patient chosen by the queue policy.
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
