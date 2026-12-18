package edu.kit.quak.infrastructure.config;

import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the bundled React application. A path that is neither a static file nor an API endpoint
 * gets {@code index.html}, so React Router renders it, including its own not found page.
 */
@Configuration
public class SinglePageApplicationConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        registry
            .addResourceHandler("/**")
            .addResourceLocations("classpath:/static/")
            .resourceChain(true)
            .addResolver(new FallbackToIndexResolver());
    }

    static class FallbackToIndexResolver extends PathResourceResolver {

        @Override
        @Nullable
        protected Resource getResource(@NonNull String resourcePath, @NonNull Resource location) throws IOException {
            Resource resource = super.getResource(resourcePath, location);
            if (resource != null || resourcePath.startsWith("api/") || resourcePath.contains(".")) {
                return resource;
            }
            return super.getResource("index.html", location);
        }
    }
}
