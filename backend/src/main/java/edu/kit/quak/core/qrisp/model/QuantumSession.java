package edu.kit.quak.core.qrisp.model;

import lombok.Getter;
import lombok.NonNull;

/**
 * In Qrisp, a session collects the circuit built from the program and decides which
 * backend (e.g. a simulator) runs it.
 * Quantum sessions are the artifacts encapsulating the communication and seamless integration
 * of quantum backend executions within a hybrid program.
 *
 * <p>NOTE: For now, every program has exactly one session, created with the program.
 * It is modelled anyway so that explicit sessions, with a name and a backend, can be added later.
 */
@Getter
public class QuantumSession {

    private final String id;

    public QuantumSession(@NonNull String id) {
        this.id = id;
    }
}
