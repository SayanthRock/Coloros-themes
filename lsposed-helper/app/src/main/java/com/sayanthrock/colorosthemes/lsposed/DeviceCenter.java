package com.sayanthrock.colorosthemes.lsposed;

import java.util.Locale;

/**
 * Pure helpers for the Device Center (Power → Device).
 *
 * Honesty rule: a control here either performs a real change, opens the real
 * OPPO / realme / OnePlus / Android surface that owns the setting, or is
 * labelled with the tier it needs (ADB/Shizuku or Root). Nothing is faked:
 * unknown values are reported as "unknown", never guessed.
 */
public final class DeviceCenter {

    private DeviceCenter() { }

    /** Brand app groups: label + candidate packages, tried in order. */
    public static final String[][] BRAND_APPS = {
            {"Theme Store", "com.oplus.themestore", "com.heytap.themestore", "com.coloros.themestore"},
            {"Personalizations", "com.oplus.uxdesign", "com.coloros.uxdesign"},
            {"Always-On Display", "com.oplus.aod", "com.coloros.aod", "com.oneplus.aod"},
            {"Launcher", "com.oplus.launcher", "com.oppo.launcher", "net.oneplus.launcher", "com.android.launcher"},
            {"Camera", "com.oplus.camera", "com.oneplus.camera", "com.oppo.camera"},
            {"Gallery / Photos", "com.coloros.gallery3d", "com.oneplus.gallery", "com.oppo.gallery", "com.oplus.gallery"},
            {"File Manager", "com.coloros.filemanager", "com.oneplus.filemanager", "com.oppo.filemanager", "com.oplus.filemanager"},
            {"Phone Manager / Security", "com.oplus.safecenter", "com.coloros.safecenter", "com.oneplus.security", "com.coloros.oppoguardelf"},
            {"Battery", "com.oplus.battery", "com.coloros.oppoguardelf"},
            {"Eye Comfort", "com.oplus.eyeprotect", "com.coloros.eyeprotect"},
            {"Game Space", "com.oplus.games", "com.coloros.gamespaceui", "com.oneplus.gamespace"},
            {"Software Update", "com.oplus.ota", "com.oppo.ota", "com.oneplus.softwareupdate"},
            {"Clone Phone / Backup", "com.oneplus.opbackup", "com.coloros.backuprestore", "com.oplus.backuprestore"},
            {"Wallpapers", "com.oplus.wallpapers", "com.heytap.pictorial"},
            {"Notification Manager", "com.oplus.notificationmanager"},
    };

    /** A package name safe to place in a root/ADB command, or "" if invalid. */
    public static String validPackage(String raw) {
        if (raw == null) return "";
        String pkg = raw.trim();
        if (pkg.length() < 3 || pkg.length() > 128) return "";
        if (!pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+")) return "";
        return pkg;
    }

    public static String overlayCommand(String pkg, boolean enable) {
        String p = validPackage(pkg);
        return p.isEmpty() ? "" : "cmd overlay " + (enable ? "enable" : "disable") + " " + p;
    }

    public static String appStateCommand(String pkg, boolean enable) {
        String p = validPackage(pkg);
        return p.isEmpty() ? "" : "pm " + (enable ? "enable" : "disable-user --user 0") + " " + p;
    }

    /** Human uptime from elapsedRealtime millis; never negative. */
    public static String formatUptime(long elapsedMs) {
        long totalMin = Math.max(0L, elapsedMs) / 60000L;
        long days = totalMin / 1440L;
        long hours = (totalMin % 1440L) / 60L;
        long mins = totalMin % 60L;
        if (days > 0) return String.format(Locale.US, "%dd %dh %dm", days, hours, mins);
        if (hours > 0) return String.format(Locale.US, "%dh %dm", hours, mins);
        return mins + "m";
    }

    /** One report line; blank values stay honestly "unknown". */
    public static String line(String label, String value) {
        String v = value == null ? "" : value.trim();
        return label + ": " + (v.isEmpty() ? "unknown" : v) + "\n";
    }
}
