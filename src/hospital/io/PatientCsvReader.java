package hospital.io;

import hospital.model.Patient;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads patients from a UTF-8 CSV file with the columns:
 * {@code id,name,urgency,arrivalTime}.
 *
 * <p>The header row is optional. Blank lines are ignored. Every format problem is
 * reported as an {@link IllegalArgumentException} that contains the offending line number.</p>
 */
public final class PatientCsvReader {

    public static final String HEADER = "id,name,urgency,arrivalTime";

    private PatientCsvReader() {
    }

    public static List<Patient> read(String path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("File path must not be null.");
        }
        return read(Paths.get(path));
    }

    public static List<Patient> read(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("File path must not be null.");
        }
        if (!Files.exists(path)) {
            throw new NoSuchFileException(path.toString());
        }
        List<Patient> patients = new ArrayList<>();
        int lineNumber = 0;
        boolean headerAllowed = true;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (lineNumber == 1 && trimmed.startsWith("\uFEFF")) {
                    trimmed = trimmed.substring(1).trim();   // strip UTF-8 BOM if present
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                }
                if (headerAllowed) {
                    headerAllowed = false;
                    if (trimmed.equalsIgnoreCase(HEADER)) {
                        continue;
                    }
                }
                patients.add(parseLine(trimmed, lineNumber));
            }
        }
        return patients;
    }

    private static Patient parseLine(String line, int lineNumber) {
        String[] fields = line.split(",", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Invalid CSV at line " + lineNumber
                    + ": expected 4 columns (id,name,urgency,arrivalTime) but found " + fields.length + ".");
        }
        String id = fields[0].trim();
        String name = fields[1].trim();
        int urgency;
        int arrivalTime;
        try {
            urgency = Integer.parseInt(fields[2].trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid CSV at line " + lineNumber
                    + ": urgency '" + fields[2].trim() + "' is not an integer.");
        }
        try {
            arrivalTime = Integer.parseInt(fields[3].trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid CSV at line " + lineNumber
                    + ": arrivalTime '" + fields[3].trim() + "' is not an integer.");
        }
        try {
            return new Patient(id, name, urgency, arrivalTime);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid CSV at line " + lineNumber + ": " + exception.getMessage());
        }
    }
}
