package edu.kit.quak.core.qrisp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.kit.quak.core.qrisp.model.QrispProgram.QrispProgramBuilder;
import edu.kit.quak.core.qrisp.model.operation.Instruction;
import edu.kit.quak.core.qrisp.model.operation.QrispGate;
import edu.kit.quak.core.qrisp.model.operation.QubitReference;
import edu.kit.quak.core.qrisp.model.variable.QuantumVariable;
import edu.kit.quak.shared.tags.UnitTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

@UnitTest
class QrispProgramTest {

    private static final QuantumSession SESSION = new QuantumSession("s1");

    @Test
    void newProgramHasASessionAndNoStatements() {
        QrispProgram program = new QrispProgram("proj1", "file1");

        assertNotNull(program.getSession());
        assertTrue(program.getStatements().isEmpty());
    }

    @Test
    void newProgramsGetDifferentIds() {
        QrispProgram first = new QrispProgram("proj1", "file1");
        QrispProgram second = new QrispProgram("proj1", "file2");

        assertNotEquals(first.getId(), second.getId());
        assertNotEquals(first.getSession().getId(), second.getSession().getId());
    }

    @Test
    void missingStatementListBecomesEmpty() {
        QrispProgram program = QrispProgram.builder().id("p1").session(SESSION).build();

        assertTrue(program.getStatements().isEmpty());
    }

    @Test
    void statementsCannotBeChangedThroughTheGetter() {
        QrispProgram program = new QrispProgram("proj1", "file1");

        assertThrows(UnsupportedOperationException.class, () -> program.getStatements().add(new ClassicalConstant("c1", "angle", 0.5)));
    }

    /**
     * Example of how code builds a model (from saved data) including a redefined variable:
     * <pre>
     * a = QuantumVariable(2)   # v1
     * h(a[0])                  # o1: acts on the first a
     * a = QuantumVariable(3)   # v2
     * x(a[2])                  # o2: acts on the second a
     * </pre>
     */
    @Test
    void buildsExampleProgram() {
        QuantumVariable firstA = new QuantumVariable("v1", "a", "s1", Value.of(2));
        Instruction h = new Instruction("o1", QrispGate.H, List.of(), List.of(QubitReference.qubit("v1", 0)), null);
        QuantumVariable secondA = new QuantumVariable("v2", "a", "s1", Value.of(3));
        Instruction x = new Instruction("o2", QrispGate.X, List.of(), List.of(QubitReference.qubit("v2", 2)), null);

        // Load model from "save"
        List<Statement> savedStatements = List.of(firstA, h, secondA, x);
        QrispProgram program = QrispProgram.builder().id("p1").session(SESSION).statements(savedStatements).build();

        assertEquals(List.of("v1", "o1", "v2", "o2"), program.getStatements().stream().map(Statement::getId).toList());
    }

    @Test
    void changingTheInputListDoesNotChangeTheProgramUntilItIsBuiltAgain() {
        List<Statement> statements = new ArrayList<>();
        statements.add(new QuantumVariable("v1", "a", "s1", Value.of(2)));
        QrispProgramBuilder builder = QrispProgram.builder().id("p1").session(SESSION).statements(statements);
        QrispProgram program = builder.build();

        statements.add(new QuantumVariable("v2", "b", "s1", Value.of(2)));

        assertEquals(1, program.getStatements().size());

        QrispProgram program2 = builder.build();
        assertEquals(2, program2.getStatements().size());
    }
}
