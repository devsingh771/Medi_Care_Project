package utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads configuration from {@code config.properties} and resolves Maven CLI overrides.
 */
public final class ConfigReader {

    private static final String CONFIG_RESOURCE = "config.properties";
    private static final Properties PROPERTIES = loadProperties();

    private ConfigReader() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream stream = ConfigReader.class.getClassLoader().getResourceAsStream(CONFIG_RESOURCE)) {
            if (stream == null) {
                throw new IllegalStateException("Unable to locate " + CONFIG_RESOURCE + " on classpath");
            }
            props.load(stream);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load " + CONFIG_RESOURCE, e);
        }
        return props;
    }

    /**
     * Resolves a property with Maven {@code -D} system property precedence over {@code config.properties}.
     */
    public static String get(String key) {
        String override = System.getProperty(key);
        if (override != null && !override.isBlank()) {
            return override.trim();
        }
        String value = PROPERTIES.getProperty(key);
        return value != null ? value.trim() : null;
    }

    public static String getOrDefault(String key, String defaultValue) {
        String value = get(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    public static String getBrowser() {
        return getOrDefault("browser", "chrome").toLowerCase();
    }

    public static String getEnvironment() {
        return getOrDefault("env", "qa").toLowerCase();
    }

    public static boolean isHeadless() {
        return Boolean.parseBoolean(getOrDefault("headless", "true"));
    }

    public static double getSlowMoMs() {
        return Double.parseDouble(getOrDefault("slowMo", "0"));
    }

    public static double getDefaultTimeoutMs() {
        return Double.parseDouble(getOrDefault("default.timeout.ms", "30000"));
    }

    public static String getBaseUrl(String env) {
        String override = System.getProperty("baseUrl");
        if (override != null && !override.isBlank()) {
            return stripTrailingSlash(override.trim());
        }
        String url = PROPERTIES.getProperty(env + ".base_url");
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("No base_url configured for environment: " + env);
        }
        return stripTrailingSlash(url.trim());
    }

    public static String getApiUrl(String env) {
        String override = System.getProperty("apiUrl");
        if (override != null && !override.isBlank()) {
            return stripTrailingSlash(override.trim());
        }
        String url = PROPERTIES.getProperty(env + ".api_url");
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("No api_url configured for environment: " + env);
        }
        return stripTrailingSlash(url.trim());
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
