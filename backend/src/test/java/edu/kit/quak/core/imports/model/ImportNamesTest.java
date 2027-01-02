package edu.kit.quak.core.imports.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import edu.kit.quak.shared.tags.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@UnitTest
class ImportNamesTest {

    @ParameterizedTest
    @CsvSource(
        {
            "Bell, circuit, Bell, circuit.qasm",
            ", maxcut.QASM, maxcut, maxcut.QASM",
            "Bell, , Bell, Bell.qasm",
            "bell.qasm, , bell.qasm, bell.qasm",
            "a/b: c?, , a/b: c?, a_b_ c_.qasm",
            ", , Imported circuit, Imported circuit.qasm",
        }
    )
    void of_derivesMissingNames(String requestedProject, String requestedFile, String project, String file) {
        assertEquals(new ImportNames(project, file), ImportNames.of(requestedProject, requestedFile));
    }

    @Test
    void of_shortensTheDerivedFileNameWithoutSplittingAnEmoji() {
        String base = "n".repeat(94);

        assertEquals(base + ".qasm", ImportNames.of(base + "🚀", null).file());
    }

    @Test
    void of_acceptsTheLongestNames() {
        String project = "n".repeat(100);
        String file = "n".repeat(95) + ".qasm";

        assertEquals(new ImportNames(project, file), ImportNames.of(project, file));
    }

    @Test
    void of_rejectsTooLongNames() {
        String tooLongProject = "n".repeat(101);
        String tooLongFile = "n".repeat(96);

        assertThrows(InvalidImportException.class, () -> ImportNames.of(tooLongProject, null));
        assertThrows(InvalidImportException.class, () -> ImportNames.of(null, tooLongFile));
    }

    @ParameterizedTest
    @ValueSource(strings = { "../evil.qasm", "a\\b", "a\nb", ".qasm" })
    void of_rejectsInvalidFileNames(String file) {
        assertThrows(InvalidImportException.class, () -> ImportNames.of(null, file));
    }
}
