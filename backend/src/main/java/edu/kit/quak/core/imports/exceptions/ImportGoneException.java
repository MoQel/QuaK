package edu.kit.quak.core.imports.exceptions;

public class ImportGoneException extends RuntimeException {

    private ImportGoneException(String message) {
        super(message);
    }

    public static ImportGoneException alreadyClaimed() {
        return new ImportGoneException("The import was already claimed.");
    }

    public static ImportGoneException expired() {
        return new ImportGoneException("The import has expired.");
    }
}
