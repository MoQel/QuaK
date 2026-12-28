package edu.kit.quak.infrastructure.imports.out.db.jpa.repository;

import edu.kit.quak.infrastructure.imports.out.db.jpa.entity.JpaPendingImport;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataPendingImportRepository extends JpaRepository<JpaPendingImport, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<JpaPendingImport> findWithLockById(String id);

    @Modifying
    @Query("delete from JpaPendingImport i where i.expiresAt <= :now")
    int deleteExpiredBefore(@Param("now") Instant now);
}
