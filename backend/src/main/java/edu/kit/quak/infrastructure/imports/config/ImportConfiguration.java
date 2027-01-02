package edu.kit.quak.infrastructure.imports.config;

import edu.kit.quak.core.imports.model.ImportPolicy;
import edu.kit.quak.infrastructure.imports.in.web.rest.ImportRateLimitInterceptor;
import edu.kit.quak.infrastructure.imports.in.web.rest.ImportRateLimiter;
import edu.kit.quak.infrastructure.imports.in.web.rest.ImportRestAdapter;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(ImportProperties.class)
public class ImportConfiguration {

    @Bean
    public ImportPolicy importPolicy(ImportProperties properties) {
        return new ImportPolicy(properties.ttl(), properties.maxCodeLength());
    }

    @Bean
    public WebMvcConfigurer importRateLimit(ImportProperties properties, Clock clock) {
        ImportRateLimiter rateLimiter = new ImportRateLimiter(properties.rateLimit().perMinute(), clock);
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(@NonNull InterceptorRegistry registry) {
                registry.addInterceptor(new ImportRateLimitInterceptor(rateLimiter)).addPathPatterns(ImportRestAdapter.PATH);
            }
        };
    }
}
