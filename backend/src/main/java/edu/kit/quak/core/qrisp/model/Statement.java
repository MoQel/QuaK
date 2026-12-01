package edu.kit.quak.core.qrisp.model;

import lombok.Getter;
import lombok.NonNull;

/**
 * A statement in the Qrisp program.
 *
 * <p>A program is an ordered list of statements and runs them from top to bottom. Other statements
 * refer to a statement by its id
 *
 * <p>Currently available subclasses: {@link ClassicalConstant},
 * {@link edu.kit.quak.core.qrisp.model.variable.QuantumVariable},
 * {@link edu.kit.quak.core.qrisp.model.operation.Instruction},
 * Coming: initialization and arithmetic, function definitions and calls.
 */
@Getter
public abstract class Statement {

    private final String id;

    protected Statement(@NonNull String id) {
        this.id = id;
    }
}
