package edu.kit.quak.application.filesystem.services;

import edu.kit.quak.application.circuit.ports.in.CircuitServicePort;
import edu.kit.quak.application.filesystem.delegator.FileElementContainerRepositoryDelegator;
import edu.kit.quak.application.filesystem.exception.FileContentNotFoundException;
import edu.kit.quak.application.filesystem.exception.FileNotFoundException;
import edu.kit.quak.application.filesystem.ports.in.FileServicePort;
import edu.kit.quak.application.filesystem.ports.out.FileContentRepositoryPort;
import edu.kit.quak.application.filesystem.ports.out.FileRepositoryPort;
import edu.kit.quak.application.user.ports.in.ProjectRoleServicePort;
import edu.kit.quak.core.filesystem.model.File;
import edu.kit.quak.core.filesystem.model.FileElement;
import edu.kit.quak.core.filesystem.model.FileElementContainer;
import edu.kit.quak.core.user.model.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class FileService extends AbstractFileElementService<File> implements FileServicePort {

    private final FileRepositoryPort repository;
    private final FileContentRepositoryPort contentRepository;
    private final CircuitServicePort circuitService;

    public FileService(
        FileRepositoryPort repository,
        FileContentRepositoryPort contentRepository,
        FileElementContainerRepositoryDelegator delegator,
        ProjectRoleServicePort roleService,
        CircuitServicePort circuitService
    ) {
        super(delegator, roleService);
        this.repository = repository;
        this.contentRepository = contentRepository;
        this.circuitService = circuitService;
    }

    // region Create
    @Override
    @Transactional
    public File createFile(File element, String parentId, User user) {
        log.debug("Creating file '{}' in parent '{}' for user '{}'", element.getName(), parentId, user.getId());
        verifyOwnershipByParentId(parentId, user);
        return addFile(getParentById(parentId), element, new byte[0], user);
    }

    @Override
    @Transactional
    public File createFileWithContent(String name, String parentId, byte[] content, User user) {
        log.debug("Creating file '{}' with content in parent '{}' for user '{}'", name, parentId, user.getId());
        FileElementContainer parent = getParentById(parentId);
        verifyOwnershipByParentId(parentId, user);
        return addFile(parent, new File(parent.nextFreeChildName(name), parentId), content, user);
    }

    private File addFile(FileElementContainer parent, File element, byte[] content, User user) {
        parent.addChild(element);
        FileElementContainer savedParent = delegator.save(parent);
        File createdFile = findElementInParent(savedParent, element.getId());
        contentRepository.saveContent(createdFile.getId(), content);
        delegator.touchRootProject(parent.getId());

        log.info("File created. fileId={}, parentId={}, userId={}", createdFile.getId(), parent.getId(), user.getId());
        return createdFile;
    }

    // endregion Create

    // region Read
    @Override
    public File retrieveFile(String fId, User user) {
        log.debug("Retrieving file '{}' for user '{}'", fId, user.getId());
        File file = retrieveWithoutAuth(fId);
        // Both OWNER and VIEWER can retrieve a file
        verifyAccessByParentId(file.getParentId(), user);
        return file;
    }

    @Override
    @Transactional
    public byte[] getFileContent(String fId, User user) {
        log.debug("Retrieving content for file '{}'", fId);
        File file = retrieveWithoutAuth(fId);
        // Both OWNER and VIEWER can read file content
        verifyAccessByParentId(file.getParentId(), user);
        return contentRepository
            .loadContent(fId)
            .orElseThrow(() -> {
                log.error("Content blob missing for existing file. fileId={}", fId);
                return new FileContentNotFoundException(fId);
            });
    }

    // endregion Retrieve

    // region Update
    @Override
    @Transactional
    public File renameFile(String fId, String newName, User user) {
        log.info("Renaming file '{}' to '{}' for user '{}'", fId, newName, user.getId());
        File file = retrieveWithoutAuth(fId);
        verifyOwnershipByParentId(file.getParentId(), user);
        checkForDuplicateName(fId, newName);
        File renamedFile = modifyElementInParent(fId, f -> f.rename(newName));
        delegator.touchRootProject(file.getParentId());
        return renamedFile;
    }

    @Override
    @Transactional
    public void setFileContent(String fId, byte[] content, User user) {
        log.info("Updating content for file '{}'", fId);
        File file = retrieveWithoutAuth(fId);
        verifyOwnershipByParentId(file.getParentId(), user);

        modifyElementInParent(fId, FileElement::setLastAccessNow);
        // Store content blob seperate
        contentRepository.saveContent(fId, content);
        delegator.touchRootProject(file.getParentId());
    }

    // endregion Update

    // region Delete
    @Override
    @Transactional
    public void removeFile(String fId, User user) {
        log.info("Removing file '{}' for user '{}'", fId, user.getId());
        File file = retrieveWithoutAuth(fId);
        verifyOwnershipByParentId(file.getParentId(), user);

        FileElementContainer parent = getParentById(file.getParentId());
        parent.removeChild(file);
        delegator.save(parent);
        contentRepository.deleteContent(fId);
        circuitService.deleteByFileId(fId);
        delegator.touchRootProject(file.getParentId());

        log.info("File removed. fileId={}, userId={}", fId, user.getId());
    }

    // endregion Delete

    // region AbstractFileElementService Implementation

    @Override
    protected File retrieveWithoutAuth(String id) {
        return repository
            .findById(id)
            .orElseThrow(() -> {
                log.warn("File not found. fileId={}", id);
                return new FileNotFoundException(id);
            });
    }

    @Override
    protected String getElementTypeName() {
        return "file";
    }

    @Override
    protected boolean isCorrectType(FileElement element) {
        return element instanceof File;
    }

    @Override
    protected File castToType(FileElement element) {
        return (File) element;
    }

    // endregion
}
