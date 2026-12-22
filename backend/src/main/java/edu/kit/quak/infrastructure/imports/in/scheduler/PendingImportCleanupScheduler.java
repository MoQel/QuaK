package edu.kit.quak.infrastructure.imports.in.scheduler;

import edu.kit.quak.application.imports.ports.in.ImportServicePort;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class PendingImportCleanupScheduler {

    private final ImportServicePort importService;

    public PendingImportCleanupScheduler(ImportServicePort importService) {
        this.importService = importService;
    }

    @Scheduled(fixedDelayString = "${app.import.cleanup-interval}")
    public void deleteExpiredImports() {
        importService.deleteExpired();
    }
}
