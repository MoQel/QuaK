package edu.kit.quak.infrastructure.imports.out.db.jpa.repository;

import edu.kit.quak.infrastructure.imports.out.db.jpa.entity.JpaPendingImport;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataPendingImportRepository extends JpaRepository<JpaPendingImport, String> {
    long deleteByExpiresAtLessThanEqual(Instant now);
}
