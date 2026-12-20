package com.timebankseva.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Asynchronous file-based audit logger.
 * Demonstrates Multithreading ({@link ExecutorService}), File I/O ({@link Files}),
 * {@link AutoCloseable}, singleton {@code static} access, and exception handling.
 */
public final class BackgroundAuditLogger implements AutoCloseable {
    private static final BackgroundAuditLogger INSTANCE = new BackgroundAuditLogger();
    private final ExecutorService executor;
    private final Path logPath;

    private BackgroundAuditLogger() {
        this.logPath = Path.of(AppConstants.AUDIT_LOG_PATH);
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "timebank-audit-writer");
            t.setDaemon(true);
            return t;
        });
    }

    public static BackgroundAuditLogger getInstance() {
        return INSTANCE;
    }

    public void logEvent(String actor, String action, String details) {
        final String line = String.format("[%s] actor=%s | action=%s | details=%s%n",
                Instant.now(), actor, action, details);
        executor.submit(() -> {
            try {
                Path parent = logPath.getParent();
                if (parent != null && !Files.exists(parent)) {
                    Files.createDirectories(parent);
                }
                Files.writeString(logPath, line, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ex) {
                System.err.println("Audit log write skipped: " + ex.getMessage());
            }
        });
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}
