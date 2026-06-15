package com.bloodlink.util;

import java.io.*;
import java.util.Properties;

/**
 * Utility class to read, update, and persist configurations in config.properties.
 * Dynamically resolves paths to update both source resources and target builds.
 */
public class ConfigManager {
    private static final String SRC_PATH = "src/main/resources/config.properties";
    private static final String TARGET_PATH = "target/classes/config.properties";
    private static final Properties properties = new Properties();

    static {
        loadProperties();
    }

    private static void loadProperties() {
        // Try reading from TARGET_PATH first (most up-to-date at runtime)
        File targetFile = new File(TARGET_PATH);
        if (targetFile.exists()) {
            try (InputStream input = new FileInputStream(targetFile)) {
                properties.load(input);
                System.out.println("[ConfigManager] Loaded properties from target: " + targetFile.getAbsolutePath());
                return;
            } catch (IOException e) {
                System.err.println("[ConfigManager] Error loading from target path: " + e.getMessage());
            }
        }

        // Fallback to classpath
        try (InputStream input = ConfigManager.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input != null) {
                properties.load(input);
                System.out.println("[ConfigManager] Loaded properties from ClassLoader resource.");
            } else {
                System.err.println("[ConfigManager] Resource config.properties not found on classpath.");
            }
        } catch (IOException e) {
            System.err.println("[ConfigManager] Error loading from classpath: " + e.getMessage());
        }
    }

    public static String getProperty(String key) {
        return properties.getProperty(key);
    }

    public static String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public static void setProperty(String key, String value) {
        properties.setProperty(key, value);
    }

    public static int getDonationIntervalDays() {
        try {
            String val = getProperty("system.donation.interval");
            if (val != null) {
                return Integer.parseInt(val.trim());
            }
        } catch (NumberFormatException e) {
            System.err.println("[ConfigManager] Invalid donation interval property value, using default (90): " + e.getMessage());
        }
        return 90; // Default fallback
    }

    public static boolean saveProperties() {
        boolean savedSrc = false;
        boolean savedTarget = false;

        // Try to save to source path (so it persists across clean builds)
        File srcFile = new File(SRC_PATH);
        try {
            if (srcFile.exists() || srcFile.getParentFile().exists()) {
                try (OutputStream output = new FileOutputStream(srcFile)) {
                    properties.store(output, "Updated by BloodLink Settings");
                    savedSrc = true;
                    System.out.println("[ConfigManager] Successfully saved to source: " + srcFile.getAbsolutePath());
                }
            }
        } catch (IOException e) {
            System.err.println("[ConfigManager] Failed to write to src path: " + e.getMessage());
        }

        // Try to save to target path (so changes apply instantly in the current running session)
        File targetFile = new File(TARGET_PATH);
        try {
            // Create target/classes/views directory or similar if target folder exists
            if (targetFile.exists() || targetFile.getParentFile().exists()) {
                try (OutputStream output = new FileOutputStream(targetFile)) {
                    properties.store(output, "Updated by BloodLink Settings");
                    savedTarget = true;
                    System.out.println("[ConfigManager] Successfully saved to target: " + targetFile.getAbsolutePath());
                }
            }
        } catch (IOException e) {
            System.err.println("[ConfigManager] Failed to write to target path: " + e.getMessage());
        }

        return savedSrc || savedTarget;
    }
}
