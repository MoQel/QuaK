package edu.kit.quak.core.imports.model;

final class ImportNames {

    private ImportNames() {}

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
