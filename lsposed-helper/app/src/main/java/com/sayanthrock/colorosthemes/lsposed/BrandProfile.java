package com.sayanthrock.colorosthemes.lsposed;

import java.util.Locale;

/** Pure brand detection for OPPO, realme, OnePlus (primary) and Redmi/Xiaomi. */
public final class BrandProfile {

    public enum Brand { OPPO, REALME, ONEPLUS, REDMI_XIAOMI, OTHER }

    private BrandProfile() { }

    public static Brand detect(String brand, String manufacturer) {
        String b = norm(brand);
        String m = norm(manufacturer);
        if (has(b, "realme") || has(m, "realme")) return Brand.REALME;
        if (has(b, "oneplus") || has(m, "oneplus")) return Brand.ONEPLUS;
        if (has(b, "oppo") || has(m, "oppo")) return Brand.OPPO;
        if (has(b, "redmi") || has(b, "xiaomi") || has(b, "poco")
                || has(m, "xiaomi")) return Brand.REDMI_XIAOMI;
        // OPlus-family devices sometimes report only the parent manufacturer.
        if (has(m, "oplus")) return Brand.OPPO;
        return Brand.OTHER;
    }

    public static String displayName(Brand brand) {
        switch (brand) {
            case OPPO: return "OPPO";
            case REALME: return "realme";
            case ONEPLUS: return "OnePlus";
            case REDMI_XIAOMI: return "Redmi / Xiaomi";
            default: return "Android";
        }
    }

    public static String skinName(Brand brand) {
        switch (brand) {
            case OPPO: return "ColorOS";
            case REALME: return "realme UI";
            case ONEPLUS: return "OxygenOS";
            case REDMI_XIAOMI: return "HyperOS / MIUI";
            default: return "Android";
        }
    }

    public static boolean isPrimary(Brand brand) {
        return brand == Brand.OPPO || brand == Brand.REALME || brand == Brand.ONEPLUS;
    }

    /** Candidate theme-store packages, most specific first. */
    public static String[] themeStorePackages(Brand brand) {
        switch (brand) {
            case REALME:
                return new String[]{"com.heytap.themestore", "com.oplus.themestore",
                        "com.realme.themestore", "com.coloros.themestore"};
            case ONEPLUS:
                return new String[]{"com.oplus.themestore", "com.oneplus.themestore",
                        "com.heytap.themestore"};
            case REDMI_XIAOMI:
                return new String[]{"com.android.thememanager"};
            case OPPO:
            default:
                return new String[]{"com.oplus.themestore", "com.heytap.themestore",
                        "com.coloros.themestore"};
        }
    }

    /** Candidate launcher packages for icon/home-screen customisation. */
    public static String[] launcherPackages(Brand brand) {
        switch (brand) {
            case REALME:
                return new String[]{"com.realme.launcher", "com.oplus.launcher",
                        "com.android.launcher"};
            case ONEPLUS:
                return new String[]{"net.oneplus.launcher", "com.oplus.launcher",
                        "com.android.launcher"};
            case REDMI_XIAOMI:
                return new String[]{"com.miui.home", "com.android.launcher"};
            case OPPO:
            default:
                return new String[]{"com.oplus.launcher", "com.coloros.launcher",
                        "com.android.launcher"};
        }
    }

    public static String capabilitySummary(Brand brand, boolean rooted) {
        String base = displayName(brand) + " (" + skinName(brand) + "): wallpaper, "
                + "theme store, icons via launcher, widgets, shortcuts, accent and "
                + "display options work without root where Android allows.";
        if (rooted) {
            return base + " Root detected: density, secure settings and overlay "
                    + "controls are also available.";
        }
        return base + " System UI, font and overlay changes that Android reserves "
                + "for system apps need root, Shizuku/ADB grant, or the brand theme store.";
    }

    private static String norm(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.US);
    }

    private static boolean has(String value, String needle) {
        return value.contains(needle);
    }
}
