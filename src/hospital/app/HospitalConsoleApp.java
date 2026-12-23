package hospital.app;

import hospital.benchmark.PerformanceBenchmark;
import hospital.core.ComparisonResult;
import hospital.core.HospitalPrioritySystem;
import hospital.core.PolicyComparison;
import hospital.core.SimulationResult;
import hospital.io.PatientCsvReader;
import hospital.io.PatientDatasetGenerator;
import hospital.model.Patient;
import hospital.model.PatientStatus;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Menu-driven console user interface for the Hospital Patient Priority Management System.
 */
public class HospitalConsoleApp {

    private static final String DEFAULT_DATASET = "data/patients.csv";
    private static final String DEFAULT_GENERATED_DATASET = "data/generated_patients.csv";
    private static final int WAITING_LIST_DISPLAY_LIMIT = 25;

    private final Scanner in;
    private final PrintStream out;
    private final HospitalPrioritySystem system;
    private String loadedFile;

    public HospitalConsoleApp(Scanner in, PrintStream out) {
        if (in == null || out == null) {
            throw new IllegalArgumentException("Scanner and PrintStream are required.");
        }
        this.in = in;
        this.out = out;
        this.system = new HospitalPrioritySystem();
    }

    private static String f(String format, Object... args) {
        return String.format(Locale.ROOT, format, args);
    }

    public void run() {
        printWelcome();
        autoLoadDefaultDataset();

        boolean running = true;
        while (running) {
            out.println();
            printStatusBar();
            printMenu();
            Integer choice = readInt("Enter your choice: ", 0, 10);
            if (choice == null) {
                out.println();
                out.println("Input closed. Exiting.");
                break;
            }
            out.println();
            switch (choice) {
                case 1 -> loadPatientsFromCsv();
                case 2 -> registerPatient();
                case 3 -> showWaitingList();
                case 4 -> treatNextPatient();
                case 5 -> lookupPatient();
                case 6 -> showTreatedLog();
                case 7 -> showSessionReport();
                case 8 -> comparePolicies();
                case 9 -> generateDataset();
                case 10 -> runBenchmark();
                case 0 -> {
                    out.println("Goodbye.");
                    running = false;
                }
                default -> out.println("Unknown option.");
            }
        }
    }

    // ------------------------------------------------------------------
    // Startup / menu helpers
    // ------------------------------------------------------------------

    private void printWelcome() {
        out.println("================================================================================");
        out.println("  HOSPITAL PATIENT PRIORITY MANAGEMENT SYSTEM");
        out.println("  Data Structures - Individual Term Project (Project 5)");
        out.println("  Priority queue (urgency, then arrival time) vs. ordinary FIFO queue");
        out.println("================================================================================");
        out.println("Structures in use: algs4 MinPQ, Queue, SeparateChainingHashST (HashST role),");
        out.println("                   own BinaryHeapPriorityQueue, algs4 Merge, algs4 MaxPQ, Comparator.");
    }

    private void autoLoadDefaultDataset() {
        Path defaultPath = Paths.get(DEFAULT_DATASET);
        if (Files.exists(defaultPath)) {
            loadPatients(defaultPath, true);
        } else {
            out.println();
            out.println("No dataset is loaded yet. Use option 1 to load a CSV file or option 9 to generate one.");
        }
    }

    private void printStatusBar() {
        out.println("--------------------------------------------------------------------------------");
        out.println(f("Shift time: %s (minute %d) | Registered: %d | Waiting: %d | Scheduled: %d | Treated: %d",
                ConsoleFormatter.clock(system.getCurrentTime()), system.getCurrentTime(),
                system.getRegisteredCount(), system.getWaitingCount(), system.getScheduledCount(),
                system.getTreatedCount()));
        out.println("--------------------------------------------------------------------------------");
    }

