package edu.kit.quak.core.qrisp.model.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.kit.quak.shared.tags.UnitTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

@UnitTest
class InstructionTest {

    @Test
    void missingQubitListsBecomeEmpty() {
        Instruction h = new Instruction("o1", QrispGate.H, null, null, null);

        assertTrue(h.getControlQubits().isEmpty());
        assertTrue(h.getTargetQubits().isEmpty());
    }

    @Test
    void changingTheInputListLaterDoesNotChangeTheInstruction() {
        List<QubitReference> targets = new ArrayList<>();
        targets.add(QubitReference.qubit("v1", 0));
        Instruction h = new Instruction("o1", QrispGate.H, List.of(), targets, null);

        targets.add(QubitReference.qubit("v1", 1));

        assertEquals(1, h.getTargetQubits().size());
    }
}
