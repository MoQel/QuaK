package edu.kit.quak.application.imports.ports.in;

import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.core.user.model.User;

public interface ImportServicePort {
    PendingImport create(CreateImportCommand command);

    PendingImport get(String id);

    /**
     * Saves the import as a file in the given target and marks it as opened, so it cannot be
     * claimed again. Names that already exist get a numbered suffix.
     */
    ClaimImportResult claim(String id, ImportTarget target, User user);

    int deleteExpired();
}