    private void printMenu() {
        out.println(" 1. Load patients from a CSV file");
        out.println(" 2. Register a new patient");
        out.println(" 3. Show the waiting list (priority order)");
        out.println(" 4. Treat the next patient");
        out.println(" 5. Look up a patient by ID");
        out.println(" 6. Show the treated-patient log");
        out.println(" 7. Session report (treated patients and waiting times)");
        out.println(" 8. Compare priority queue vs. FIFO queue (full-shift simulation)");
        out.println(" 9. Generate a random patient dataset");
        out.println("10. Run the performance benchmark");
        out.println(" 0. Exit");
    }

    // ------------------------------------------------------------------
    // Menu actions
    // ------------------------------------------------------------------

    private void loadPatientsFromCsv() {
        String defaultPath = (loadedFile != null && Files.exists(Paths.get(loadedFile))) ? loadedFile : DEFAULT_DATASET;
        String pathText = readLine("CSV file path [" + defaultPath + "]: ");
        if (pathText == null) {
            return;
        }
        if (pathText.isEmpty()) {
            pathText = defaultPath;
        }
        loadPatients(Paths.get(pathText), false);
    }

    private void loadPatients(Path path, boolean automatic) {
        try {
            List<Patient> patients = PatientCsvReader.read(path);
            if (patients.isEmpty()) {
                out.println("The CSV file contains no patient records: " + path);
                return;
            }
            system.loadPatients(patients);
            loadedFile = path.toString();
            printDatasetSummary(patients, path.toString(), automatic ? "DEFAULT DATASET LOADED" : "DATASET LOADED");
        } catch (NoSuchFileException exception) {
            out.println("Could not read file '" + path + "': file not found.");
        } catch (IOException exception) {
            out.println("Could not read file '" + path + "': " + exception.getMessage());
        } catch (IllegalArgumentException exception) {
            out.println("Invalid dataset: " + exception.getMessage());
        }
    }

    private void printDatasetSummary(List<Patient> patients, String source, String heading) {
        int[] counts = new int[Patient.MAX_URGENCY + 1];
        int minArrival = Integer.MAX_VALUE;
        int maxArrival = Integer.MIN_VALUE;
        for (Patient patient : patients) {
            counts[patient.getUrgency()]++;
            minArrival = Math.min(minArrival, patient.getArrivalTime());
            maxArrival = Math.max(maxArrival, patient.getArrivalTime());
        }
        out.println();
        out.println("=== " + heading + " ===");
        out.println("Source: " + source);
        out.println(f("Patients loaded: %d (validated; duplicate IDs are rejected)", patients.size()));
        StringBuilder distribution = new StringBuilder("Urgency distribution: ");
        for (int level = Patient.MIN_URGENCY; level <= Patient.MAX_URGENCY; level++) {
            distribution.append(f("%d-%s=%d", level, Patient.urgencyLabel(level), counts[level]));
            if (level < Patient.MAX_URGENCY) {
                distribution.append(", ");
            }
        }
        out.println(distribution);
        out.println(f("Arrival window: %s to %s (minutes %d..%d after 08:00)",
                ConsoleFormatter.clock(minArrival), ConsoleFormatter.clock(maxArrival), minArrival, maxArrival));
        out.println(f("At shift time %s: %d patient(s) already waiting, %d scheduled to arrive later.",
                ConsoleFormatter.clock(system.getCurrentTime()), system.getWaitingCount(), system.getScheduledCount()));
        out.println("Tip: use option 3 for the waiting list, 4 to treat patients, 8 to compare policies.");
    }

