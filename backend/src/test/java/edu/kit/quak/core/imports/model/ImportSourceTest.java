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
    void keepsTheNameOnOneLine() {
        assertEquals("ProvideQ forged log line", new ImportSource("ProvideQ\r\nforged log line", null).name());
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
        String tooLongUrl = "https://a.example/" + "x".repeat(2048);

        assertThrows(InvalidImportException.class, () -> new ImportSource("x", tooLongUrl));
    }

    @Test
    void rejectsTooLongName() {
        String tooLongName = "n".repeat(101);

        assertThrows(InvalidImportException.class, () -> new ImportSource(tooLongName, null));
    }
}
