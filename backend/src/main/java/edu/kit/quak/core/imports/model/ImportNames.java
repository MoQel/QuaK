package edu.kit.quak.core.imports.model;

import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import java.util.regex.Pattern;

/** Names of the project and the file an import creates. */
record ImportNames(String project, String file) {
    static final String DEFAULT_PROJECT = "Imported circuit";
    static final String FILE_EXTENSION = ".qasm";
    static final int MAX_LENGTH = 100;

    private static final int MAX_BASE_LENGTH = MAX_LENGTH - FILE_EXTENSION.length();
    private static final Pattern FORBIDDEN_FILE_CHARS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");

    ImportNames {
        validate(project, file);
    }

    /** Derives a missing name from the other one and appends {@code .qasm} to the file name when missing. */
    static ImportNames of(String requestedProject, String requestedFile) {
        String file = normalizeFile(requestedFile);
        String project = projectOr(requestedProject, file == null ? DEFAULT_PROJECT : withoutExtension(file));
        return new ImportNames(project, file == null ? toFile(project) : file);
    }

    static String projectOr(String requested, String fallback) {
        String project = ImportText.singleLineOrNull(requested);
        if (project == null) {
            return fallback;
        }
        validateProject(project);
        return project;
    }

    static void validate(String project, String file) {
        validateProject(project);
        if (!hasExtension(file) || withoutExtension(file).isEmpty()) {
            throw new InvalidImportException("The file name must end with %s.".formatted(FILE_EXTENSION));
        }
    }

    private static void validateProject(String project) {
        if (project.isBlank()) {
            throw new InvalidImportException("The name must not be empty.");
        }
        if (project.length() > MAX_LENGTH) {
            throw new InvalidImportException("The name must not be longer than %d characters.".formatted(MAX_LENGTH));
        }
    }

    private static String normalizeFile(String requested) {
        String file = ImportText.trimToNull(requested);
        if (file == null) {
            return null;
        }
        if (FORBIDDEN_FILE_CHARS.matcher(file).find()) {
            throw new InvalidImportException("The file name must not contain path separators or reserved characters.");
        }
        String base = withoutExtension(file);
        if (base.isEmpty() || base.length() > MAX_BASE_LENGTH) {
            throw new InvalidImportException(
                "The file name must have between 1 and %d characters before the extension.".formatted(MAX_BASE_LENGTH)
            );
        }
        return hasExtension(file) ? file : file + FILE_EXTENSION;
    }

    private static String toFile(String project) {
        String base = withoutExtension(FORBIDDEN_FILE_CHARS.matcher(project).replaceAll("_"));
        if (base.length() > MAX_BASE_LENGTH) {
            boolean splitsSurrogatePair = Character.isHighSurrogate(base.charAt(MAX_BASE_LENGTH - 1));
            base = base.substring(0, splitsSurrogatePair ? MAX_BASE_LENGTH - 1 : MAX_BASE_LENGTH);
        }
        return base + FILE_EXTENSION;
    }

    private static String withoutExtension(String file) {
        return hasExtension(file) ? file.substring(0, file.length() - FILE_EXTENSION.length()) : file;
    }

    private static boolean hasExtension(String file) {
        return file.toLowerCase().endsWith(FILE_EXTENSION);
    }
}
