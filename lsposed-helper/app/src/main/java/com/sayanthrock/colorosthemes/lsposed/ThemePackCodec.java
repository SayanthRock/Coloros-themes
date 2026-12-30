package com.sayanthrock.colorosthemes.lsposed;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

/**
 * Pure-Java codec for complete customer Theme Packs.
 * Encodes/decodes JSON definitions for in-app "My Themes", and generates valid
 * OplusSmartPhoneThemeInfo themeInfo.xml + theme.json + colors.xml matching
 * the repository's themes/default/theme.json and scripts/inspect-theme-package.py.
 */
public final class ThemePackCodec {

    public static final class ThemePack {
        public String id;
        public String name;
        public String author;
        public String description;
        public String uiMode;         // dark, amoled, light, system
        public int accentIndex;       // 0..8
        public int gradientStart;
        public int gradientEnd;
        public int gradientStyle;     // 0=Diagonal, 1=Vertical, 2=Radial
        public int blurPct;           // 0..100 (Home screen blur companion)
        public int dimPct;            // 0..75
        public int satPct;            // 0..200
        public boolean vignette;
        public String logoAlias;      // MainActivityDefault, MainActivityWine, ...
        public int iconShape;         // 0..4
        public int iconStyle;         // 0..7
        public int iconBg;
        public int iconFg;
        public boolean builtIn;

        public ThemePack() {
            this.id = "custom-" + System.currentTimeMillis();
            this.name = "My Rock Theme";
            this.author = "Rock Customer";
            this.description = "Custom theme built inside Rock ColorOS Customizer.";
            this.uiMode = "dark";
            this.accentIndex = 1;
            this.gradientStart = 0xFF210710;
            this.gradientEnd = 0xFFD94E73;
            this.gradientStyle = 0;
            this.blurPct = 42;
            this.dimPct = 14;
            this.satPct = 112;
            this.vignette = true;
            this.logoAlias = "MainActivityWine";
            this.iconShape = 0;
            this.iconStyle = 0;
            this.iconBg = 0xFF470F22;
            this.iconFg = 0xFFF5D7BC;
            this.builtIn = false;
        }

        public ThemePack(String id, String name, String author, String description,
                         String uiMode, int accentIndex, int gradientStart, int gradientEnd,
                         int gradientStyle, int blurPct, int dimPct, int satPct, boolean vignette,
                         String logoAlias, int iconShape, int iconStyle, int iconBg, int iconFg,
                         boolean builtIn) {
            this.id = safeId(id);
            this.name = SafetyGuard.sanitizeLabel(name, "My Rock Theme");
            this.author = SafetyGuard.sanitizeLabel(author, "Rock Customer");
            this.description = sanitizeDescription(description, "Custom Rock theme pack");
            this.uiMode = normalizeMode(uiMode);
            this.accentIndex = ContrastUtils.clampInt(accentIndex, 0, 8);
            this.gradientStart = gradientStart | 0xFF000000;
            this.gradientEnd = gradientEnd | 0xFF000000;
            this.gradientStyle = ContrastUtils.clampInt(gradientStyle, 0, 2);
            this.blurPct = ContrastUtils.clampInt(blurPct, 0, 100);
            this.dimPct = ContrastUtils.clampInt(dimPct, 0, 75);
            this.satPct = ContrastUtils.clampInt(satPct, 0, 200);
            this.vignette = vignette;
            this.logoAlias = logoAlias == null || logoAlias.isEmpty() ? "MainActivityDefault" : logoAlias;
            this.iconShape = ContrastUtils.clampInt(iconShape, 0, 4);
            this.iconStyle = ContrastUtils.clampInt(iconStyle, 0, 7);
            this.iconBg = iconBg | 0xFF000000;
            this.iconFg = iconFg | 0xFF000000;
            this.builtIn = builtIn;
        }
    }

    private ThemePackCodec() { }

    public static JSONObject toJson(ThemePack t) {
        JSONObject o = new JSONObject();
        try {
            o.put("schema", 1);
            o.put("id", safeId(t.id));
            o.put("name", SafetyGuard.sanitizeLabel(t.name, "My Rock Theme"));
            o.put("author", SafetyGuard.sanitizeLabel(t.author, "Rock Customer"));
            o.put("description", sanitizeDescription(t.description, "Custom Rock theme"));
            o.put("ui_mode", normalizeMode(t.uiMode));
            o.put("accent_index", ContrastUtils.clampInt(t.accentIndex, 0, 8));
            o.put("gradient_start", t.gradientStart | 0xFF000000);
            o.put("gradient_end", t.gradientEnd | 0xFF000000);
            o.put("gradient_style", ContrastUtils.clampInt(t.gradientStyle, 0, 2));
            o.put("blur_pct", ContrastUtils.clampInt(t.blurPct, 0, 100));
            o.put("dim_pct", ContrastUtils.clampInt(t.dimPct, 0, 75));
            o.put("sat_pct", ContrastUtils.clampInt(t.satPct, 0, 200));
            o.put("vignette", t.vignette);
            o.put("logo_alias", t.logoAlias == null ? "MainActivityDefault" : t.logoAlias);
            o.put("icon_shape", ContrastUtils.clampInt(t.iconShape, 0, 4));
            o.put("icon_style", ContrastUtils.clampInt(t.iconStyle, 0, 7));
            o.put("icon_bg", t.iconBg | 0xFF000000);
            o.put("icon_fg", t.iconFg | 0xFF000000);
        } catch (JSONException ignored) { }
        return o;
    }

