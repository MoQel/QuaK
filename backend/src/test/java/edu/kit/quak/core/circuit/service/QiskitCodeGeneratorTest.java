package edu.kit.quak.core.circuit.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.kit.quak.application.circuit.antlr.QasmService;
import edu.kit.quak.core.circuit.model.QuantumCircuit;
import java.util.List;
import org.junit.jupiter.api.Test;

class QiskitCodeGeneratorTest {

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
        String generatedCode = QiskitCodeGenerator.toCode(circuit);

        List<String> expectedLines = List.of(
            "qc = QuantumCircuit(q)",
            "qc.h(q[0])",
            "qc.x(q[1])",
            "qc.y(q[2])",
            "qc.z(q[0])",
            "qc.s(q[1])",
            "qc.t(q[2])",
            "qc.rx(0, q[0])",
            "qc.ry(0, q[1])",
            "qc.rz(0, q[2])"
        );
        for (String line : expectedLines) {
            assertTrue(generatedCode.lines().anyMatch(line::equals), () -> "missing line: " + line);
        }
    }
}
