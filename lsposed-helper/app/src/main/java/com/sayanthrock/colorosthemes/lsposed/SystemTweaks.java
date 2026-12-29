package com.sayanthrock.colorosthemes.lsposed;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.provider.Settings;

/**
 * Dual-path system settings engine.
 *
 * Writes cleanly via the highest available authorized path:
 * 1) Direct Android Settings API (WRITE_SETTINGS / WRITE_SECURE_SETTINGS via ADB or Shizuku)
 * 2) Root shell fallback (when Magisk/KernelSU/APatch root is granted)
 * 3) Returns honest ACTION_NEEDED status with the exact ADB command if neither is granted.
 */
public final class SystemTweaks {

    public enum Status { OK, NEED_WRITE_SETTINGS, NEED_SECURE_OR_ROOT, ROM_IGNORED, FAILED }

    public static final class Outcome {
        public final Status status;
        public final String message;
        public final String adbCommand;

        public Outcome(Status status, String message, String adbCommand) {
            this.status = status;
            this.message = message;
            this.adbCommand = adbCommand;
        }

        public boolean isOk() { return status == Status.OK; }
    }

    public static final String KEY_LOCKSCREEN_SOUNDS = "lockscreen_sounds_enabled";
    private static final String SNAP_PREFS = "rock_original_snapshot";

    private SystemTweaks() { }

    // ---------- original snapshot for genuine Undo ----------

