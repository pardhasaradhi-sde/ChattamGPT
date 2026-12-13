package com.chattamgpt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@SpringBootApplication
@EnableAsync
public class ChattamGptApplication {
    private static final List<String> LOADED_KEYS = List.of(
            "GEMINI_API_KEY",
            "GEMINI_MODEL",
            "GROQ_API_KEY",
            "GROQ_MODEL"
    );

    public static void main(String[] args) {
        loadDotEnv();
        SpringApplication.run(ChattamGptApplication.class, args);
    }

    private static void loadDotEnv() {
        List<Path> candidates = List.of(Path.of(".env"), Path.of("..", ".env"));

        for (Path path : candidates) {
            if (!Files.exists(path)) {
                continue;
            }

            try {
                for (String line : Files.readAllLines(path)) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#") || !trimmed.contains("=")) {
                        continue;
                    }

                    int equalsIndex = trimmed.indexOf('=');
                    String key = trimmed.substring(0, equalsIndex).trim();
                    String value = trimmed.substring(equalsIndex + 1).trim();

                    if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                        value = value.substring(1, value.length() - 1);
                    }

                    if (!LOADED_KEYS.contains(key)) {
                        continue;
                    }

                    if (System.getProperty(key) == null && System.getenv(key) == null) {
                        System.setProperty(key, value);
                    }
                }
                return;
            } catch (IOException ignored) {
                // If the local .env cannot be read, Spring will still start using real environment variables.
            }
        }
    }
}
