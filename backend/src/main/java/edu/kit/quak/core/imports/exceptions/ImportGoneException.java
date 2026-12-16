package edu.kit.quak.core.imports.exceptions;

/** Thrown when an import exists but has expired or was already opened. */
public class ImportGoneException extends RuntimeException {

    private ImportGoneException(String message) {
        super(message);
    }

    public static ImportGoneException alreadyOpened() {
        return new ImportGoneException("The import was already opened.");
    }

    public static ImportGoneException expired() {
        return new ImportGoneException("The import has expired.");
    }
}
