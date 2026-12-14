package com.hotelflow.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Properties;

/**
 * Configuration manager for Razorpay Payment Gateway integration.
 * Retrieves API credentials strictly from environment variables, system properties,
 * or local config.properties file.
 * Never hardcodes API keys or secrets in source code.
 */
public class RazorpayConfig {

    public static final String ENV_KEY_ID = "RAZORPAY_KEY_ID";
    public static final String ENV_KEY_SECRET = "RAZORPAY_KEY_SECRET";
    public static final String PROP_KEY_ID = "razorpay.key.id";
    public static final String PROP_KEY_SECRET = "razorpay.key.secret";

    public static final String CURRENCY_INR = "INR";
    public static final String MERCHANT_NAME = "HotelFlow - Hotel Booking System";
    public static final String THEME_COLOR = "#2563eb"; // Royal Blue matching HotelFlow design

    private static String cachedKeyId = null;
    private static String cachedKeySecret = null;
    private static boolean configLoaded = false;
    private static boolean manuallyConfigured = false;
    private static long lastPropFileModified = 0;

    private static String cleanKey(String key) {
        if (key == null) return null;
        key = key.trim();
        if ((key.startsWith("\"") && key.endsWith("\"")) || (key.startsWith("'") && key.endsWith("'"))) {
            key = key.substring(1, key.length() - 1).trim();
        }
        return key;
    }

    private static synchronized void loadConfig() {
        if (manuallyConfigured) return;

        File propFile = new File("config.properties");
        if (configLoaded && (!propFile.exists() || propFile.lastModified() == lastPropFileModified)) {
            return;
        }

        // 1. Check local config.properties first if present
        if (propFile.exists()) {
            try (InputStream in = new FileInputStream(propFile)) {
                Properties p = new Properties();
                p.load(in);
                lastPropFileModified = propFile.lastModified();
                String fileKeyId = p.getProperty(ENV_KEY_ID, p.getProperty(PROP_KEY_ID));
                String fileKeySecret = p.getProperty(ENV_KEY_SECRET, p.getProperty(PROP_KEY_SECRET));
                if (fileKeyId != null && !fileKeyId.isBlank()) cachedKeyId = cleanKey(fileKeyId);
                if (fileKeySecret != null && !fileKeySecret.isBlank()) cachedKeySecret = cleanKey(fileKeySecret);
            } catch (Exception ignored) {}
        }

        // 2. Check System Properties (e.g. -Drazorpay.key.id=...)
        String propId = System.getProperty(PROP_KEY_ID);
        String propSec = System.getProperty(PROP_KEY_SECRET);
        if (propId != null && !propId.isBlank()) cachedKeyId = cleanKey(propId);
        if (propSec != null && !propSec.isBlank()) cachedKeySecret = cleanKey(propSec);

        // 3. Check Environment Variables (e.g. export RAZORPAY_KEY_ID=...)
        if (cachedKeyId == null || cachedKeyId.isBlank()) {
            cachedKeyId = cleanKey(System.getenv(ENV_KEY_ID));
        }
        if (cachedKeySecret == null || cachedKeySecret.isBlank()) {
            cachedKeySecret = cleanKey(System.getenv(ENV_KEY_SECRET));
        }

        // 4. Fallback: Check local .env if present
        if (cachedKeyId == null || cachedKeySecret == null) {
            File envFile = new File(".env");
            if (envFile.exists()) {
                try (InputStream in = new FileInputStream(envFile)) {
                    Properties p = new Properties();
                    p.load(in);
                    if (cachedKeyId == null) cachedKeyId = cleanKey(p.getProperty(ENV_KEY_ID));
                    if (cachedKeySecret == null) cachedKeySecret = cleanKey(p.getProperty(ENV_KEY_SECRET));
                } catch (Exception ignored) {}
            }
        }

        configLoaded = true;
    }

    public static synchronized void setCredentials(String keyId, String keySecret) {
        cachedKeyId = cleanKey(keyId);
        cachedKeySecret = cleanKey(keySecret);
        configLoaded = true;
        manuallyConfigured = true;
    }

    public static synchronized void saveToConfigFile(String keyId, String keySecret) {
        setCredentials(keyId, keySecret);
        try {
            File propFile = new File("config.properties");
            Properties p = new Properties();
            if (propFile.exists()) {
                try (InputStream in = new FileInputStream(propFile)) {
                    p.load(in);
                } catch (Exception ignored) {}
            }
            p.setProperty(ENV_KEY_ID, cachedKeyId != null ? cachedKeyId : "");
            p.setProperty(ENV_KEY_SECRET, cachedKeySecret != null ? cachedKeySecret : "");
            try (FileOutputStream out = new FileOutputStream(propFile)) {
                p.store(out, "HotelFlow - Razorpay Gateway Configuration");
            }
            lastPropFileModified = propFile.lastModified();
            System.out.println("[RazorpayConfig] Credentials saved to config.properties");
        } catch (Exception e) {
            System.err.println("[RazorpayConfig] Warning: Could not write to config.properties: " + e.getMessage());
        }
    }

    public static synchronized void reload() {
        configLoaded = false;
        manuallyConfigured = false;
        lastPropFileModified = 0;
        loadConfig();
    }

    public static String getKeyId() {
        loadConfig();
        return cachedKeyId != null ? cachedKeyId : "";
    }

    public static String getKeySecret() {
        loadConfig();
        return cachedKeySecret != null ? cachedKeySecret : "";
    }

    public static boolean isConfigured() {
        loadConfig();
        return cachedKeyId != null && !cachedKeyId.isBlank()
                && cachedKeySecret != null && !cachedKeySecret.isBlank();
    }

    public static boolean isTestMode() {
        loadConfig();
        return cachedKeyId != null && cachedKeyId.startsWith("rzp_test_");
    }

    public static String getMaskedKeyId() {
        String key = getKeyId();
        if (key.length() <= 8) return key;
        return key.substring(0, 8) + "..." + key.substring(key.length() - 4);
    }
}
