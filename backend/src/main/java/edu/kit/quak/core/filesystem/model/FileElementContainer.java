package edu.kit.quak.core.filesystem.model;

import edu.kit.quak.core.filesystem.exception.DuplicateNameException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Domain POJO for FileElementContainer A FileElementContainer is a container
 * that holds {@link
 * FileElement FileElements}.
 *
 * @author Henrik K
 */
public abstract class FileElementContainer extends FileElement {

    protected Set<FileElement> contents = new HashSet<>();

    protected FileElementContainer(String name, String parentId) {
        super(name, parentId);
    }

    protected FileElementContainer() {
        super();
    }

    public Set<FileElement> getContents() {
        return Collections.unmodifiableSet(contents);
    }

    public void setContents(Set<FileElement> contents) {
        this.contents = contents;
    }

    public void addChild(FileElement child) {
        // No duplicate names within one parent
        if (hasChildWithName(child.getName(), null)) {
            throw new DuplicateNameException(child.getName(), this.getName());
        }
        this.contents.add(child);

        child.setParentId(this.getId());
    }

    public void removeChild(FileElement child) {
        this.contents.remove(child);
        // Delete aggregate reference
        if (child.getParentId() != null && child.getParentId().equals(this.getId())) {
            child.setParentId(null);
        }
    }

    /** Returns all files in this container and its nested containers. */
    public List<File> allFiles() {
        return contents
            .stream()
            .flatMap(element ->
                switch (element) {
                    case File file -> Stream.of(file);
                    case FileElementContainer container -> container.allFiles().stream();
                    default -> Stream.empty();
                }
            )
            .toList();
    }

    /**
     * Checks whether a child with the given name (case-insensitive) already exists.
     *
     * @param name      the name to check
     * @param excludeId an optional element ID to exclude from the check (e.g. the
     *                  element being
     *                  renamed), or {@code null} to check all children
     * @return {@code true} if a matching child exists
     */
    public boolean hasChildWithName(String name, String excludeId) {
        return contents
            .stream()
            .filter(existing -> !existing.getId().equals(excludeId))
            .anyMatch(existing -> existing.getName().equalsIgnoreCase(name));
    }

    /**
     * Returns the name if no child uses it, otherwise the first free numbered variant with the
     * number placed before the extension, e.g. "bell (2).qasm".
     */
    public String nextFreeChildName(String name) {
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String extension = dot > 0 ? name.substring(dot) : "";
        String candidate = name;
        for (int number = 2; hasChildWithName(candidate, null); number++) {
            candidate = base + " (" + number + ")" + extension;
        }
        return candidate;
    }
}
