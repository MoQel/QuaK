package edu.kit.quak.core.qrisp.model.variable;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.kit.quak.core.qrisp.model.Value;
import edu.kit.quak.shared.tags.UnitTest;
import org.junit.jupiter.api.Test;

@UnitTest
class QuantumBoolTest {

    @Test
    void aBoolAlwaysHasOneQubit() {
        QuantumBool flag = new QuantumBool("v1", "flag", "s1");

        assertEquals(Value.of(1), flag.getSize());
    }
}
