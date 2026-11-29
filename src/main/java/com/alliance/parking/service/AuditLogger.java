package com.alliance.parking.service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

/** Writes a small audit trail using a character-based file stream. */
public class AuditLogger {
    private final Path logFile = Path.of(System.getProperty("user.home"),
            ".mall-parking", "audit.log");

    public synchronized void log(String message) {
        try {
            Files.createDirectories(logFile.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(logFile,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND)) {
                writer.write(LocalDateTime.now() + " | " + message);
                writer.newLine();
            }
        } catch (IOException e) {
            // Audit logging must not prevent a valid parking transaction from completing.
            System.err.println("Audit log could not be written: " + e.getMessage());
        }
    }
}
