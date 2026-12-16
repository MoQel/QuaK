package edu.kit.quak.application.imports.ports.out;

import edu.kit.quak.core.imports.model.PendingImport;
import java.time.Instant;
import java.util.Optional;

public interface PendingImportRepositoryPort {
    /**
     * Saves a new or changed import.
     *
     * @throws edu.kit.quak.application.common.exceptions.ConcurrentUpdateException if another
     *     transaction changed the same import in the meantime
     */
    PendingImport save(PendingImport pendingImport);

    Optional<PendingImport> findById(String id);

    /** Deletes every import that expires at or before the given instant and returns how many were deleted. */
    int deleteExpiredBefore(Instant now);
}
