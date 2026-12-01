package edu.kit.quak.core.qrisp.model.variable;

import edu.kit.quak.core.qrisp.model.Value;
import lombok.NonNull;

/**
 * A quantum boolean. It can be true and false at the same time (a superposition)*/
public class QuantumBool extends QuantumVariable {

    public QuantumBool(@NonNull String id, @NonNull String name, @NonNull String sessionId) {
        super(id, name, sessionId, Value.of(1));
    }
}
