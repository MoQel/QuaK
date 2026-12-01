package edu.kit.quak.core.qrisp.model.variable;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.kit.quak.core.qrisp.model.Value;
import edu.kit.quak.shared.tags.UnitTest;
import org.junit.jupiter.api.Test;

@UnitTest
class QuantumFloatTest {

    @Test
    void unsignedFloatHasAsManyQubitsAsItsSize() {
        QuantumFloat f = new QuantumFloat("v1", "f", "s1", Value.of(3), 0, false);

        assertEquals(3, f.qubitCount(3));
    }

    @Test
    void signedFloatHasOneExtraQubitForTheSign() {
        QuantumFloat f = new QuantumFloat("v1", "f", "s1", Value.of(3), 0, true);

        assertEquals(4, f.qubitCount(3));
    }
}
