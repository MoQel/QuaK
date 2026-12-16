package edu.kit.quak.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Logs when the backend has finished starting and accepts requests. */
@Slf4j
@Component
public class StartupLogger {

    @EventListener
    public void logReady(ApplicationReadyEvent event) {
        String port = event.getApplicationContext().getEnvironment().getProperty("local.server.port");
        log.info("QuaK backend is ready on port {}", port);
    }
}
