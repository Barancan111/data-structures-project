package hospital.structures;

import hospital.model.Patient;

import java.util.List;

public interface PatientQueue {
    void add(Patient patient);

    Patient removeNext();

    Patient peekNext();

    boolean isEmpty();

    int size();

    void clear();

    List<Patient> snapshotInOrder();

    String implementationName();
}
