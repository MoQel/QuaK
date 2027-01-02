package edu.kit.quak.core.imports.model;

import edu.kit.quak.core.imports.exceptions.InvalidImportException;
import java.net.URI;
import java.net.URISyntaxException;

/** The application an import came from, shown to the user. Both fields may be null. */
public record ImportSource(String name, String url) {
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_URL_LENGTH = 2048;
    public static final ImportSource UNKNOWN = new ImportSource(null, null);

    public ImportSource {
        name = ImportText.singleLineOrNull(name);
        url = ImportText.trimToNull(url);
        if (name != null && name.length() > MAX_NAME_LENGTH) {
            throw new InvalidImportException("The source name must not be longer than %d characters.".formatted(MAX_NAME_LENGTH));
        }
        if (url != null && !isWebUrl(url)) {
            throw new InvalidImportException("The source URL must be an absolute http or https URL.");
        }
    }

    private static boolean isWebUrl(String url) {
        if (url.length() > MAX_URL_LENGTH) {
            return false;
        }
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
