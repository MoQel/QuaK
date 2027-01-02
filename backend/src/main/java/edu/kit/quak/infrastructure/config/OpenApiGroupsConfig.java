package edu.kit.quak.infrastructure.config;

import edu.kit.quak.infrastructure.imports.in.web.rest.ImportRestAdapter;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Splits Swagger UI into the API for external applications and the one the QuaK frontend uses. */
@Configuration
public class OpenApiGroupsConfig {

    private static final String PUBLIC_PATHS = ImportRestAdapter.PATH + "/**";

    @Bean
    public GroupedOpenApi publicApi(OpenApiCustomizer publicApiResponses) {
        return GroupedOpenApi.builder()
            .group("public")
            .pathsToMatch(PUBLIC_PATHS)
            .addOpenApiCustomizer(publicApiResponses)
            .addOpenApiCustomizer(OpenApiGroupsConfig::describePublicApi)
            .addOpenApiCustomizer(OpenApiGroupsConfig::removeUnusedTags)
            .build();
    }

    @Bean
    public GroupedOpenApi internalApi() {
        return GroupedOpenApi.builder()
            .group("internal")
            .pathsToMatch("/api/**")
            .pathsToExclude(PUBLIC_PATHS)
            .addOpenApiCustomizer(OpenApiGroupsConfig::removeUnusedTags)
            .build();
    }

    /**
     * Drops the 401 and 403 responses that the global exception handler adds to every operation, and
     * sorts the others by status, because springdoc returns repeated annotations in random order.
     */
    @Bean
    public OpenApiCustomizer publicApiResponses() {
        return openApi ->
            openApi
                .getPaths()
                .entrySet()
                .stream()
                .filter(path -> path.getKey().startsWith(ImportRestAdapter.PATH))
                .flatMap(path -> path.getValue().readOperations().stream())
                .forEach(operation -> {
                    ApiResponses sorted = new ApiResponses();
                    new TreeMap<>(operation.getResponses()).forEach(sorted::addApiResponse);
                    sorted.remove("401");
                    sorted.remove("403");
                    operation.setResponses(sorted);
                });
    }

    private static void describePublicApi(OpenAPI openApi) {
        openApi.info(new Info().title("QuaK Public API").version("v1").description("API for external applications. No sign-in required."));
        openApi.setSecurity(null);
        openApi.getComponents().setSecuritySchemes(null);
    }

    private static void removeUnusedTags(OpenAPI openApi) {
        Set<String> used = openApi
            .getPaths()
            .values()
            .stream()
            .flatMap(path -> path.readOperations().stream())
            .flatMap(operation -> operation.getTags().stream())
            .collect(Collectors.toSet());
        openApi.setTags(
            openApi
                .getTags()
                .stream()
                .filter(tag -> used.contains(tag.getName()))
                .toList()
        );
    }
}
