package edu.kit.quak.core.imports.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import edu.kit.quak.shared.tags.UnitTest;
import org.junit.jupiter.api.Test;

@UnitTest
class ImportSourceTest {

    @Test
    void trimsBlankValuesToNull() {
        assertEquals(ImportSource.UNKNOWN, new ImportSource("  ", ""));
    }

    @Test
    void acceptsWebUrl() {
        ImportSource source = new ImportSource(" ProvideQ ", "https://provideq.example.org/x");

        assertEquals("ProvideQ", source.name());
        assertEquals("https://provideq.example.org/x", source.url());
    }

    @Test
    void rejectsNonWebUrl() {
        assertThrows(InvalidImportException.class, () -> new ImportSource("x", "javascript:alert(1)"));
        assertThrows(InvalidImportException.class, () -> new ImportSource("x", "/relative/path"));
        assertThrows(InvalidImportException.class, () -> new ImportSource("x", "https://a.example/" + "x".repeat(2048)));
    }

    @Test
    void rejectsTooLongName() {
        assertThrows(InvalidImportException.class, () -> new ImportSource("n".repeat(101), null));
    }
}