    public static ThemePack fromJson(String raw) throws JSONException {
        JSONObject o = new JSONObject(raw);
        if (!o.has("name")) throw new JSONException("Missing theme name");
        return new ThemePack(
                o.optString("id", "imported-" + System.currentTimeMillis()),
                o.optString("name", "Imported Theme"),
                o.optString("author", "Rock Customer"),
                o.optString("description", "Imported theme pack"),
                o.optString("ui_mode", "dark"),
                o.optInt("accent_index", 0),
                o.optInt("gradient_start", 0xFF2B2118),
                o.optInt("gradient_end", 0xFFE2B884),
                o.optInt("gradient_style", 0),
                o.optInt("blur_pct", 38),
                o.optInt("dim_pct", 14),
                o.optInt("sat_pct", 105),
                o.optBoolean("vignette", true),
                o.optString("logo_alias", "MainActivityDefault"),
                o.optInt("icon_shape", 0),
                o.optInt("icon_style", 0),
                o.optInt("icon_bg", 0xFF141820),
                o.optInt("icon_fg", 0xFFEBCBA0),
                false
        );
    }

    /** Generates ColorOS/OPlus-compatible themeInfo.xml for .theme archives. */
    public static String buildThemeInfoXml(ThemePack t) {
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String uuid = UUID.nameUUIDFromBytes(safeId(t.id).getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .toString().toUpperCase(Locale.US);
        String pkg = "com.sayanthrock.theme." + safeId(t.id).replace('-', '_');
        String ver = BuildConfig.VERSION_NAME.replace("-debug", "");
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                + "<OplusSmartPhoneThemeInfo>\n"
                + "    <Author>" + xmlEscape(t.author) + "</Author>\n"
                + "    <Summary>" + xmlEscape(t.name) + "</Summary>\n"
                + "    <Description>" + xmlEscape(t.description) + "</Description>\n"
                + "    <UUID>" + uuid + "</UUID>\n"
                + "    <PackageName>" + pkg + "</PackageName>\n"
                + "    <VersionName>" + ver + "</VersionName>\n"
                + "    <VersionCode>" + BuildConfig.VERSION_CODE + "</VersionCode>\n"
                + "    <EditorVersion>Rock-Customizer-" + ver + "</EditorVersion>\n"
                + "    <LastModifyTime>" + date + "</LastModifyTime>\n"
                + "    <packageInfo>\n"
                + "        <package name=\"wallpaper\" version=\"1\" />\n"
                + "        <package name=\"rock_theme\" version=\"1\" />\n"
                + "    </packageInfo>\n"
                + "    <resolutionInfo>\n"
                + "        <resolution>2400*1080</resolution>\n"
                + "        <resolution>2772*1240</resolution>\n"
                + "    </resolutionInfo>\n"
                + "</OplusSmartPhoneThemeInfo>\n";
    }

    public static String buildColorsXml(ThemePack t) {
        String accentHex = ContrastUtils.toHexRgb(
                UiKit.ACCENT_COLORS[ContrastUtils.clampInt(t.accentIndex, 0, UiKit.ACCENT_COLORS.length - 1)]);
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                + "<resources>\n"
                + "    <color name=\"rock_customer_accent\">" + accentHex + "</color>\n"
                + "    <color name=\"rock_customer_gradient_start\">" + ContrastUtils.toHexRgb(t.gradientStart) + "</color>\n"
                + "    <color name=\"rock_customer_gradient_end\">" + ContrastUtils.toHexRgb(t.gradientEnd) + "</color>\n"
                + "    <color name=\"rock_customer_icon_bg\">" + ContrastUtils.toHexRgb(t.iconBg) + "</color>\n"
                + "    <color name=\"rock_customer_icon_fg\">" + ContrastUtils.toHexRgb(t.iconFg) + "</color>\n"
                + "</resources>\n";
    }

    /** Safe regex tag reader — avoids XML entity expansion (XXE) on untrusted .theme files. */
    public static String extractXmlTag(String xml, String tagName) {
        if (xml == null || tagName == null || tagName.isEmpty()) return "";
        String open = "<" + tagName + ">";
        String close = "</" + tagName + ">";
        int start = xml.indexOf(open);
        if (start < 0) return "";
        int end = xml.indexOf(close, start + open.length());
        if (end < 0) return "";
        return xml.substring(start + open.length(), end).trim();
    }

    private static String normalizeMode(String m) {
        if ("amoled".equals(m) || "light".equals(m) || "system".equals(m)) return m;
        return "dark";
    }

    public static String safeId(String raw) {
        if (raw == null) return "rock-theme";
        String cleaned = raw.toLowerCase(Locale.US).replaceAll("[^a-z0-9_-]", "-").replaceAll("-+", "-").trim();
        if (cleaned.startsWith("-")) cleaned = cleaned.substring(1);
        if (cleaned.endsWith("-")) cleaned = cleaned.substring(0, cleaned.length() - 1);
        return cleaned.isEmpty() ? "rock-theme" : cleaned;
    }

    private static String sanitizeDescription(String raw, String fallback) {
        if (raw == null) return fallback;
        String cleaned = raw.replaceAll("[\\r\\n<>\"'&]", " ").replaceAll("\\s+", " ").trim();
        if (cleaned.length() > 240) cleaned = cleaned.substring(0, 240).trim();
        return cleaned.isEmpty() ? fallback : cleaned;
    }

    private static String xmlEscape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
