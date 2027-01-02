package edu.kit.quak.core.imports.model;

import java.util.regex.Pattern;

final class ImportText {

    private static final Pattern CONTROL_CHARS = Pattern.compile("\\p{Cntrl}+");

    private ImportText() {}

    /** Names are shown and logged on one line. */
    static String singleLineOrNull(String value) {
        return value == null ? null : trimToNull(CONTROL_CHARS.matcher(value).replaceAll(" "));
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
