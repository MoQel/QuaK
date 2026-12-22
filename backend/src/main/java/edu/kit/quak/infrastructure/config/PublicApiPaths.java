package edu.kit.quak.infrastructure.config;

import java.util.List;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** Paths and CORS rules of the versioned API that external applications call without signing in. */
public final class PublicApiPaths {

    public static final String IMPORTS = "/api/v1/imports";

    public static final String IMPORT_TAG_DESCRIPTION =
        "Public API for external applications that open OpenQASM code in QuaK. No authentication required.";

    private PublicApiPaths() {}

    public static String[] importPatterns() {
        return new String[] { IMPORTS, IMPORTS + "/**" };
    }

    /**
     * Registers the import CORS rules on the given source. Call it before registering {@code /**},
     * because the source uses the first pattern that matches.
     */
    public static void registerImportCors(UrlBasedCorsConfigurationSource source, List<String> allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "Accept"));
        configuration.setExposedHeaders(List.of("Location", "Retry-After"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);
        for (String pattern : importPatterns()) {
            source.registerCorsConfiguration(pattern, configuration);
        }
    }
}
