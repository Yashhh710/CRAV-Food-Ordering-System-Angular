package com.royalfare;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@SpringBootApplication
public class RoyalfareApplication {
    private static final Logger log = LoggerFactory.getLogger(RoyalfareApplication.class);

    public static void main(String[] args) throws IOException {
        loadDotEnv();

        // Ensure database parent directory exists before SQLite / Hibernate initializes
        String dbFile = System.getProperty("DB_FILE", System.getenv().getOrDefault("DB_FILE", "data/royalfare.db"));
        Path dbPath = Paths.get(dbFile).toAbsolutePath();
        Path parent = dbPath.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
            log.info("Created database parent directory: {}", parent);
        }

        SpringApplication.run(RoyalfareApplication.class, args);
    }

    /**
     * Lightweight .env loader without adding bulky dependencies.
     * Searches for .env in current directory (root) or parent directory (when executed inside backend/).
     * System environment variables and existing system properties always take precedence.
     */
    private static void loadDotEnv() {
        Path[] candidates = {
            Paths.get(".env"),
            Paths.get("../.env"),
            Paths.get("../../.env")
        };

        for (Path path : candidates) {
            if (Files.isRegularFile(path)) {
                log.info("Loading environment variables from .env file: {}", path.toAbsolutePath().normalize());
                try (BufferedReader reader = Files.newBufferedReader(path)) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        int idx = line.indexOf('=');
                        if (idx <= 0) continue;
                        String key = line.substring(0, idx).trim();
                        String val = line.substring(idx + 1).trim();
                        if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                            val = val.substring(1, val.length() - 1);
                        }
                        // Only set if not already set by system environment or JVM properties
                        if (System.getenv(key) == null && System.getProperty(key) == null) {
                            System.setProperty(key, val);
                        }
                    }
                } catch (Exception e) {
                    log.warn("Failed reading .env file from {}: {}", path, e.getMessage());
                }
                break; // Stop after first matched root .env
            }
        }
    }
}
