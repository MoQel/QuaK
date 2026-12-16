package edu.kit.quak.infrastructure.imports.config;

import edu.kit.quak.application.filesystem.ports.in.FileServicePort;
import edu.kit.quak.application.filesystem.ports.in.ProjectServicePort;
import edu.kit.quak.application.imports.ports.in.ImportServicePort;
import edu.kit.quak.application.imports.ports.out.PendingImportRepositoryPort;
import edu.kit.quak.application.imports.services.ImportService;
import edu.kit.quak.infrastructure.imports.in.web.rest.ImportRateLimiter;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(ImportProperties.class)
public class ImportConfiguration {

    @Bean
    public ImportServicePort importService(
        PendingImportRepositoryPort repository,
        ProjectServicePort projectService,
        FileServicePort fileService,
        ImportProperties properties
    ) {
        return new ImportService(repository, projectService, fileService, Clock.systemUTC(), properties.ttl(), properties.maxCodeLength());
    }

    @Bean
    public ImportRateLimiter importRateLimiter(ImportProperties properties) {
        return new ImportRateLimiter(properties.rateLimit().perMinute(), Clock.systemUTC());
    }
}
