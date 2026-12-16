package edu.kit.quak.core.circuit.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.kit.quak.application.circuit.antlr.QasmService;
import edu.kit.quak.core.circuit.model.QuantumCircuit;
import java.util.List;
import org.junit.jupiter.api.Test;

class QrispCodeGeneratorTest {

    @Test
    void basic() {
        String qasmCode = """
            qubit[3] q;

            h q[0];
            x q[1];
            y q[2];

            z q[0];
            s q[1];
            t q[2];

            rx q[0];
            ry q[1];
            rz q[2];
            """;
        QasmService qasmService = new QasmService();
        QuantumCircuit circuit = qasmService.parse(qasmCode);
        String generatedCode = QrispCodeGenerator.toCode(circuit);

        List<String> expectedLines = List.of(
            "q = QuantumVariable(3, name='q')",
            "h(q[0])",
            "x(q[1])",
            "y(q[2])",
            "z(q[0])",
            "s(q[1])",
            "t(q[2])",
            "rx(0, q[0])",
            "ry(0, q[1])",
            "rz(0, q[2])"
        );
        for (String line : expectedLines) {
            assertTrue(generatedCode.lines().anyMatch(line::equals), () -> "missing line: " + line);
        }
    }
}
