package edu.kit.quak.core.qrisp.model.variable;

import edu.kit.quak.core.qrisp.model.Statement;
import edu.kit.quak.core.qrisp.model.Value;
import lombok.Getter;
import lombok.NonNull;

/**
 * A named group of qubits, e.g. {@code a = QuantumVariable(3)} has the three qubits {@code a[0]} to
 * {@code a[2]}.
 */
@Getter
public class QuantumVariable extends Statement {

    /** The variable name as written in the code, e.g. {@code a}. */
    private final String name;

    /** The id of the {@link edu.kit.quak.core.qrisp.model.QuantumSession} this variable lives in. */
    private final String sessionId;

    /** The number of qubits */
    private final Value size;

    public QuantumVariable(@NonNull String id, @NonNull String name, @NonNull String sessionId, @NonNull Value size) {
        super(id);
        this.name = name;
        this.sessionId = sessionId;
        this.size = size;
    }
}
