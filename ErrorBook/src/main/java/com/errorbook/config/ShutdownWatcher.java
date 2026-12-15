package com.errorbook.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Lets stop.bat shut the application down gracefully: stop.bat creates data/stop.signal,
 * this component notices it, closes the web server and the database, then exits.
 */
@Component
public class ShutdownWatcher {

    private static final Logger log = LoggerFactory.getLogger(ShutdownWatcher.class);

    private final ConfigurableApplicationContext context;
    private final Path signalFile;

    public ShutdownWatcher(ConfigurableApplicationContext context,
                           @Value("${errorbook.shutdown-file:data/stop.signal}") String signalPath) {
        this.context = context;
        this.signalFile = Path.of(signalPath).toAbsolutePath().normalize();
    }

    @PostConstruct
    void removeStaleSignal() {
        try {
            Files.deleteIfExists(signalFile);
        } catch (IOException e) {
            log.warn("Could not remove old stop signal file {}: {}", signalFile, e.getMessage());
        }
    }

    @Scheduled(initialDelay = 3000, fixedDelay = 1000)
    void checkForStopSignal() {
        if (!Files.exists(signalFile)) {
            return;
        }
        log.info("Stop signal received - shutting ErrorBook down gracefully.");
        try {
            Files.deleteIfExists(signalFile);
        } catch (IOException e) {
            log.warn("Could not delete stop signal file: {}", e.getMessage());
        }
        Thread stopper = new Thread(() -> {
            int code = SpringApplication.exit(context, () -> 0);
            System.exit(code);
        }, "errorbook-shutdown");
        stopper.start();
    }
}
