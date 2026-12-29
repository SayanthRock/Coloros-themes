package com.sayanthrock.colorosthemes.lsposed;

import java.util.Locale;

/**
 * Safety checks enforcing the repository's systemless-only and archive-safety rules.
 */
public final class SafetyGuard {

    private static final String[] DANGEROUS_PATTERNS = new String[] {
            "remount",
            "rw,remount",
            "remount,rw",
            "rm -rf /",
            "rm -fr /",
            "mkfs",
            "fastboot",
            "dd if=",
            ">/system",
            "> /system",
            ">/vendor",
            "> /vendor",
            ">/product",
            "> /product",
            ">/system_ext",
            "> /system_ext",
            "chmod -r 777 /system",
            "chattr ",
            "wipe "
    };

    private SafetyGuard() { }

    /**
     * Returns a human-readable warning reason if a shell command appears to
     * modify read-only system partitions or perform destructive writes, or null
     * if no dangerous pattern was matched.
     */
    public static String dangerousCommandReason(String rawCommand) {
        if (rawCommand == null || rawCommand.trim().isEmpty()) {
            return "Empty command.";
        }
        String normalized = rawCommand.toLowerCase(Locale.US).replaceAll("\\s+", " ").trim();
        for (String pattern : DANGEROUS_PATTERNS) {
            if (normalized.contains(pattern)) {
                return "Blocked/flagged for safety: contains '" + pattern
                        + "'. Rock Customizer follows a systemless-only policy and refuses direct partition writes.";
            }
        }
        if (normalized.matches(".*\\brm\\s+-?[a-z]*\\s+/(system|vendor|product|system_ext|data)(\\s|/|$).*")) {
            return "Blocked/flagged for safety: attempts to delete files inside a critical partition.";
        }
        return null;
    }

    /** Rejects ZIP entry names that could escape an extraction folder (zip-slip). */
    public static boolean isSafeZipEntry(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        if (entryName.startsWith("/") || entryName.startsWith("\\")) return false;
        String normalized = entryName.replace('\\', '/');
        if (normalized.contains("../") || normalized.equals("..") || normalized.endsWith("/..")) {
            return false;
        }
        return !normalized.contains("\0");
    }

    /** Sanitizes a single config value so it cannot inject shell statements. */
    public static String sanitizeShellToken(String raw, String fallback) {
        if (raw == null) return fallback;
        String cleaned = raw.replaceAll("[^a-zA-Z0-9._-]", "").trim();
        return cleaned.isEmpty() ? fallback : cleaned;
    }

    /** Sanitizes a display title for module.prop / XML text. */
    public static String sanitizeLabel(String raw, String fallback) {
        if (raw == null) return fallback;
        String cleaned = raw.replaceAll("[\\r\\n<>\"'&]", " ").trim();
        if (cleaned.length() > 48) cleaned = cleaned.substring(0, 48).trim();
        return cleaned.isEmpty() ? fallback : cleaned;
    }
}
