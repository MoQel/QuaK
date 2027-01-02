package edu.kit.quak.application.imports.ports.out;

import edu.kit.quak.core.imports.model.PendingImport;
import java.time.Instant;
import java.util.Optional;

public interface PendingImportRepositoryPort {
    PendingImport save(PendingImport pendingImport);

    Optional<PendingImport> findById(String id);

    /** Loads the import and locks it until the transaction ends, so concurrent claims run one after the other. */
    Optional<PendingImport> findByIdForUpdate(String id);

    int deleteExpiredBefore(Instant now);
}
