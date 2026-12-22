package edu.kit.quak.application.imports.ports.in;

import edu.kit.quak.core.imports.exceptions.InvalidImportException;

public sealed interface ImportTarget {
    record NewProject(String name) implements ImportTarget {}

    /** The root of a project the user owns. */
    record ExistingProject(String projectId) implements ImportTarget {
        public ExistingProject {
            if (projectId == null || projectId.isBlank()) {
                throw new InvalidImportException("A project id is required to add the import to an existing project.");
            }
        }
    }
}
