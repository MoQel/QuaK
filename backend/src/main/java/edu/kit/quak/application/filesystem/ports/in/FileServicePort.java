package edu.kit.quak.application.filesystem.ports.in;

import edu.kit.quak.core.filesystem.model.File;
import edu.kit.quak.core.user.model.User;

public interface FileServicePort {
    File createFile(File element, String parentId, User user);

    /**
     * Creates a file with the given content in the parent container. If the parent already has a
     * child with the name, the first free numbered variant is used, e.g. "bell (2).qasm".
     */
    File createFileWithContent(String name, String parentId, byte[] content, User user);

    File renameFile(String fId, String newName, User user);

    void removeFile(String id, User user);

    File retrieveFile(String id, User user);

    void setFileContent(String fileId, byte[] content, User user);

    byte[] getFileContent(String fileId, User user);
}
