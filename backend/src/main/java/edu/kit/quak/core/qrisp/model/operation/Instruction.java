package edu.kit.quak.core.qrisp.model.operation;

import edu.kit.quak.core.qrisp.model.Statement;
import edu.kit.quak.core.qrisp.model.Value;
import java.util.List;
import lombok.Getter;
import lombok.NonNull;

/**
 * A gate applied to qubits, e.g. {@code h(a[0])} or {@code cx(a[0], b[0])}.
 *
 * <p>A gate changes its <b>target</b> qubits. If it has <b>control</b> qubits, it only acts when
 * they are 1.
 *
 * <p>Whether the qubits fit the gate (right number of arguments, angle only for rotations) is
 * checked by the validator.
 */
@Getter
public class Instruction extends Statement {

    private final QrispGate gate;
    private final List<QubitReference> controlQubits;
    private final List<QubitReference> targetQubits;

    /** The rotation angle for {@code rx}, {@code ry} and {@code rz}, otherwise {@code null}. */
    private final Value angle;

    public Instruction(
        @NonNull String id,
        @NonNull QrispGate gate,
        List<QubitReference> controlQubits,
        List<QubitReference> targetQubits,
        Value angle
    ) {
        super(id);
        this.gate = gate;
        this.controlQubits = controlQubits == null ? List.of() : List.copyOf(controlQubits);
        this.targetQubits = targetQubits == null ? List.of() : List.copyOf(targetQubits);
        this.angle = angle;
    }
}
