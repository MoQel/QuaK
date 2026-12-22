package edu.kit.quak.core.imports.model;

final class ImportText {

    private ImportText() {}

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