    public static void saveOriginalSnapshotIfMissing(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SNAP_PREFS, Context.MODE_PRIVATE);
        if (sp.getBoolean("captured", false)) return;
        captureOriginalSnapshot(context);
    }

    public static void captureOriginalSnapshot(Context context) {
        ContentResolver cr = context.getContentResolver();
        SharedPreferences sp = context.getSharedPreferences(SNAP_PREFS, Context.MODE_PRIVATE);
        sp.edit()
                .putBoolean("captured", true)
                .putFloat("font_scale", Settings.System.getFloat(cr, Settings.System.FONT_SCALE, 1.0f))
                .putInt("brightness", Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128))
                .putInt("brightness_mode", Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 1))
                .putInt("timeout", Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60000))
                .putInt("auto_rotate", Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0))
                .putInt("haptics", Settings.System.getInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1))
                .putInt("touch_sounds", Settings.System.getInt(cr, Settings.System.SOUND_EFFECTS_ENABLED, 0))
                .putInt("lock_sounds", Settings.System.getInt(cr, KEY_LOCKSCREEN_SOUNDS, 1))
                .putString("time_format", Settings.System.getString(cr, Settings.System.TIME_12_24))
                .putInt("battery_pct", Settings.System.getInt(cr, "battery_percentage", -1))
                .putInt("sb_battery_pct", Settings.System.getInt(cr, "status_bar_show_battery_percent", -1))
                .putString("anim_window", safeGlobalString(cr, Settings.Global.WINDOW_ANIMATION_SCALE, "1.0"))
                .putString("anim_transition", safeGlobalString(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, "1.0"))
                .putString("anim_animator", safeGlobalString(cr, Settings.Global.ANIMATOR_DURATION_SCALE, "1.0"))
                .putInt("disable_blurs", safeGlobalInt(cr, "disable_window_blurs", 0))
                .putString("icon_blacklist", safeSecureString(cr, "icon_blacklist", ""))
                .putInt("density_dpi", context.getResources().getDisplayMetrics().densityDpi)
                .apply();
    }

    public static boolean hasSnapshot(Context context) {
        return context.getSharedPreferences(SNAP_PREFS, Context.MODE_PRIVATE).getBoolean("captured", false);
    }

    public static String snapshotSummary(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SNAP_PREFS, Context.MODE_PRIVATE);
        if (!sp.getBoolean("captured", false)) return "No snapshot captured yet.";
        return "Font " + sp.getFloat("font_scale", 1.0f) + "x"
                + " • Timeout " + (sp.getInt("timeout", 60000) / 1000) + "s"
                + " • Anim " + sp.getString("anim_window", "1.0") + "x"
                + " • DPI " + sp.getInt("density_dpi", 0)
                + " • Icons hidden: " + (sp.getString("icon_blacklist", "").isEmpty() ? "none" : sp.getString("icon_blacklist", ""));
    }

    public static void restoreSnapshot(Context context, Runnable onDone) {
        SharedPreferences sp = context.getSharedPreferences(SNAP_PREFS, Context.MODE_PRIVATE);
        if (!sp.getBoolean("captured", false)) {
            if (onDone != null) onDone.run();
            return;
        }
        putSystemFloat(context, Settings.System.FONT_SCALE, sp.getFloat("font_scale", 1.0f), "Font");
        putSystemInt(context, Settings.System.SCREEN_BRIGHTNESS_MODE, sp.getInt("brightness_mode", 1), "Auto brightness");
        putSystemInt(context, Settings.System.SCREEN_BRIGHTNESS, sp.getInt("brightness", 128), "Brightness");
        putSystemInt(context, Settings.System.SCREEN_OFF_TIMEOUT, sp.getInt("timeout", 60000), "Timeout");
        putSystemInt(context, Settings.System.ACCELEROMETER_ROTATION, sp.getInt("auto_rotate", 0), "Auto rotate");
        putSystemInt(context, Settings.System.HAPTIC_FEEDBACK_ENABLED, sp.getInt("haptics", 1), "Haptics");
        putSystemInt(context, Settings.System.SOUND_EFFECTS_ENABLED, sp.getInt("touch_sounds", 0), "Touch sounds");
        putSystemInt(context, KEY_LOCKSCREEN_SOUNDS, sp.getInt("lock_sounds", 1), "Lock sounds");
        String tf = sp.getString("time_format", null);
        if (tf != null) putSystemString(context, Settings.System.TIME_12_24, tf, "Time format");
        int bp = sp.getInt("battery_pct", -1);
        if (bp >= 0) setBatteryPercent(context, bp == 1);
        String aw = sp.getString("anim_window", "1.0");
        String at = sp.getString("anim_transition", "1.0");
        String aa = sp.getString("anim_animator", "1.0");
        putGlobalString(context, Settings.Global.WINDOW_ANIMATION_SCALE, aw, "Window anim");
        putGlobalString(context, Settings.Global.TRANSITION_ANIMATION_SCALE, at, "Transition anim");
        putGlobalString(context, Settings.Global.ANIMATOR_DURATION_SCALE, aa, "Animator scale");
        putGlobalInt(context, "disable_window_blurs", sp.getInt("disable_blurs", 0), "Window blurs");
        putSecureString(context, "icon_blacklist", sp.getString("icon_blacklist", ""), "Icon blacklist");
        if (onDone != null) onDone.run();
    }

    // ---------- Settings.System helpers ----------

    public static Outcome putSystemInt(Context context, String key, int value, String label) {
        String adb = "adb shell settings put system " + key + " " + value;
        if (RootEngine.canWriteSettings(context)) {
            try {
                boolean ok = Settings.System.putInt(context.getContentResolver(), key, value);
                int readBack = Settings.System.getInt(context.getContentResolver(), key, Integer.MIN_VALUE);
                if (ok && readBack == value) return new Outcome(Status.OK, label + " updated", adb);
                if (ok) return new Outcome(Status.ROM_IGNORED, "This ROM ignored " + label, adb);
            } catch (Exception e) {
                return new Outcome(Status.FAILED, label + " failed: " + e.getMessage(), adb);
            }
        }
        if (RootEngine.isRootGrantedCached()) {
            RootEngine.runAsync("settings put system " + key + " " + value, label, null);
            return new Outcome(Status.OK, label + " applied via root", adb);
        }
        return new Outcome(Status.NEED_WRITE_SETTINGS, "Allow Modify system settings first", adb);
    }

    public static Outcome putSystemFloat(Context context, String key, float value, String label) {
        String adb = "adb shell settings put system " + key + " " + value;
        if (RootEngine.canWriteSettings(context)) {
            try {
                boolean ok = Settings.System.putFloat(context.getContentResolver(), key, value);
                float readBack = Settings.System.getFloat(context.getContentResolver(), key, -99f);
                if (ok && Math.abs(readBack - value) < 0.02f) return new Outcome(Status.OK, label + " set to " + value, adb);
                return new Outcome(Status.ROM_IGNORED, "ROM clamped/ignored " + label, adb);
            } catch (Exception e) {
                return new Outcome(Status.FAILED, label + " failed: " + e.getMessage(), adb);
            }
        }
        if (RootEngine.isRootGrantedCached()) {
            RootEngine.runAsync("settings put system " + key + " " + value, label, null);
            return new Outcome(Status.OK, label + " set via root", adb);
        }
        return new Outcome(Status.NEED_WRITE_SETTINGS, "Allow Modify system settings first", adb);
    }

    public static Outcome putSystemString(Context context, String key, String value, String label) {
        String adb = "adb shell settings put system " + key + " " + value;
        if (RootEngine.canWriteSettings(context)) {
            try {
                boolean ok = Settings.System.putString(context.getContentResolver(), key, value);
                if (ok) return new Outcome(Status.OK, label + " set to " + value, adb);
            } catch (Exception e) {
                return new Outcome(Status.FAILED, label + " failed: " + e.getMessage(), adb);
            }
        }
        if (RootEngine.isRootGrantedCached()) {
            RootEngine.runAsync("settings put system " + key + " '" + value.replace("'", "") + "'", label, null);
            return new Outcome(Status.OK, label + " applied via root", adb);
        }
        return new Outcome(Status.NEED_WRITE_SETTINGS, "Allow Modify system settings first", adb);
    }

    // ---------- Settings.Global / Secure helpers (ADB Secure OR Root!) ----------

    public static Outcome putGlobalString(Context context, String key, String value, String label) {
        String adb = "adb shell settings put global " + key + " " + value;
        if (RootEngine.hasWriteSecureSettings(context)) {
            try {
                boolean ok = Settings.Global.putString(context.getContentResolver(), key, value);
                String rb = Settings.Global.getString(context.getContentResolver(), key);
                if (ok && (value.equals(rb) || sameNumeric(value, rb))) return new Outcome(Status.OK, label + " set to " + value, adb);
                if (ok) return new Outcome(Status.ROM_IGNORED, "ROM ignored " + label, adb);
            } catch (SecurityException se) {
                return new Outcome(Status.NEED_SECURE_OR_ROOT, "Needs ADB Secure or Root", adb);
            } catch (Exception e) {
                return new Outcome(Status.FAILED, label + " failed: " + e.getMessage(), adb);
            }
        }
        if (RootEngine.isRootGrantedCached()) {
            RootEngine.runAsync("settings put global " + key + " '" + value.replace("'", "") + "'", label, null);
            return new Outcome(Status.OK, label + " applied via root", adb);
        }
        return new Outcome(Status.NEED_SECURE_OR_ROOT,
                "Grant WRITE_SECURE_SETTINGS via ADB/Shizuku once, or grant Root.", adb);
    }

    public static Outcome putGlobalInt(Context context, String key, int value, String label) {
        return putGlobalString(context, key, String.valueOf(value), label);
    }

    public static Outcome putSecureString(Context context, String key, String value, String label) {
        String safeVal = value == null ? "" : value.replace("'", "");
        String adb = "adb shell settings put secure " + key + " \"" + safeVal + "\"";
        if (RootEngine.hasWriteSecureSettings(context)) {
            try {
                boolean ok = Settings.Secure.putString(context.getContentResolver(), key, safeVal);
                if (ok) return new Outcome(Status.OK, label + " updated", adb);
            } catch (SecurityException se) {
                return new Outcome(Status.NEED_SECURE_OR_ROOT, "Needs ADB Secure or Root", adb);
            } catch (Exception e) {
                return new Outcome(Status.FAILED, label + " failed: " + e.getMessage(), adb);
            }
        }
        if (RootEngine.isRootGrantedCached()) {
            RootEngine.runAsync("settings put secure " + key + " '" + safeVal + "'", label, null);
            return new Outcome(Status.OK, label + " updated via root", adb);
        }
        return new Outcome(Status.NEED_SECURE_OR_ROOT,
                "Grant WRITE_SECURE_SETTINGS via ADB/Shizuku once, or grant Root.", adb);
    }

    public static Outcome putSecureInt(Context context, String key, int value, String label) {
        return putSecureString(context, key, String.valueOf(value), label);
    }

    // ---------- domain-specific ColorOS / realme UI / OxygenOS tweaks ----------

    public static Outcome setBatteryPercent(Context context, boolean show) {
        int v = show ? 1 : 0;
        String adb = "adb shell settings put system display_battery_percentage " + v
                + " && adb shell settings put system status_bar_show_battery_percent " + v;
        if (!RootEngine.canWriteSettings(context) && !RootEngine.isRootGrantedCached()) {
            return new Outcome(Status.NEED_WRITE_SETTINGS, "Allow Modify system settings first", adb);
        }
        if (RootEngine.canWriteSettings(context)) {
            ContentResolver cr = context.getContentResolver();
            boolean ok1 = Settings.System.putInt(cr, "battery_percentage", v);
            boolean ok2 = Settings.System.putInt(cr, "status_bar_show_battery_percent", v);
            boolean ok3 = Settings.System.putInt(cr, "display_battery_percentage", v);
            int rb1 = Settings.System.getInt(cr, "battery_percentage", -1);
            int rb2 = Settings.System.getInt(cr, "status_bar_show_battery_percent", -1);
            int rb3 = Settings.System.getInt(cr, "display_battery_percentage", -1);
            if ((ok1 || ok2 || ok3) && (rb1 == v || rb2 == v || rb3 == v)) {
                return new Outcome(Status.OK, show ? "Battery % enabled" : "Battery % hidden", adb);
            }
            return new Outcome(Status.ROM_IGNORED, "ROM uses proprietary battery key — open Status Bar settings", adb);
        }
        RootEngine.runAsync(
                "settings put system battery_percentage " + v
                        + "; settings put system status_bar_show_battery_percent " + v
                        + "; settings put system display_battery_percentage " + v,
                "Battery %", null);
        return new Outcome(Status.OK, (show ? "Battery % enabled" : "Battery % hidden") + " via root", adb);
    }

    public static Outcome setNetworkSpeed(Context context, boolean show) {
        int v = show ? 1 : 0;
        String adb = "adb shell settings put system show_network_speed " + v;
        Outcome r = putSystemInt(context, "show_network_speed", v, "Network speed");
        if (r.isOk() || r.status == Status.NEED_WRITE_SETTINGS) {
            // Also try OPlus key silently if writable
            if (RootEngine.canWriteSettings(context)) {
                try { Settings.System.putInt(context.getContentResolver(), "oplus_customize_network_speed", v); }
                catch (Exception ignored) { }
            }
            return r;
        }
        return new Outcome(Status.ROM_IGNORED,
                "ROM may control network speed only in Status Bar settings.", adb);
    }

    public static Outcome setRefreshRate(Context context, float hz) {
        if (hz <= 0f) {
            String adb = "adb shell settings delete system peak_refresh_rate && adb shell settings delete system min_refresh_rate";
            if (RootEngine.isRootGrantedCached()) {
                RootEngine.runAsync(
                        "settings delete system peak_refresh_rate; settings delete system min_refresh_rate; settings put secure oplus_customize_screen_refresh_rate 0",
                        "Refresh Auto", null);
                return new Outcome(Status.OK, "Refresh rate reset to Auto via root", adb);
            }
            if (RootEngine.canWriteSettings(context)) {
                Settings.System.putFloat(context.getContentResolver(), "peak_refresh_rate", 120f);
                Settings.System.putFloat(context.getContentResolver(), "min_refresh_rate", 60f);
                return new Outcome(Status.OK, "Refresh rate returned to Auto range", adb);
            }
            return new Outcome(Status.NEED_WRITE_SETTINGS, "Allow Modify system settings first", adb);
        }
        int rounded = Math.round(hz);
        String adb = "adb shell settings put system peak_refresh_rate " + rounded
                + " && adb shell settings put system min_refresh_rate " + rounded;
        Outcome peak = putSystemFloat(context, "peak_refresh_rate", hz, "Peak Hz");
        if (!peak.isOk() && peak.status == Status.NEED_WRITE_SETTINGS) return peak;
        putSystemFloat(context, "min_refresh_rate", hz, "Min Hz");
        if (RootEngine.isRootGrantedCached()) {
            int oplusMode = rounded >= 120 ? 1 : (rounded >= 90 ? 3 : 2);
            RootEngine.runAsync("settings put secure oplus_customize_screen_refresh_rate " + oplusMode, "OPlus Hz", null);
        }
        return new Outcome(peak.status,
                peak.isOk() ? "Requested " + rounded + " Hz (ROM may keep dynamic LTPO)" : peak.message, adb);
    }

    public static Outcome setAllAnimations(Context context, String scale) {
        String adb = "adb shell settings put global window_animation_scale " + scale
                + " && adb shell settings put global transition_animation_scale " + scale
                + " && adb shell settings put global animator_duration_scale " + scale;
        Outcome r1 = putGlobalString(context, Settings.Global.WINDOW_ANIMATION_SCALE, scale, "Window anim");
        if (!r1.isOk()) return new Outcome(r1.status, r1.message, adb);
        putGlobalString(context, Settings.Global.TRANSITION_ANIMATION_SCALE, scale, "Transition anim");
        putGlobalString(context, Settings.Global.ANIMATOR_DURATION_SCALE, scale, "Animator scale");
        return new Outcome(Status.OK, "All 3 animation scales set to " + scale + "x", adb);
    }

    public static String getIconBlacklist(Context context) {
        return safeSecureString(context.getContentResolver(), "icon_blacklist", "");
    }

    public static Outcome toggleStatusIcon(Context context, String key, boolean hide) {
        String next = IconBlacklistHelper.setHidden(getIconBlacklist(context), key, hide);
        return putSecureString(context, "icon_blacklist", next, "Status icon " + key);
    }

    // ---------- AudioManager live volume controls (100% no root!) ----------

    public static int getVolume(Context context, int stream) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        return am == null ? 0 : am.getStreamVolume(stream);
    }

    public static int getMaxVolume(Context context, int stream) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        return am == null ? 15 : Math.max(1, am.getStreamMaxVolume(stream));
    }

    public static boolean setVolume(Context context, int stream, int index) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return false;
        try {
            int max = am.getStreamMaxVolume(stream);
            am.setStreamVolume(stream, ContrastUtils.clampInt(index, 0, max), 0);
            return true;
        } catch (SecurityException ignored) {
            return false; // e.g. DND blocks ringtone mute
        }
    }

    // ---------- safe readers ----------

    public static float getFontScale(Context context) {
        return Settings.System.getFloat(context.getContentResolver(), Settings.System.FONT_SCALE, 1.0f);
    }

    public static String getTimeFormat(Context context) {
        String v = Settings.System.getString(context.getContentResolver(), Settings.System.TIME_12_24);
        return v == null ? "system" : v;
    }

    public static int getBrightness(Context context) {
        return Settings.System.getInt(context.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
    }

    public static boolean isAutoBrightness(Context context) {
        return Settings.System.getInt(context.getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
    }

    public static int getTimeoutMs(Context context) {
        return Settings.System.getInt(context.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 60000);
    }

    public static boolean getBatteryPercentState(Context context) {
        ContentResolver cr = context.getContentResolver();
        int a = Settings.System.getInt(cr, "battery_percentage", -1);
        int b = Settings.System.getInt(cr, "status_bar_show_battery_percent", -1);
        int c = Settings.System.getInt(cr, "display_battery_percentage", -1);
        if (a >= 0) return a == 1;
        if (b >= 0) return b == 1;
        if (c >= 0) return c == 1;
        return false;
    }

    public static float getPeakRefreshRate(Context context) {
        return Settings.System.getFloat(context.getContentResolver(), "peak_refresh_rate", 0f);
    }

    public static String safeGlobalString(ContentResolver cr, String key, String fallback) {
        try {
            String v = Settings.Global.getString(cr, key);
            return v == null ? fallback : v;
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public static int safeGlobalInt(ContentResolver cr, String key, int fallback) {
        try {
            return Settings.Global.getInt(cr, key, fallback);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public static String safeSecureString(ContentResolver cr, String key, String fallback) {
        try {
            String v = Settings.Secure.getString(cr, key);
            return v == null ? fallback : v;
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public static int safeSecureInt(ContentResolver cr, String key, int fallback) {
        try {
            return Settings.Secure.getInt(cr, key, fallback);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static boolean sameNumeric(String a, String b) {
        if (a == null || b == null) return false;
        try {
            return Math.abs(Float.parseFloat(a) - Float.parseFloat(b)) < 0.01f;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}
