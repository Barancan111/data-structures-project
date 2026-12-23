package hospital.app;

import hospital.core.ComparisonResult;
import hospital.core.ReportService;
import hospital.core.SimulationResult;
import hospital.model.Patient;
import hospital.model.PatientStatus;

import java.util.List;
import java.util.Locale;

/**
 * Formats all console output of the application (tables and reports).
 * Numbers always use Locale.ROOT so that decimal separators are consistent.
 */
public final class ConsoleFormatter {

    private ConsoleFormatter() {
    }

    private static String f(String format, Object... args) {
        return String.format(Locale.ROOT, format, args);
    }

    private static String line(char character, int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(character);
        }
        return builder.toString();
    }

    /** Shortens a text to width or pads it with spaces to exactly width characters. */
    private static String fit(String text, int width) {
        if (text.length() > width) {
            return width <= 2 ? text.substring(0, width) : text.substring(0, width - 2) + "..";
        }
        return f("%-" + width + "s", text);
    }

    /**
     * Formats a minute offset from 08:00 as HH:MM (24-hour clock). When the simulated
     * clock passes midnight a day suffix is added, e.g. 02:10+1d for minute 1090.
     */
    public static String clock(int minute) {
        if (minute < 0) {
            throw new IllegalArgumentException("Minute must not be negative: " + minute);
        }
        int total = 8 * 60 + minute;
        int days = total / (24 * 60);
        int withinDay = total % (24 * 60);
        String base = f("%02d:%02d", withinDay / 60, withinDay % 60);
        return days == 0 ? base : base + "+" + days + "d";
    }

    public static String urgencyText(int urgency) {
        return urgency + " - " + Patient.urgencyLabel(urgency);
    }

    // ------------------------------------------------------------------
    // Waiting list, treatment, lookup, log
    // ------------------------------------------------------------------

    public static String formatWaitingList(List<Patient> waiting, int currentTime, int scheduledCount, int maxRows) {
        StringBuilder sb = new StringBuilder();
        sb.append(line('=', 96)).append('\n');
        sb.append(f(" WAITING LIST IN PRIORITY ORDER (urgency, then arrival time)      current time: %s (minute %d)%n",
                clock(currentTime), currentTime));
        sb.append(line('-', 96)).append('\n');
        sb.append(f(" %4s  %-7s %-20s %-16s %-8s %10s%n", "Rank", "ID", "Name", "Urgency", "Arrived", "Waited"));
        sb.append(line('-', 96)).append('\n');
        int shown = Math.min(Math.max(maxRows, 0), waiting.size());
        for (int i = 0; i < shown; i++) {
            Patient patient = waiting.get(i);
            int waitedSoFar = Math.max(0, currentTime - patient.getArrivalTime());
            sb.append(f(" %4d  %-7s %-20s %-16s %-8s %5d min%n",
                    i + 1, patient.getId(), fit(patient.getName(), 20), urgencyText(patient.getUrgency()),
                    clock(patient.getArrivalTime()), waitedSoFar));
        }
        sb.append(line('-', 96)).append('\n');
        if (waiting.size() > shown) {
            sb.append(f(" Showing the top %d of %d waiting patients (%d more are waiting, not shown).%n",
                    shown, waiting.size(), waiting.size() - shown));
        } else {
            sb.append(f(" Total waiting patients: %d%n", waiting.size()));
        }
        sb.append(f(" Patients still scheduled to arrive later (not in the waiting list yet): %d%n", scheduledCount));
        sb.append(line('=', 96)).append('\n');
        return sb.toString();
    }

    public static String formatTreatment(Patient patient) {
        StringBuilder sb = new StringBuilder();
        sb.append(line('=', 80)).append('\n');
        sb.append(" TREATED NEXT PATIENT\n");
        sb.append(line('=', 80)).append('\n');
        sb.append(f(" Patient            : %s - %s%n", patient.getId(), patient.getName()));
        sb.append(f(" Urgency            : %s  (service time %d min)%n",
                urgencyText(patient.getUrgency()), patient.getServiceTime()));
        sb.append(f(" Arrived            : %s (minute %d)%n",
                clock(patient.getArrivalTime()), patient.getArrivalTime()));
        sb.append(f(" Treatment start    : %s (minute %d)%n",
                clock(patient.getTreatmentStartTime()), patient.getTreatmentStartTime()));
        sb.append(f(" Waiting time       : %d min%n", patient.getWaitingTime()));
        sb.append(f(" Treatment finishes : %s (minute %d)%n",
                clock(patient.getFinishTime()), patient.getFinishTime()));
        sb.append(line('=', 80)).append('\n');
        return sb.toString();
    }

    public static String formatPatientDetail(Patient patient, int currentTime, int waitingPosition, int waitingTotal) {
        StringBuilder sb = new StringBuilder();
        sb.append(line('=', 84)).append('\n');
        sb.append(" PATIENT DETAILS\n");
        sb.append(line('=', 84)).append('\n');
        sb.append(f(" Patient ID      : %s%n", patient.getId()));
        sb.append(f(" Name            : %s%n", patient.getName()));
        sb.append(f(" Urgency         : %s%n", urgencyText(patient.getUrgency())));
        sb.append(f(" Arrival time    : %s (minute %d)%n", clock(patient.getArrivalTime()), patient.getArrivalTime()));
        sb.append(f(" Service time    : %d min%n", patient.getServiceTime()));
        if (patient.getStatus() == PatientStatus.WAITING) {
            sb.append(f(" Status          : WAITING - position %d of %d in the priority queue%n",
                    waitingPosition, waitingTotal));
            sb.append(f(" Waited so far   : %d min (current time %s, minute %d)%n",
                    Math.max(0, currentTime - patient.getArrivalTime()), clock(currentTime), currentTime));
        } else if (patient.getStatus() == PatientStatus.SCHEDULED) {
            sb.append(" Status          : SCHEDULED - has not arrived yet\n");
            sb.append(f(" Arrives in      : %d min (at %s, minute %d)%n",
                    Math.max(0, patient.getArrivalTime() - currentTime), clock(patient.getArrivalTime()),
                    patient.getArrivalTime()));
        } else {
            sb.append(" Status          : TREATED\n");
            sb.append(f(" Treatment start : %s (minute %d)%n",
                    clock(patient.getTreatmentStartTime()), patient.getTreatmentStartTime()));
            sb.append(f(" Waiting time    : %d min%n", patient.getWaitingTime()));
            sb.append(f(" Treatment finish: %s (minute %d)%n",
                    clock(patient.getFinishTime()), patient.getFinishTime()));
        }
        sb.append(line('=', 84)).append('\n');
        return sb.toString();
    }

    public static String formatTreatedLog(List<Patient> treated, int currentTime) {
        StringBuilder sb = new StringBuilder();
        sb.append(line('=', 96)).append('\n');
        sb.append(f(" TREATED-PATIENT LOG (treatment order = FIFO log)      current time: %s (minute %d)%n",
                clock(currentTime), currentTime));
        sb.append(line('-', 96)).append('\n');
        sb.append(f(" %3s  %-7s %-20s %-12s %-8s %-8s %9s %9s%n",
                "#", "ID", "Name", "Urgency", "Arrived", "Started", "Waited", "Service"));
        sb.append(line('-', 96)).append('\n');
        int number = 0;
        for (Patient patient : treated) {
            number++;
            sb.append(f(" %3d  %-7s %-20s %-12s %-8s %-8s %6d min %6d min%n",
                    number, patient.getId(), fit(patient.getName(), 20), urgencyText(patient.getUrgency()),
                    clock(patient.getArrivalTime()), clock(patient.getTreatmentStartTime()),
                    patient.getWaitingTime(), patient.getServiceTime()));
        }
        sb.append(line('-', 96)).append('\n');
        sb.append(f(" Total treated patients: %d%n", treated.size()));
        sb.append(line('=', 96)).append('\n');
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Simulation summary
    // ------------------------------------------------------------------

    public static String formatSimulationSummary(SimulationResult result, String title) {
        StringBuilder sb = new StringBuilder();
        sb.append(line('=', 96)).append('\n');
        sb.append(" ").append(title).append('\n');
        sb.append(f(" Policy            : %s%n", result.getPolicyName()));
        sb.append(f(" Queue structure   : %s%n", result.getQueueImplementation()));
        sb.append(f(" Treated patients  : %d%n", result.getTreatedCount()));
        sb.append(f(" Completion time   : %s (minute %d)%n",
                clock(result.getCompletionTime()), result.getCompletionTime()));
        sb.append(line('-', 96)).append('\n');
        sb.append(f(" %-7s %-14s %8s %16s %16s%n",
                "Urgency", "Label", "Treated", "Avg wait (min)", "Max wait (min)"));
        sb.append(line('-', 96)).append('\n');
        for (int level = Patient.MIN_URGENCY; level <= Patient.MAX_URGENCY; level++) {
            sb.append(f(" %-7d %-14s %8d %16.2f %16d%n",
                    level, Patient.urgencyLabel(level), result.getCount(level),
                    result.getAverageWait(level), result.getMaxWait(level)));
        }
        sb.append(line('-', 96)).append('\n');
        sb.append(f(" %-22s %8d %16.2f %16d%n", "All patients", result.getTreatedCount(),
                result.getOverallAverageWait(), result.getOverallMaxWait()));
        sb.append(f(" %-22s %8d %16.2f %16d%n", "Critical (levels 1-2)", result.getCount(1, 2),
                result.getAverageWait(1, 2), result.getMaxWait(1, 2)));
        sb.append(line('-', 96)).append('\n');
        List<Patient> longest = ReportService.topLongestWaits(result.getTreatedPatients(), 5);
        sb.append(" Top 5 longest waits (algs4 MaxPQ):\n");
        if (longest.isEmpty()) {
            sb.append("   (no treated patients)\n");
        } else {
            sb.append(f("  %4s  %-7s %-20s %-5s %-8s %-8s %9s%n",
                    "Rank", "ID", "Name", "Urg", "Arrived", "Started", "Waited"));
            int rank = 0;
            for (Patient patient : longest) {
                rank++;
                sb.append(f("  %4d  %-7s %-20s %-5d %-8s %-8s %6d min%n",
                        rank, patient.getId(), fit(patient.getName(), 20), patient.getUrgency(),
                        clock(patient.getArrivalTime()), clock(patient.getTreatmentStartTime()),
                        patient.getWaitingTime()));
            }
        }
        sb.append(line('=', 96)).append('\n');
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Policy comparison
    // ------------------------------------------------------------------

    public static String formatComparison(ComparisonResult comparison) {
        SimulationResult priority = comparison.getPriorityResult();
        SimulationResult fifo = comparison.getFifoResult();
        int total = priority.getTreatedCount();

        StringBuilder sb = new StringBuilder();
        sb.append(line('=', 104)).append('\n');
        sb.append(f(" POLICY COMPARISON: PRIORITY QUEUE vs FIFO QUEUE  (same patient stream, N = %d)%n", total));
        sb.append(f(" Priority policy   : %s%n", priority.getPolicyName()));
        sb.append(f(" Priority queue    : %s%n", priority.getQueueImplementation()));
        sb.append(f(" FIFO policy       : %s%n", fifo.getPolicyName()));
        sb.append(f(" FIFO queue        : %s%n", fifo.getQueueImplementation()));
        sb.append(" Clock notation    : HH:MM = day of the shift; HH:MM+Nd = N day(s) after 08:00 (e.g. 02:10+2d).\n");
        sb.append(f(" Verification      : own binary heap matches algs4 MinPQ (order and waiting times): %s%n",
                comparison.isPriorityMatchesAlgs4() ? "YES" : "NO"));
        sb.append(line('-', 104)).append('\n');
        sb.append(f(" %-8s %-12s %8s %14s %15s %11s %9s %9s%n",
                "Urgency", "Label", "Treated", "PQ avg (min)", "FIFO avg (min)", "Diff avg", "PQ max", "FIFO max"));
        sb.append(line('-', 104)).append('\n');
        for (int level = Patient.MIN_URGENCY; level <= Patient.MAX_URGENCY; level++) {
            double pqAvg = priority.getAverageWait(level);
            double fifoAvg = fifo.getAverageWait(level);
            sb.append(f(" %-8d %-12s %8d %14.2f %15.2f %+11.2f %9d %9d%n",
                    level, Patient.urgencyLabel(level), priority.getCount(level), pqAvg, fifoAvg,
                    pqAvg - fifoAvg, priority.getMaxWait(level), fifo.getMaxWait(level)));
        }
        sb.append(line('-', 104)).append('\n');
        sb.append(f(" %-22s %8d %14.2f %15.2f %+11.2f %9d %9d%n",
                "All patients", total, priority.getOverallAverageWait(), fifo.getOverallAverageWait(),
                priority.getOverallAverageWait() - fifo.getOverallAverageWait(),
                priority.getOverallMaxWait(), fifo.getOverallMaxWait()));
        sb.append(f(" %-22s %8d %14.2f %15.2f %+11.2f %9d %9d%n",
                "Critical (levels 1-2)", priority.getCount(1, 2),
                priority.getAverageWait(1, 2), fifo.getAverageWait(1, 2),
                priority.getAverageWait(1, 2) - fifo.getAverageWait(1, 2),
                priority.getMaxWait(1, 2), fifo.getMaxWait(1, 2)));
        sb.append(line('-', 104)).append('\n');
        sb.append(" Change in average waiting time (negative percentage = priority queue is faster):\n");
        for (int level = Patient.MIN_URGENCY; level <= Patient.MAX_URGENCY; level++) {
            sb.append(f("   Level %d (%-10s) : %s%n", level, Patient.urgencyLabel(level),
                    describeChange(priority.getAverageWait(level), fifo.getAverageWait(level))));
        }
        sb.append(f("   Critical levels 1-2    : %s%n",
                describeChange(priority.getAverageWait(1, 2), fifo.getAverageWait(1, 2))));
        sb.append(f("   All patients           : %s%n",
                describeChange(priority.getOverallAverageWait(), fifo.getOverallAverageWait())));
        sb.append(line('-', 104)).append('\n');
        sb.append(f(" Interpretation:%n"));
        sb.append(f("   - Critical patients (levels 1-2) wait %s on average under the priority queue.%n",
                describeDifference(priority.getAverageWait(1, 2), fifo.getAverageWait(1, 2))));
        sb.append(f("   - Non-urgent patients (level 5) wait %s on average: this is the intended trade-off.%n",
                describeDifference(priority.getAverageWait(5), fifo.getAverageWait(5))));
        sb.append(f("   - Total workload is identical; only the service order changes. Heap add/remove is O(log N),%n"));
        sb.append(f("     while FIFO enqueue/dequeue is O(1), so the priority queue spends more time per operation.%n"));
        sb.append(line('-', 104)).append('\n');
        appendLongestWaits(sb, "Top 3 longest waits under the PRIORITY policy (algs4 Merge.sort, longest first):",
                priority, 3);
        sb.append('\n');
        appendLongestWaits(sb, "Top 3 longest waits under the FIFO policy (algs4 Merge.sort, longest first):",
                fifo, 3);
        sb.append(line('=', 104)).append('\n');
        return sb.toString();
    }

    private static void appendLongestWaits(StringBuilder sb, String title, SimulationResult result, int k) {
        sb.append(" ").append(title).append('\n');
        List<Patient> ordered = ReportService.longestWaitsFirst(result.getTreatedPatients());
        int shown = Math.min(k, ordered.size());
        if (shown == 0) {
            sb.append("   (no treated patients)\n");
            return;
        }
        for (int i = 0; i < shown; i++) {
            Patient patient = ordered.get(i);
            sb.append(f("   %s  %-20s urgency %d  waited %d min (arrived %s, started %s)%n",
                    patient.getId(), fit(patient.getName(), 20), patient.getUrgency(),
                    patient.getWaitingTime(), clock(patient.getArrivalTime()),
                    clock(patient.getTreatmentStartTime())));
        }
    }

    /** Returns e.g. "79.4% less", "12.5% more" or "unchanged" for priorityValue vs fifoValue. */
    public static String describeChange(double priorityValue, double fifoValue) {
        if (fifoValue == 0.0) {
            return priorityValue == 0.0 ? "unchanged" : "n/a (FIFO average is 0)";
        }
        double percent = 100.0 * (priorityValue - fifoValue) / fifoValue;
        if (Math.abs(percent) < 0.05) {
            return "unchanged";
        }
        return percent < 0 ? f("%.1f%% less", -percent) : f("%.1f%% more", percent);
    }

    /** A phrase for the interpretation block, e.g. "79.4% less" / "5.0% more". */
    public static String describeDifference(double priorityValue, double fifoValue) {
        return describeChange(priorityValue, fifoValue);
    }
}
