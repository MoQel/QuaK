package edu.kit.quak.core.imports.model;

import edu.kit.quak.core.imports.exceptions.ImportGoneException;
import edu.kit.quak.core.imports.exceptions.ImportTooLargeException;
import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import java.time.Instant;
import java.util.Objects;

/**
 * OpenQASM code handed over by an external application that waits to be claimed in QuaK. The id is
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
    public PendingImport {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
        ImportNames.validate(name, fileName);
    }

    /**
     * Creates an import that can be claimed until the policy's lifetime ends. A missing name is derived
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
        ImportNames names = ImportNames.of(name, fileName);
        return new PendingImport(
            id,
            code,
            names.project(),
            names.file(),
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
            throw ImportGoneException.alreadyClaimed();
        }
        if (isExpired(now)) {
            throw ImportGoneException.expired();
        }
    }

    public PendingImport claim(Instant now) {
        ensureAvailable(now);
        return new PendingImport(id, code, name, fileName, source, createdAt, expiresAt, now);
    }

    /** The name the user asked for, or the name of the import if it is blank. */
    public String projectName(String requestedName) {
        return ImportNames.projectOr(requestedName, name);
    }
}
