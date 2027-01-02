package edu.kit.quak.application.imports.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import edu.kit.quak.application.common.exceptions.AccessDeniedException;
import edu.kit.quak.application.filesystem.ports.in.FileServicePort;
import edu.kit.quak.application.filesystem.ports.in.ProjectServicePort;
import edu.kit.quak.application.imports.exceptions.ImportNotFoundException;
import edu.kit.quak.application.imports.ports.in.ClaimImportResult;
import edu.kit.quak.application.imports.ports.in.CreateImportCommand;
import edu.kit.quak.application.imports.ports.in.ImportTarget;
import edu.kit.quak.application.imports.ports.out.PendingImportRepositoryPort;
import edu.kit.quak.core.filesystem.model.File;
import edu.kit.quak.core.filesystem.model.Project;
import edu.kit.quak.core.imports.exceptions.ImportGoneException;
import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import edu.kit.quak.core.imports.model.ImportPolicy;
import edu.kit.quak.core.imports.model.ImportSource;
import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.core.user.model.User;
import edu.kit.quak.shared.tags.UnitTest;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@UnitTest
@ExtendWith(MockitoExtension.class)
class ImportServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-18T12:00:00Z");
    private static final Duration TTL = Duration.ofMinutes(30);
    private static final String BELL = """
        OPENQASM 3.0;
        include "stdgates.inc";
        qubit[2] q;
        bit[2] c;
        h q[0];
        cx q[0], q[1];
        c = measure q;
        """;

    @Mock
    private PendingImportRepositoryPort repository;

    @Mock
    private ProjectServicePort projectService;

    @Mock
    private FileServicePort fileService;

    private User user;

    private ImportService service;

    @BeforeEach
    void setUp() {
        service = new ImportService(repository, projectService, fileService, Clock.fixed(NOW, ZoneOffset.UTC), new ImportPolicy(TTL, 1000));
        user = new User(UUID.randomUUID(), "test", "sub");
    }

    private void saveReturnsArgument() {
        when(repository.save(any(PendingImport.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_storesImportWithSourceAndExpiry() {
        saveReturnsArgument();

        PendingImport created = service.create(
            new CreateImportCommand(BELL, " Bell ", "bell", "ProvideQ", "https://provideq.example.org/x")
        );

        assertEquals(22, created.id().length());
        assertEquals("Bell", created.name());
        assertEquals("bell.qasm", created.fileName());
        assertEquals(NOW.plus(TTL), created.expiresAt());
        assertEquals(new ImportSource("ProvideQ", "https://provideq.example.org/x"), created.source());
        verify(repository).save(created);
    }

    @Test
    void create_generatesDistinctIds() {
        saveReturnsArgument();

        String first = service.create(command(BELL)).id();
        String second = service.create(command(BELL)).id();

        assertNotEquals(first, second);
    }

    @Test
    void create_rejectsInvalidImportWithoutSaving() {
        CreateImportCommand blankCode = command("  ");
        CreateImportCommand scriptUrl = new CreateImportCommand(BELL, null, null, "x", "javascript:alert(1)");

        assertThrows(InvalidImportException.class, () -> service.create(blankCode));
        assertThrows(InvalidImportException.class, () -> service.create(scriptUrl));
        verify(repository, never()).save(any());
    }

    @Test
    void get_returnsOpenImport() {
        PendingImport stored = pendingImport(NOW.plusSeconds(60), null);
        when(repository.findById("id")).thenReturn(Optional.of(stored));

        assertEquals(stored, service.get("id"));
    }

    @Test
    void get_unknownId_throwsNotFound() {
        when(repository.findById("id")).thenReturn(Optional.empty());

        assertThrows(ImportNotFoundException.class, () -> service.get("id"));
    }

    @Test
    void get_expiredImport_throwsGone() {
        when(repository.findById("id")).thenReturn(Optional.of(pendingImport(NOW, null)));

        assertThrows(ImportGoneException.class, () -> service.get("id"));
    }

    @Test
    void get_claimedImport_throwsGone() {
        when(repository.findById("id")).thenReturn(Optional.of(pendingImport(NOW.plusSeconds(60), NOW.minusSeconds(1))));

        assertThrows(ImportGoneException.class, () -> service.get("id"));
    }

    @Test
    void deleteExpired_delegatesToRepository() {
        when(repository.deleteExpiredBefore(NOW)).thenReturn(3);

        assertEquals(3, service.deleteExpired());
    }

    private void openImport() {
        when(repository.findByIdForUpdate("id")).thenReturn(Optional.of(pendingImport(NOW.plusSeconds(60), null)));
        saveReturnsArgument();
    }

    @Test
    void claim_intoNewProject_createsProjectWithOnlyTheImportedFile() {
        openImport();
        when(projectService.nextFreeProjectName("Bell", user)).thenReturn("Bell (3)");
        when(projectService.createProjectWithFile(any(), any(), any(), eq(user))).thenAnswer(invocation -> invocation.getArgument(0));

        ClaimImportResult claimed = service.claim("id", new ImportTarget.NewProject("  "), user);

        ArgumentCaptor<Project> project = ArgumentCaptor.forClass(Project.class);
        ArgumentCaptor<File> file = ArgumentCaptor.forClass(File.class);
        ArgumentCaptor<byte[]> content = ArgumentCaptor.forClass(byte[].class);
        verify(projectService).createProjectWithFile(project.capture(), file.capture(), content.capture(), eq(user));
        assertEquals("Bell (3)", project.getValue().getName());
        assertEquals("bell.qasm", file.getValue().getName());
        assertEquals(BELL, new String(content.getValue(), StandardCharsets.UTF_8));
        assertEquals(new ClaimImportResult(project.getValue().getId(), file.getValue().getId(), "bell.qasm"), claimed);
    }

    @Test
    void claim_intoExistingProject_addsFileWithFreeName() {
        openImport();
        Project project = new Project("Existing", user.getId());
        project.addChild(new File("bell.qasm", project.getId()));
        File created = new File("bell (2).qasm", "p-existing");
        when(projectService.retrieveProjectForUpdate("p-existing", user)).thenReturn(project);
        when(fileService.createFileWithContent("bell (2).qasm", "p-existing", BELL.getBytes(StandardCharsets.UTF_8), user)).thenReturn(
            created
        );

        ClaimImportResult claimed = service.claim("id", new ImportTarget.ExistingProject("p-existing"), user);

        assertEquals(new ClaimImportResult("p-existing", created.getId(), "bell (2).qasm"), claimed);
    }

    @Test
    void claim_intoSomethingThatIsNoProject_createsNoFile() {
        openImport();
        when(projectService.retrieveProjectForUpdate("d-folder", user)).thenThrow(new AccessDeniedException("no project"));

        ImportTarget target = new ImportTarget.ExistingProject("d-folder");

        assertThrows(AccessDeniedException.class, () -> service.claim("id", target, user));

        verifyNoInteractions(fileService);
    }

    @Test
    void claim_marksImportAsClaimedBeforeCreatingFiles() {
        openImport();
        when(projectService.nextFreeProjectName(any(), eq(user))).thenAnswer(invocation -> invocation.getArgument(0));
        when(projectService.createProjectWithFile(any(), any(), any(), eq(user))).thenAnswer(invocation -> invocation.getArgument(0));

        service.claim("id", new ImportTarget.NewProject(null), user);

        verify(repository).save(pendingImport(NOW.plusSeconds(60), NOW));
    }

    @Test
    void claim_alreadyClaimed_throwsGone() {
        when(repository.findByIdForUpdate("id")).thenReturn(Optional.of(pendingImport(NOW.plusSeconds(60), NOW)));

        ImportTarget target = new ImportTarget.NewProject(null);

        assertThrows(ImportGoneException.class, () -> service.claim("id", target, user));
        verify(projectService, never()).createProjectWithFile(any(), any(), any(), any());
    }

    @Test
    void claim_intoProjectTheUserDoesNotOwn_propagatesAccessDenied() {
        openImport();
        when(projectService.retrieveProjectForUpdate("p-foreign", user)).thenReturn(new Project("Foreign", UUID.randomUUID()));
        when(fileService.createFileWithContent(any(), eq("p-foreign"), any(), eq(user))).thenThrow(
            new AccessDeniedException("file", "p-foreign")
        );

        ImportTarget target = new ImportTarget.ExistingProject("p-foreign");

        assertThrows(AccessDeniedException.class, () -> service.claim("id", target, user));
    }

    private static CreateImportCommand command(String code) {
        return new CreateImportCommand(code, null, null, null, null);
    }

    private static PendingImport pendingImport(Instant expiresAt, Instant claimedAt) {
        return new PendingImport("id", BELL, "Bell", "bell.qasm", ImportSource.UNKNOWN, NOW.minusSeconds(60), expiresAt, claimedAt);
    }
}
