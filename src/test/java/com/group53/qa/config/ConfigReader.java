package com.group53.qa.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads settings from src/test/resources/config.properties.
 * A JVM system property with the same name wins, so any setting can be
 * overridden from the command line, e.g. mvnw.cmd test -Dbrowser=firefox
 */
public final class ConfigReader {

    private static final Properties PROPERTIES = load();

    private ConfigReader() {
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = ConfigReader.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in == null) {
                throw new IllegalStateException("config.properties was not found in src/test/resources");
            }
            properties.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read config.properties", e);
        }
        return properties;
    }

    public static String get(String key) {
        String override = System.getProperty(key);
        // Maven passes "${key}" literally when the property was not given on the command line
        if (override != null && !override.isBlank() && !override.startsWith("${")) {
            return override.trim();
        }
        String value = PROPERTIES.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Missing setting '" + key + "' in config.properties");
        }
        return value.trim();
    }

    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }

    public static boolean getBoolean(String key) {
        return Boolean.parseBoolean(get(key));
    }

    public static String baseUrl() {
        String url = get("baseUrl");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
