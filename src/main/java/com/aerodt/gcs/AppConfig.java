package com.aerodt.gcs;

/** Runtime settings. The backend address comes from GCS_API_URL, or -Dgcs.api.url, or the default. */
public final class AppConfig {

    public static final String DEFAULT_API_URL = "http://localhost:8000";

    private AppConfig() {
    }

    public static String apiUrl() {
        String value = System.getenv("GCS_API_URL");
        if (value == null || value.isBlank()) {
            value = System.getProperty("gcs.api.url", DEFAULT_API_URL);
        }
        return normalize(value);
    }

    static String normalize(String url) {
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
