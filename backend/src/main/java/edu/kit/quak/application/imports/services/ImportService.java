package edu.kit.quak.application.imports.services;

import edu.kit.quak.application.common.exceptions.ConcurrentUpdateException;
import edu.kit.quak.application.filesystem.ports.in.FileServicePort;
import edu.kit.quak.application.filesystem.ports.in.ProjectServicePort;
import edu.kit.quak.application.imports.exceptions.ImportNotFoundException;
import edu.kit.quak.application.imports.exceptions.ImportTooLargeException;
import edu.kit.quak.application.imports.ports.in.ClaimImportResult;
import edu.kit.quak.application.imports.ports.in.CreateImportCommand;
import edu.kit.quak.application.imports.ports.in.ImportServicePort;
import edu.kit.quak.application.imports.ports.in.ImportTarget;
import edu.kit.quak.application.imports.ports.out.PendingImportRepositoryPort;
import edu.kit.quak.core.filesystem.model.File;
import edu.kit.quak.core.filesystem.model.Project;
import edu.kit.quak.core.imports.exceptions.ImportGoneException;
import edu.kit.quak.core.imports.model.ImportSource;
import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.core.user.model.User;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Transactional
public class ImportService implements ImportServicePort {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final PendingImportRepositoryPort repository;
    private final ProjectServicePort projectService;
    private final FileServicePort fileService;
    private final Clock clock;
    private final Duration ttl;
    private final int maxCodeLength;

    public ImportService(
        PendingImportRepositoryPort repository,
        ProjectServicePort projectService,
        FileServicePort fileService,
        Clock clock,
        Duration ttl,
        int maxCodeLength
    ) {
        this.repository = repository;
        this.projectService = projectService;
        this.fileService = fileService;
        this.clock = clock;
        this.ttl = ttl;
        this.maxCodeLength = maxCodeLength;
    }

    @Override
    public PendingImport create(CreateImportCommand command) {
        if (command.code() != null && command.code().length() > maxCodeLength) {
            throw new ImportTooLargeException(maxCodeLength);
        }
        ImportSource source = new ImportSource(command.sourceName(), command.sourceUrl());
        PendingImport pendingImport = PendingImport.create(
            newId(),
            command.code(),
            command.name(),
            command.fileName(),
            source,
            clock.instant(),
            ttl
        );
        PendingImport saved = repository.save(pendingImport);
        log.info("Created import '{}' from source '{}'", saved.id(), source.name());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public PendingImport get(String id) {
        PendingImport pendingImport = find(id);
        pendingImport.ensureAvailable(clock.instant());
        return pendingImport;
    }

    @Override
    public ClaimImportResult claim(String id, ImportTarget target, User user) {
        PendingImport pendingImport = markClaimed(find(id));
        ClaimImportResult result = switch (target) {
            case ImportTarget.NewProject(String projectName) -> claimIntoNewProject(pendingImport, projectName, user);
            case ImportTarget.ExistingProject(String projectId) -> claimIntoProject(pendingImport, projectId, user);
        };
        log.info("Claimed import '{}' into project '{}' for user '{}'", id, result.projectId(), user.getId());
        return result;
    }

    @Override
    public int deleteExpired() {
        int deleted = repository.deleteExpiredBefore(clock.instant());
        if (deleted > 0) {
            log.info("Deleted {} expired imports", deleted);
        }
        return deleted;
    }

    private PendingImport markClaimed(PendingImport pendingImport) {
        try {
            return repository.save(pendingImport.claim(clock.instant()));
        } catch (ConcurrentUpdateException e) {
            throw ImportGoneException.alreadyOpened();
        }
    }

    private PendingImport find(String id) {
        return repository.findById(id).orElseThrow(() -> new ImportNotFoundException(id));
    }

    private ClaimImportResult claimIntoNewProject(PendingImport pendingImport, String requestedName, User user) {
        String projectName = projectService.nextFreeProjectName(pendingImport.projectName(requestedName), user);
        File file = new File(pendingImport.fileName(), null);
        Project project = projectService.createProjectWithFile(new Project(projectName), file, content(pendingImport), user);
        return new ClaimImportResult(project.getId(), file.getId(), file.getName());
    }

    private ClaimImportResult claimIntoProject(PendingImport pendingImport, String projectId, User user) {
        File file = fileService.createFileWithContent(pendingImport.fileName(), projectId, content(pendingImport), user);
        return new ClaimImportResult(projectId, file.getId(), file.getName());
    }

    private static byte[] content(PendingImport pendingImport) {
        return pendingImport.code().getBytes(StandardCharsets.UTF_8);
    }

    private static String newId() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
