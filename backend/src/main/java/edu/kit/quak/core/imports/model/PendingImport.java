package edu.kit.quak.core.imports.model;

import edu.kit.quak.core.imports.exceptions.ImportGoneException;
import edu.kit.quak.core.imports.exceptions.ImportTooLargeException;
import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * OpenQASM code handed over by an external application that waits to be opened in QuaK. The id is
 * an unguessable capability: whoever knows it may view and claim the import until it expires.
 */
public record PendingImport(
    String id,
    String code,
    String name,
    String fileName,
    ImportSource source,
    Instant createdAt,
    Instant expiresAt,
    Instant claimedAt
) {
    public static final String DEFAULT_NAME = "Imported circuit";
    public static final String FILE_EXTENSION = ".qasm";
    public static final int MAX_NAME_LENGTH = 100;

    private static final Pattern FORBIDDEN_FILE_NAME_CHARS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");

    public PendingImport {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
        if (name.isBlank()) {
            throw new InvalidImportException("The name must not be empty.");
        }
        if (fileName.length() <= FILE_EXTENSION.length() || !fileName.toLowerCase().endsWith(FILE_EXTENSION)) {
            throw new InvalidImportException("The file name must end with %s.".formatted(FILE_EXTENSION));
        }
    }

    /**
     * Creates an import that can be opened until the policy's lifetime ends. A missing name is derived
     * from the file name and vice versa; {@code .qasm} is appended to the file name when missing.
     */
    public static PendingImport create(
        String id,
        String code,
        String name,
        String fileName,
        ImportSource source,
        Instant now,
        ImportPolicy policy
    ) {
        if (code == null || code.isBlank()) {
            throw new InvalidImportException("The code must not be empty.");
        }
        if (code.length() > policy.maxCodeLength()) {
            throw new ImportTooLargeException(policy.maxCodeLength());
        }
        String normalizedFileName = normalizeFileName(fileName);
        String normalizedName = normalizeName(name, normalizedFileName);
        if (normalizedFileName == null) {
            normalizedFileName = toFileName(normalizedName);
        }
        return new PendingImport(
            id,
            code,
            normalizedName,
            normalizedFileName,
            source == null ? ImportSource.UNKNOWN : source,
            now,
            now.plus(policy.ttl()),
            null
        );
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isClaimed() {
        return claimedAt != null;
    }

    public void ensureAvailable(Instant now) {
        if (isClaimed()) {
            throw ImportGoneException.alreadyOpened();
        }
        if (isExpired(now)) {
            throw ImportGoneException.expired();
        }
    }

    public PendingImport claim(Instant now) {
        ensureAvailable(now);
        return new PendingImport(id, code, name, fileName, source, createdAt, expiresAt, now);
    }

    public String projectName(String requestedName) {
        String requested = ImportText.singleLineOrNull(requestedName);
        if (requested == null) {
            return name;
        }
        requireNameLength(requested);
        return requested;
    }

    private static String normalizeName(String name, String fileName) {
        String trimmed = ImportText.singleLineOrNull(name);
        if (trimmed == null) {
            trimmed = fileName == null ? DEFAULT_NAME : fileName.substring(0, fileName.length() - FILE_EXTENSION.length());
        }
        requireNameLength(trimmed);
        return trimmed;
    }

    private static void requireNameLength(String name) {
        if (name.length() > MAX_NAME_LENGTH) {
            throw new InvalidImportException("The name must not be longer than %d characters.".formatted(MAX_NAME_LENGTH));
        }
    }

    private static String normalizeFileName(String fileName) {
        String trimmed = ImportText.trimToNull(fileName);
        if (trimmed == null) {
            return null;
        }
        if (FORBIDDEN_FILE_NAME_CHARS.matcher(trimmed).find()) {
            throw new InvalidImportException("The file name must not contain path separators or reserved characters.");
        }
        if (!trimmed.toLowerCase().endsWith(FILE_EXTENSION)) {
            trimmed += FILE_EXTENSION;
        }
        if (trimmed.length() > MAX_NAME_LENGTH || trimmed.length() == FILE_EXTENSION.length()) {
            throw new InvalidImportException(
                "The file name must have between 1 and %d characters before the extension.".formatted(
                    MAX_NAME_LENGTH - FILE_EXTENSION.length()
                )
            );
        }
        return trimmed;
    }

    private static String toFileName(String name) {
        String base = FORBIDDEN_FILE_NAME_CHARS.matcher(name).replaceAll("_");
        if (base.toLowerCase().endsWith(FILE_EXTENSION)) {
            base = base.substring(0, base.length() - FILE_EXTENSION.length());
        }
        int maxBase = MAX_NAME_LENGTH - FILE_EXTENSION.length();
        if (base.length() > maxBase) {
            boolean splitsSurrogatePair = Character.isHighSurrogate(base.charAt(maxBase - 1));
            base = base.substring(0, splitsSurrogatePair ? maxBase - 1 : maxBase);
        }
        return base + FILE_EXTENSION;
    }
}
