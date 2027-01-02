package edu.kit.quak.infrastructure.filesystem.out.db.jpa.repository;

import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaProject;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataProjectRepository extends JpaRepository<JpaProject, String> {
    /**
     * Find all projects owned by a specific user.
     *
     * @param ownerId The UUID of the owner
     * @return List of projects owned by the user
     */
    List<JpaProject> findAllByOwnerId(UUID ownerId);

    /**
     * Finds a project and holds a write lock on its row until the transaction ends.
     *
     * @param id The ID of the project
     * @return The project, if found
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM JpaProject p WHERE p.id = :id")
    Optional<JpaProject> findByIdForUpdate(@Param("id") String id);
}
