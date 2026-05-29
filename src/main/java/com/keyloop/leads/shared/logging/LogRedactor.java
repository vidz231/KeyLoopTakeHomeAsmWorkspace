package com.keyloop.leads.shared.logging;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class LogRedactor {

    public static final String REDACTED = "[REDACTED]";

    private static final Set<String> SENSITIVE_KEY_FRAGMENTS = Set.of(
        "authorization",
        "cookie",
        "token",
        "secret",
        "password",
        "apikey",
        "apiKey",
        "email",
        "phone",
        "inquiry",
        "message",
        "note",
        "notes"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern JWT_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$");

    private LogRedactor() {
    }

    public static String sanitizeQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return "";
        }

        String[] parts = rawQuery.split("&");
        StringBuilder sanitized = new StringBuilder();
        for (int index = 0; index < parts.length; index++) {
            if (index > 0) {
                sanitized.append('&');
            }
            String part = parts[index];
            String key = part.contains("=") ? part.substring(0, part.indexOf('=')) : part;
            String value = part.contains("=") ? part.substring(part.indexOf('=') + 1) : "";
            sanitized.append(key);
            if (part.contains("=")) {
                sanitized.append('=');
            }
            sanitized.append(isSensitiveKey(key) || isSensitiveValue(value) ? REDACTED : value);
        }
        return sanitized.toString();
    }

    public static boolean isSensitiveKey(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        String normalized = key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return SENSITIVE_KEY_FRAGMENTS.stream()
            .map(fragment -> fragment.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""))
            .anyMatch(normalized::contains);
    }

    public static boolean isSensitiveValue(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return value.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())
            || EMAIL_PATTERN.matcher(value).find()
            || JWT_PATTERN.matcher(value).matches();
    }
}
