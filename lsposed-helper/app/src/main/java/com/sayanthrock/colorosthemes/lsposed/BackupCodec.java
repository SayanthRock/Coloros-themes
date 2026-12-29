package com.sayanthrock.colorosthemes.lsposed;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Pure JSON serializer and validated parser for Rock Customizer backups.
 * Every imported value is clamped to safe bounds so corrupt files cannot crash
 * the app or apply unsafe display settings.
 */
public final class BackupCodec {

    public static final String APP_ID = "rock-customizer";
    public static final int SCHEMA_VERSION = 3;

    public static final class Snapshot {
        public int accent = 0;
        public String uiMode = "dark";
        public int gradient = 0;
        public int customColorStart = 0xFF210710;
        public int customColorEnd = 0xFFD94E73;
        public int customStyle = 0;
        public int blurPct = 0;
        public int dimPct = 0;
        public int satPct = 100;
        public boolean blurVignette = false;
        public boolean easyMode = false;
        public String language = "en";
        public String themeTargetId = ThemeTargetRegistry.DEFAULT_TARGET_ID;
        public float fontScale = 1.0f;
        public String timeFormat = "12";
        public boolean batteryPercent = true;
        public int screenTimeoutMs = 60000;
        public boolean autoRotate = false;
        public boolean haptics = true;
        public boolean touchSounds = false;
        public boolean lockSounds = true;
        public int brightness = 128;
        public boolean autoBrightness = true;
        public float refreshRate = 0f; // 0 = auto
        public String animationScale = ""; // empty = unchanged
        public boolean disableBlurs = false;
        public String iconBlacklist = "";
    }

    private BackupCodec() { }

    public static JSONObject encode(Snapshot s) {
        JSONObject o = new JSONObject();
        try {
            o.put("app", APP_ID);
            o.put("schema", SCHEMA_VERSION);
            o.put("accent", ContrastUtils.clampInt(s.accent, 0, 8));
            o.put("ui_mode", normalizeUiMode(s.uiMode));
            o.put("gradient", ContrastUtils.clampInt(s.gradient, 0, 9));
            o.put("custom_start", s.customColorStart);
            o.put("custom_end", s.customColorEnd);
            o.put("custom_style", ContrastUtils.clampInt(s.customStyle, 0, 2));
            o.put("blur_pct", ContrastUtils.clampInt(s.blurPct, 0, 100));
            o.put("dim_pct", ContrastUtils.clampInt(s.dimPct, 0, 75));
            o.put("sat_pct", ContrastUtils.clampInt(s.satPct, 0, 200));
            o.put("blur_vignette", s.blurVignette);
            o.put("easy_mode", s.easyMode);
            o.put("language", "ml".equals(s.language) ? "ml" : "en");
            o.put("theme_target", ThemeTargetRegistry.isAllowed(s.themeTargetId)
                    ? s.themeTargetId
                    : ThemeTargetRegistry.DEFAULT_TARGET_ID);
            o.put("font_scale", (double) ContrastUtils.clamp(s.fontScale, 0.80f, 1.50f));
            o.put("time_format", "24".equals(s.timeFormat) ? "24" : "12");
            o.put("battery_percent", s.batteryPercent);
            o.put("screen_timeout_ms", ContrastUtils.clampInt(s.screenTimeoutMs, 15000, 1800000));
            o.put("auto_rotate", s.autoRotate);
            o.put("haptics", s.haptics);
            o.put("touch_sounds", s.touchSounds);
            o.put("lock_sounds", s.lockSounds);
            o.put("brightness", ContrastUtils.clampInt(s.brightness, 10, 255));
            o.put("auto_brightness", s.autoBrightness);
            o.put("refresh_rate", (double) ContrastUtils.clamp(s.refreshRate, 0f, 165f));
            o.put("animation_scale", s.animationScale == null ? "" : s.animationScale);
            o.put("disable_blurs", s.disableBlurs);
            o.put("icon_blacklist", s.iconBlacklist == null ? "" : s.iconBlacklist);
        } catch (JSONException ignored) { }
        return o;
    }

    public static Snapshot decode(String rawJson) throws JSONException {
        JSONObject o = new JSONObject(rawJson);
        String app = o.optString("app", "");
        if (!APP_ID.equals(app)) {
            throw new JSONException("Not a Rock Customizer backup file");
        }
        Snapshot s = new Snapshot();
        s.accent = ContrastUtils.clampInt(o.optInt("accent", 0), 0, 8);
        s.uiMode = normalizeUiMode(o.optString("ui_mode", "dark"));
        s.gradient = ContrastUtils.clampInt(o.optInt("gradient", 0), 0, 9);
        s.customColorStart = o.optInt("custom_start", 0xFF210710) | 0xFF000000;
        s.customColorEnd = o.optInt("custom_end", 0xFFD94E73) | 0xFF000000;
        s.customStyle = ContrastUtils.clampInt(o.optInt("custom_style", 0), 0, 2);
        s.blurPct = ContrastUtils.clampInt(o.optInt("blur_pct", 0), 0, 100);
        s.dimPct = ContrastUtils.clampInt(o.optInt("dim_pct", 0), 0, 75);
        s.satPct = ContrastUtils.clampInt(o.optInt("sat_pct", 100), 0, 200);
        s.blurVignette = o.optBoolean("blur_vignette", false);
        s.easyMode = o.optBoolean("easy_mode", false);
        s.language = "ml".equals(o.optString("language", "en")) ? "ml" : "en";
        String target = o.optString("theme_target", ThemeTargetRegistry.DEFAULT_TARGET_ID);
        s.themeTargetId = ThemeTargetRegistry.isAllowed(target)
                ? target
                : ThemeTargetRegistry.DEFAULT_TARGET_ID;
        s.fontScale = ContrastUtils.clamp((float) o.optDouble("font_scale", 1.0), 0.80f, 1.50f);
        s.timeFormat = "24".equals(o.optString("time_format", "12")) ? "24" : "12";
        s.batteryPercent = o.optBoolean("battery_percent", true);
        s.screenTimeoutMs = ContrastUtils.clampInt(o.optInt("screen_timeout_ms", 60000), 15000, 1800000);
        s.autoRotate = o.optBoolean("auto_rotate", false);
        s.haptics = o.optBoolean("haptics", true);
        s.touchSounds = o.optBoolean("touch_sounds", false);
        s.lockSounds = o.optBoolean("lock_sounds", true);
        s.brightness = ContrastUtils.clampInt(o.optInt("brightness", 128), 10, 255);
        s.autoBrightness = o.optBoolean("auto_brightness", true);
        s.refreshRate = ContrastUtils.clamp((float) o.optDouble("refresh_rate", 0.0), 0f, 165f);
        String anim = o.optString("animation_scale", "").trim();
        if (anim.equals("0") || anim.equals("0.25") || anim.equals("0.5")
                || anim.equals("0.75") || anim.equals("1") || anim.equals("1.0") || anim.equals("1.5")) {
            s.animationScale = anim;
        } else {
            s.animationScale = "";
        }
        s.disableBlurs = o.optBoolean("disable_blurs", false);
        s.iconBlacklist = IconBlacklistHelper.serialize(
                IconBlacklistHelper.parse(o.optString("icon_blacklist", "")));
        return s;
    }

    private static String normalizeUiMode(String mode) {
        if ("amoled".equals(mode) || "light".equals(mode) || "system".equals(mode)) return mode;
        return "dark";
    }
}
