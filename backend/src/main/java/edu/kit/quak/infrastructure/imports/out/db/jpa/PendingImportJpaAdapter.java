package edu.kit.quak.infrastructure.imports.out.db.jpa;

import edu.kit.quak.application.common.exceptions.ConcurrentUpdateException;
import edu.kit.quak.application.imports.ports.out.PendingImportRepositoryPort;
import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.infrastructure.imports.out.db.jpa.entity.JpaPendingImport;
import edu.kit.quak.infrastructure.imports.out.db.jpa.mapper.PendingImportJpaMapper;
import edu.kit.quak.infrastructure.imports.out.db.jpa.repository.SpringDataPendingImportRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Repository;

@Repository
public class PendingImportJpaAdapter implements PendingImportRepositoryPort {

    private final SpringDataPendingImportRepository repository;
    private final PendingImportJpaMapper mapper;

    public PendingImportJpaAdapter(SpringDataPendingImportRepository repository, PendingImportJpaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public PendingImport save(PendingImport pendingImport) {
        JpaPendingImport entity = repository
            .findById(pendingImport.id())
            .map(existing -> {
                mapper.updateJpa(pendingImport, existing);
                return existing;
            })
            .orElseGet(() -> mapper.toJpa(pendingImport));
        try {
            return mapper.toDomain(repository.saveAndFlush(entity));
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new ConcurrentUpdateException("Import", pendingImport.id(), e);
        }
    }

    @Override
    public Optional<PendingImport> findById(String id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public int deleteExpiredBefore(Instant now) {
        return Math.toIntExact(repository.deleteByExpiresAtLessThanEqual(now));
    }
}