    private void registerPatient() {
        out.println("--- Register a new patient ---");
        String id = readNonBlank("Patient ID (e.g. P0201): ");
        if (id == null) {
            return;
        }
        String name = readNonBlank("Patient name: ");
        if (name == null) {
            return;
        }
        Integer urgency = readInt("Urgency (1=Critical, 2=Emergency, 3=Urgent, 4=Standard, 5=Non-urgent): ", 1, 5);
        if (urgency == null) {
            return;
        }
        out.println(f("Current shift time is %s (minute %d).",
                ConsoleFormatter.clock(system.getCurrentTime()), system.getCurrentTime()));
        Integer arrival = readOptionalInt(
                f("Arrival time in minutes from 08:00 [press Enter for now = %d]: ", system.getCurrentTime()),
                system.getCurrentTime(), 0, 1_000_000);
        if (arrival == null) {
            return;
        }
        try {
            Patient stored = system.registerPatient(new Patient(id, name, urgency, arrival));
            if (stored.getStatus() == PatientStatus.WAITING) {
                out.println(f("Registered %s - %s: arrived at %s (minute %d) -> added to the priority waiting room.",
                        stored.getId(), stored.getName(), ConsoleFormatter.clock(stored.getArrivalTime()),
                        stored.getArrivalTime()));
            } else {
                out.println(f("Registered %s - %s: arrival scheduled at %s (minute %d) -> not in the waiting room yet.",
                        stored.getId(), stored.getName(), ConsoleFormatter.clock(stored.getArrivalTime()),
                        stored.getArrivalTime()));
            }
        } catch (IllegalArgumentException exception) {
            out.println("Registration failed: " + exception.getMessage());
        }
    }

    private void showWaitingList() {
        int waitingCount = system.getWaitingCount();
        int scheduledCount = system.getScheduledCount();
        List<Patient> waiting = system.getWaitingList();
        if (waitingCount == 0) {
            out.println("No patients are currently waiting in the priority queue.");
        }
        out.print(ConsoleFormatter.formatWaitingList(waiting, system.getCurrentTime(), scheduledCount,
                WAITING_LIST_DISPLAY_LIMIT));
    }

    private void treatNextPatient() {
        Patient treated = system.treatNext();
        if (treated == null) {
            out.println("No patients left to treat. Register a patient (option 2) or load a dataset (option 1).");
            return;
        }
        out.print(ConsoleFormatter.formatTreatment(treated));
        out.println(f("Queue status -> waiting: %d, scheduled: %d, treated: %d | Shift time: %s (minute %d)",
                system.getWaitingCount(), system.getScheduledCount(), system.getTreatedCount(),
                ConsoleFormatter.clock(system.getCurrentTime()), system.getCurrentTime()));
    }

    private void lookupPatient() {
        String id = readNonBlank("Patient ID to look up: ");
        if (id == null) {
            return;
        }
        Patient patient = system.findPatient(id);
        if (patient == null) {
            out.println("No patient found with ID '" + id + "'.");
            return;
        }
        int position = system.getWaitingPosition(id);
        int waitingTotal = system.getWaitingCount();
        out.print(ConsoleFormatter.formatPatientDetail(patient, system.getCurrentTime(), position, waitingTotal));
    }

    private void showTreatedLog() {
        List<Patient> treated = system.getTreatedPatients();
        if (treated.isEmpty()) {
            out.println("No patients have been treated yet in this session. Use option 4 to treat the next patient.");
            return;
        }
        out.print(ConsoleFormatter.formatTreatedLog(treated, system.getCurrentTime()));
    }

    private void showSessionReport() {
        List<Patient> treated = system.getTreatedPatients();
        if (treated.isEmpty()) {
            out.println("No patients have been treated yet in this session; the report would be empty.");
            out.println("Use option 4 to treat patients one by one, or option 8 for a full-shift simulation.");
            return;
        }
        SimulationResult result = new SimulationResult(
                "Interactive session (algs4 MinPQ waiting room + FIFO treated log)",
                "algs4 MinPQ (binary heap)", treated);
        out.print(ConsoleFormatter.formatSimulationSummary(result, "SESSION REPORT - TREATED PATIENTS SO FAR"));
        int remainingWaiting = system.getWaitingCount();
        int remainingScheduled = system.getScheduledCount();
        if (remainingWaiting + remainingScheduled > 0) {
            out.println(f("Note: partial report. %d patient(s) are still waiting and %d have not arrived yet.",
                    remainingWaiting, remainingScheduled));
        }
    }

