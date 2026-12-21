package edu.kit.quak.infrastructure.imports.config;

import edu.kit.quak.core.imports.model.ImportPolicy;
import edu.kit.quak.infrastructure.imports.in.web.rest.ImportRateLimiter;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ImportProperties.class)
public class ImportConfiguration {

    @Bean
    public ImportPolicy importPolicy(ImportProperties properties) {
        return new ImportPolicy(properties.ttl(), properties.maxCodeLength());
    }

    @Bean
    public ImportRateLimiter importRateLimiter(ImportProperties properties, Clock clock) {
        return new ImportRateLimiter(properties.rateLimit().perMinute(), clock);
    }
}
