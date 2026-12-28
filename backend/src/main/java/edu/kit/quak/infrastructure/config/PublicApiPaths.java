package edu.kit.quak.infrastructure.config;

/** Paths of the versioned API that external applications call without signing in. */
public final class PublicApiPaths {

    public static final String IMPORTS = "/api/v1/imports";

    public static final String IMPORT_TAG_DESCRIPTION =
        "Public API for external applications that open OpenQASM code in QuaK. No authentication required.";

    private PublicApiPaths() {}
}