    private void comparePolicies() {
        List<Patient> stream = system.getAllPatientsByArrival();
        if (stream.isEmpty()) {
            out.println("No patients registered. Load a dataset first (option 1).");
            return;
        }
        out.println(f("Running the full-shift simulation for both policies on %d registered patients ...", stream.size()));
        ComparisonResult comparison = PolicyComparison.compare(stream);
        out.print(ConsoleFormatter.formatComparison(comparison));
    }

    private void generateDataset() {
        out.println("--- Generate a simulated patient dataset ---");
        Integer count = readOptionalInt("Number of patients [" + PatientDatasetGenerator.DEFAULT_COUNT + "]: ",
                PatientDatasetGenerator.DEFAULT_COUNT, 1, 1_000_000);
        if (count == null) {
            return;
        }
        String pathText = readLine("Output CSV file [" + DEFAULT_GENERATED_DATASET + "]: ");
        if (pathText == null) {
            return;
        }
        if (pathText.isEmpty()) {
            pathText = DEFAULT_GENERATED_DATASET;
        }
        Integer seed = readOptionalInt("Random seed [" + PatientDatasetGenerator.DEFAULT_SEED + "]: ",
                (int) PatientDatasetGenerator.DEFAULT_SEED, 0, Integer.MAX_VALUE);
        if (seed == null) {
            return;
        }
        try {
            List<Patient> patients = PatientDatasetGenerator.generate(count, seed.longValue());
            Path path = Paths.get(pathText);
            PatientDatasetGenerator.writeCsv(path, patients);
            out.println(f("Generated %d patients and wrote them to %s", count, path.toAbsolutePath()));
            String answer = readLine("Load this dataset into the system now? [Y/n]: ");
            if (answer == null) {
                return;
            }
            if (answer.isEmpty() || answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes")) {
                system.loadPatients(patients);
                loadedFile = path.toString();
                printDatasetSummary(patients, path.toString(), "GENERATED DATASET LOADED");
            }
        } catch (IOException | IllegalArgumentException exception) {
            out.println("Could not generate dataset: " + exception.getMessage());
        }
    }

    private void runBenchmark() {
        out.println("--- Performance benchmark: priority queue vs FIFO queue ---");
        out.println(f("Dataset sizes: %s; timed trials per size: %d. This may take a few seconds ...",
                java.util.Arrays.toString(PerformanceBenchmark.DEFAULT_SIZES), PerformanceBenchmark.DEFAULT_TRIALS));
        try {
            PerformanceBenchmark.runDefault(out);
        } catch (RuntimeException exception) {
            out.println("Benchmark failed: " + exception.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Input helpers (all return null when the input stream reaches EOF)
    // ------------------------------------------------------------------

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        if (!in.hasNextLine()) {
            return null;
        }
        return in.nextLine().trim();
    }

    private Integer readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            if (text == null) {
                return null;
            }
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
                out.println(f("Please enter a number between %d and %d.", min, max));
            } catch (NumberFormatException exception) {
                out.println(f("'%s' is not a valid whole number. Please try again.", text));
            }
        }
    }

    private Integer readOptionalInt(String prompt, int defaultValue, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            if (text == null) {
                return null;
            }
            if (text.isEmpty()) {
                return defaultValue;
            }
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
                out.println(f("Please enter a number between %d and %d (or press Enter for %d).", min, max, defaultValue));
            } catch (NumberFormatException exception) {
                out.println(f("'%s' is not a valid whole number. Please try again.", text));
            }
        }
    }

    private String readNonBlank(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (text == null) {
                return null;
            }
            if (!text.isEmpty()) {
                return text;
            }
            out.println("This value must not be blank. Please try again.");
        }
    }
}
