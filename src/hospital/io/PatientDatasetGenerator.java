package hospital.io;

import hospital.model.Patient;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Deterministic simulated patient generator (included as required by the project brief).
 *
 * <p>Usage: {@code PatientDatasetGenerator [count] [outputCsv] [seed]}
 * <br>Defaults: 200 patients, {@code data/patients.csv}, seed 2026.</p>
 *
 * <p>Generation rules:
 * <ul>
 *   <li>IDs are P0001, P0002, ... in arrival order;</li>
 *   <li>arrival times are uniformly random minutes in [0, 479] and sorted
 *       (the simulated emergency department shift runs from 08:00 to 16:00);</li>
 *   <li>urgency distribution: 8% critical (1), 17% emergency (2), 25% urgent (3),
 *       30% standard (4), 20% non-urgent (5);</li>
 *   <li>names are drawn from fixed first/last name lists (ASCII, no diacritics);</li>
 *   <li>the same seed always produces exactly the same dataset.</li>
 * </ul>
 */
public final class PatientDatasetGenerator {

    public static final int DEFAULT_COUNT = 200;
    public static final long DEFAULT_SEED = 2026L;
    public static final int SHIFT_LENGTH_MINUTES = 480;
    public static final String DEFAULT_OUTPUT = "data/patients.csv";

    private static final String[] FIRST_NAMES = {
        "Ahmet", "Mehmet", "Mustafa", "Emre", "Burak", "Can", "Deniz", "Efe", "Kerem", "Mert",
        "Onur", "Serkan", "Tolga", "Yusuf", "Hasan", "Huseyin", "Ibrahim", "Ismail", "Murat", "Omer",
        "Ali", "Ayse", "Elif", "Fatma", "Zeynep", "Merve", "Esra", "Busra", "Selin", "Derya",
        "Ebru", "Gizem", "Hatice", "Irem", "Kubra", "Melis"
    };

    private static final String[] LAST_NAMES = {
        "Yilmaz", "Kaya", "Demir", "Celik", "Sahin", "Yildiz", "Yildirim", "Ozturk", "Aydin", "Ozdemir",
        "Arslan", "Dogan", "Kilic", "Aslan", "Cetin", "Kara", "Koc", "Kurt", "Ozkan", "Simsek",
        "Polat", "Korkmaz", "Ozer", "Erdogan", "Gunes", "Aksoy", "Bulut", "Turan", "Yalcin", "Tekin"
    };

    private PatientDatasetGenerator() {
    }

    /** Generates {@code count} reproducible simulated patients sorted by arrival time. */
    public static List<Patient> generate(int count, long seed) {
        if (count < 1) {
            throw new IllegalArgumentException("Number of patients must be at least 1: " + count);
        }
        Random random = new Random(seed);

        int[] arrivalTimes = new int[count];
        for (int i = 0; i < count; i++) {
            arrivalTimes[i] = random.nextInt(SHIFT_LENGTH_MINUTES);
        }
        Arrays.sort(arrivalTimes);

        List<Patient> patients = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String id = String.format(Locale.ROOT, "P%04d", i + 1);
            String name = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)]
                    + " " + LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            int urgency = randomUrgency(random);
            patients.add(new Patient(id, name, urgency, arrivalTimes[i]));
        }
        return patients;
    }

    private static int randomUrgency(Random random) {
        int value = random.nextInt(100);
        if (value < 8) {
            return 1;    // 8%  Critical
        }
        if (value < 25) {
            return 2;    // 17% Emergency
        }
        if (value < 50) {
            return 3;    // 25% Urgent
        }
        if (value < 80) {
            return 4;    // 30% Standard
        }
        return 5;        // 20% Non-urgent
    }

    /** Writes patients to a UTF-8 CSV file (creating parent directories when needed). */
    public static void writeCsv(Path path, List<Patient> patients) throws IOException {
        if (path == null || patients == null) {
            throw new IllegalArgumentException("Output path and patient list are required.");
        }
        Path absolute = path.toAbsolutePath();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write(PatientCsvReader.HEADER);
            writer.newLine();
            for (Patient patient : patients) {
                writer.write(patient.getId() + "," + patient.getName() + ","
                        + patient.getUrgency() + "," + patient.getArrivalTime());
                writer.newLine();
            }
        }
    }

    public static void main(String[] args) {
        try {
            int count = DEFAULT_COUNT;
            String outputPath = DEFAULT_OUTPUT;
            long seed = DEFAULT_SEED;
            if (args.length > 3) {
                throw new IllegalArgumentException("Too many arguments. Usage: PatientDatasetGenerator [count] [outputCsv] [seed]");
            }
            if (args.length >= 1) {
                count = Integer.parseInt(args[0]);
            }
            if (args.length >= 2) {
                outputPath = args[1];
            }
            if (args.length >= 3) {
                seed = Long.parseLong(args[2]);
            }
            List<Patient> patients = generate(count, seed);
            Path path = Paths.get(outputPath);
            writeCsv(path, patients);

            int[] byUrgency = new int[Patient.MAX_URGENCY + 1];
            for (Patient patient : patients) {
                byUrgency[patient.getUrgency()]++;
            }
            System.out.println("Generated " + count + " patients -> " + path.toAbsolutePath());
            System.out.println("Seed: " + seed + "; arrival window: 0.." + (SHIFT_LENGTH_MINUTES - 1)
                    + " minutes after 08:00");
            for (int level = Patient.MIN_URGENCY; level <= Patient.MAX_URGENCY; level++) {
                System.out.printf(Locale.ROOT, "  Urgency %d (%-10s): %d%n",
                        level, Patient.urgencyLabel(level), byUrgency[level]);
            }
        } catch (NumberFormatException exception) {
            System.err.println("Error: count and seed must be numbers. Usage: PatientDatasetGenerator [count] [outputCsv] [seed]");
            System.exit(1);
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }
}
