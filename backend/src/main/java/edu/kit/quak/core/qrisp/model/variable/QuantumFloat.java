package edu.kit.quak.core.qrisp.model.variable;

import edu.kit.quak.core.qrisp.model.Value;
import lombok.Getter;
import lombok.NonNull;

/**
 * A number stored in qubits, e.g. {@code f = QuantumFloat(3, exponent=-1, signed=True)}.
 *
 * <p>{@link #getSize() size} is the mantissa size as written in the code. A signed float has one
 * more qubit, which holds the sign (see {@link #qubitCount(int)}).
 */
@Getter
public class QuantumFloat extends QuantumVariable {

    /** The power of two the mantissa is multiplied by. Negative exponents allow fractions. */
    private final int exponent;

    /** Whether the float can be negative. */
    private final boolean signed;

    public QuantumFloat(
        @NonNull String id,
        @NonNull String name,
        @NonNull String sessionId,
        @NonNull Value size,
        int exponent,
        boolean signed
    ) {
        super(id, name, sessionId, size);
        this.exponent = exponent;
        this.signed = signed;
    }

    /** A signed float has one extra qubit for the sign. */
    @Override
    public int qubitCount(int resolvedSize) {
        return signed ? resolvedSize + 1 : resolvedSize;
    }
}
