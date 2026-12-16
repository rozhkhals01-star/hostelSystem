package com.rbma.hostel;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads application settings.
 * 1. config.properties from the classpath (defaults, committed to Git)
 * 2. local.properties in the working folder (personal values such as the DB password, NOT committed)
 */
public final class AppConfig {

    private final Properties props = new Properties();

    private AppConfig() {
    }

    public static AppConfig load() {
        AppConfig config = new AppConfig();
        try (InputStream in = AppConfig.class.getResourceAsStream("/config.properties")) {
            if (in != null) {
                config.props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            Path local = Path.of("local.properties");
            if (Files.exists(local)) {
                try (InputStream localIn = new FileInputStream(local.toFile())) {
                    config.props.load(new InputStreamReader(localIn, StandardCharsets.UTF_8));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read configuration", e);
        }
        return config;
    }

    /** Creates a configuration from given properties (used by tests). */
    public static AppConfig of(Properties values) {
        AppConfig config = new AppConfig();
        config.props.putAll(values);
        return config;
    }

    public String get(String key, String defaultValue) {
        String value = props.getProperty(key);
        return value == null ? defaultValue : value.trim();
    }

    public int getInt(String key, int defaultValue) {
        String value = props.getProperty(key);
        return value == null || value.isBlank() ? defaultValue : Integer.parseInt(value.trim());
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = props.getProperty(key);
        return value == null || value.isBlank() ? defaultValue : Boolean.parseBoolean(value.trim());
    }
}
