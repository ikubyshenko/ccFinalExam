package finalexam.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Reads process environment variables and falls back to the project-root .env file. */
public final class Environment {
    private static final Map<String, String> DOT_ENV = loadDotEnv();

    private Environment() {
    }

    public static String get(String name) {
        String value = System.getenv(name);
        if (value != null && !value.isBlank()) {
            return value;
        }
        return DOT_ENV.get(name);
    }

    public static String getOrDefault(String name, String defaultValue) {
        String value = get(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static Map<String, String> loadDotEnv() {
        Path envFile = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize().resolve(".env");
        if (!Files.isRegularFile(envFile)) {
            return Map.of();
        }

        Map<String, String> values = new HashMap<>();
        try {
            for (String sourceLine : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
                String line = sourceLine.strip();
                if (line.startsWith("\uFEFF")) {
                    line = line.substring(1).stripLeading();
                }
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("export ")) {
                    line = line.substring("export ".length()).stripLeading();
                }

                int separator = line.indexOf('=');
                if (separator <= 0) {
                    continue;
                }
                String name = line.substring(0, separator).strip();
                String value = unquote(line.substring(separator + 1).strip());
                if (!name.isEmpty()) {
                    values.put(name, value);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read the project .env file.", exception);
        }
        return Map.copyOf(values);
    }

    private static String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}
