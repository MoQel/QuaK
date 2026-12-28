package edu.kit.quak.core.imports.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.kit.quak.core.imports.exceptions.ImportGoneException;
import edu.kit.quak.core.imports.exceptions.ImportTooLargeException;
import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import edu.kit.quak.shared.tags.UnitTest;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

@UnitTest
class PendingImportTest {

    private static final Instant NOW = Instant.parse("2026-11-18T12:00:00Z");
    private static final Duration TTL = Duration.ofMinutes(30);
    private static final String CODE = "OPENQASM 3.0;\nqubit q;\nh q;\n";

    private static PendingImport create(String code, String name, String fileName) {
        return PendingImport.create("id", code, name, fileName, null, NOW, new ImportPolicy(TTL, 1000));
    }

    private static PendingImport stored(Instant expiresAt, Instant claimedAt) {
        return new PendingImport("id", CODE, "Bell", "bell.qasm", ImportSource.UNKNOWN, NOW.minusSeconds(60), expiresAt, claimedAt);
    }

    @Test
    void create_trimsNameAndAppendsExtension() {
        PendingImport created = create(CODE, " Bell ", "bell");

        assertEquals("Bell", created.name());
        assertEquals("bell.qasm", created.fileName());
        assertEquals(CODE, created.code());
        assertEquals(NOW, created.createdAt());
        assertEquals(NOW.plus(TTL), created.expiresAt());
        assertNull(created.claimedAt());
    }

    @Test
    void create_defaultsNameFileNameAndSource() {
        PendingImport created = create(CODE, null, null);

        assertEquals(PendingImport.DEFAULT_NAME, created.name());
        assertEquals("Imported circuit.qasm", created.fileName());
        assertEquals(ImportSource.UNKNOWN, created.source());
    }

    @Test
    void create_derivesNameFromFileName() {
        PendingImport created = create(CODE, null, "maxcut.QASM");

        assertEquals("maxcut", created.name());
        assertEquals("maxcut.QASM", created.fileName());
    }

    @Test
    void create_derivesFileNameFromNameWithoutReservedCharacters() {
        assertEquals("a_b_ c_.qasm", create(CODE, "a/b: c?", null).fileName());
    }

    @Test
    void create_shortensTheDerivedFileNameWithoutSplittingAnEmoji() {
        String base = "n".repeat(94);

        assertEquals(base + ".qasm", create(CODE, base + "🚀", null).fileName());
    }

    @Test
    void create_keepsCodeThatIsNotValidOpenQasm() {
        String code = "OPENQASM 3.0;\nqubit q\nh q;\n";

        assertEquals(code, create(code, null, null).code());
    }

    @Test
    void create_rejectsBlankCode() {
        assertThrows(InvalidImportException.class, () -> create("  ", null, null));
        assertThrows(InvalidImportException.class, () -> create(null, null, null));
    }

    @Test
    void create_rejectsFileNameWithPathSeparator() {
        assertThrows(InvalidImportException.class, () -> create(CODE, null, "../evil.qasm"));
    }

    @Test
    void create_rejectsFileNameWithoutBaseName() {
        assertThrows(InvalidImportException.class, () -> create(CODE, null, ".qasm"));
    }

    @Test
    void create_rejectsTooLongName() {
        String tooLong = "n".repeat(101);

        assertThrows(InvalidImportException.class, () -> create(CODE, tooLong, null));
    }

    @Test
    void ensureAvailable_acceptsOpenImport() {
        assertDoesNotThrow(() -> stored(NOW.plusSeconds(1), null).ensureAvailable(NOW));
    }

    @Test
    void ensureAvailable_rejectsExpiredImport() {
        PendingImport expired = stored(NOW, null);

        ImportGoneException ex = assertThrows(ImportGoneException.class, () -> expired.ensureAvailable(NOW));
        assertEquals("The import has expired.", ex.getMessage());
    }

    @Test
    void ensureAvailable_rejectsClaimedImport() {
        PendingImport claimed = stored(NOW.plusSeconds(60), NOW.minusSeconds(1));

        ImportGoneException ex = assertThrows(ImportGoneException.class, () -> claimed.ensureAvailable(NOW));
        assertEquals("The import was already opened.", ex.getMessage());
    }

    @Test
    void claim_returnsCopyMarkedAsOpened() {
        PendingImport claimed = stored(NOW.plusSeconds(60), null).claim(NOW);

        assertEquals(NOW, claimed.claimedAt());
        assertThrows(ImportGoneException.class, () -> claimed.claim(NOW));
    }

    @Test
    void claim_rejectsExpiredImport() {
        PendingImport expired = stored(NOW, null);

        assertThrows(ImportGoneException.class, () -> expired.claim(NOW));
    }

    @Test
    void constructor_rejectsBlankNameAndFileNameWithoutExtension() {
        assertThrows(InvalidImportException.class, () ->
            new PendingImport("id", CODE, " ", "bell.qasm", ImportSource.UNKNOWN, NOW, NOW, null)
        );
        assertThrows(InvalidImportException.class, () ->
            new PendingImport("id", CODE, "Bell", "bell.txt", ImportSource.UNKNOWN, NOW, NOW, null)
        );
        assertThrows(InvalidImportException.class, () ->
            new PendingImport("id", CODE, "Bell", ".qasm", ImportSource.UNKNOWN, NOW, NOW, null)
        );
    }

    @Test
    void projectName_fallsBackToImportName() {
        assertEquals("Bell", stored(NOW, null).projectName("  "));
        assertEquals("Other", stored(NOW, null).projectName(" Other "));
    }

    @Test
    void projectName_rejectsTooLongName() {
        PendingImport pendingImport = stored(NOW, null);
        String tooLong = "n".repeat(101);

        assertThrows(InvalidImportException.class, () -> pendingImport.projectName(tooLong));
    }

    @Test
    void doesNotRepeatTheExtensionOfANameThatLooksLikeAFile() {
        assertEquals("bell.qasm", create(CODE, "bell.qasm", null).fileName());
    }

    @Test
    void rejectsCodeThatIsLongerThanAllowed() {
        String tooLong = "x".repeat(1001);

        ImportTooLargeException ex = assertThrows(ImportTooLargeException.class, () -> create(tooLong, null, null));

        assertEquals(1000, ex.getMaxLength());
    }
}
