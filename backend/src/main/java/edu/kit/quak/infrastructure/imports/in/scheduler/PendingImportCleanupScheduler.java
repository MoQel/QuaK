package edu.kit.quak.infrastructure.imports.in.scheduler;

import edu.kit.quak.application.imports.ports.in.ImportServicePort;
import edu.kit.quak.infrastructure.imports.config.ImportProperties;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

/** Periodically deletes imports that were never opened before they expired. */
@Component
public class PendingImportCleanupScheduler implements SchedulingConfigurer {

    private final ImportServicePort importService;
    private final ImportProperties properties;

    public PendingImportCleanupScheduler(ImportServicePort importService, ImportProperties properties) {
        this.importService = importService;
        this.properties = properties;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(this::deleteExpiredImports, properties.cleanupInterval());
    }

    void deleteExpiredImports() {
        importService.deleteExpired();
    }
}
