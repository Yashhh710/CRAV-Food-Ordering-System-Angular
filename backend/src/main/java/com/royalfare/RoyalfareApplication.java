package com.royalfare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@SpringBootApplication
public class RoyalfareApplication {
    public static void main(String[] args) throws IOException {
        // SQLite creates the database file but not its folder
        String dbFile = System.getenv().getOrDefault("DB_FILE", "data/royalfare.db");
        Path parent = Path.of(dbFile).toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        SpringApplication.run(RoyalfareApplication.class, args);
    }
}
