package com.sayanthrock.colorosthemes.lsposed;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Display;
import android.view.WindowManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Runtime compatibility, package discovery, display-mode detection, and safe
 * OEM settings deep-link routing for OPPO ColorOS, realme UI, OnePlus OxygenOS,
 * and generic Android (API 26 to API 37+).
 */
public final class DeviceCompatibility {

    public static final int API_ANDROID_15 = 35;
    public static final int API_ANDROID_16 = 36;
    public static final int API_ANDROID_17 = 37;

    public static final String[] THEME_STORE_PACKAGES = new String[] {
            "com.oplus.themestore",
            "com.heytap.themestore",
            "com.coloros.themestore"
    };

    public static final String[] ROOT_MANAGER_PACKAGES = new String[] {
            "com.topjohnwu.magisk",
            "me.weishu.kernelsu",
            "com.rifsxd.ksunext",
            "me.bmax.apatch"
    };

    public static final String[] LSPOSED_PACKAGES = new String[] {
            "org.lsposed.manager",
            "org.lsposed.manager.debug",
            "io.github.lsposed.manager"
    };

    public static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";

    public static final class PackageEntry {
        public final String packageName;
        public final String label;
        public final String category;
        public final boolean installed;
        public final String versionName;

        public PackageEntry(String packageName, String label, String category,
                            boolean installed, String versionName) {
            this.packageName = packageName;
            this.label = label;
            this.category = category;
            this.installed = installed;
            this.versionName = versionName;
        }
    }

    private DeviceCompatibility() { }

    public static String brand() { return safe(Build.BRAND); }
    public static String manufacturer() { return safe(Build.MANUFACTURER); }
    public static String model() { return safe(Build.MODEL); }
    public static String device() { return safe(Build.DEVICE); }
    public static String release() { return safe(Build.VERSION.RELEASE); }
    public static int sdkInt() { return Build.VERSION.SDK_INT; }

    public static String marketName() {
        String[] keys = {
                "ro.vendor.oplus.market.name",
                "ro.oplus.market.name",
                "ro.product.marketname",
                "ro.oppo.market.name"
        };
        for (String key : keys) {
            String value = systemProperty(key);
            if (!value.isEmpty()) return value;
        }
        return Build.MODEL;
    }

    public static boolean isOplusFamilyDevice() {
        String brand = brand().toLowerCase(Locale.US);
        String manufacturer = manufacturer().toLowerCase(Locale.US);
        return containsAny(brand, "oppo", "oneplus", "realme")
                || containsAny(manufacturer, "oppo", "oneplus", "realme", "oplus");
    }

    public static String skinLabel() {
        String brand = (brand() + " " + manufacturer()).toLowerCase(Locale.US);
        String oplus = firstNonEmpty(
                systemProperty("ro.build.version.oplusrom"),
                systemProperty("ro.build.version.opporom"),
                systemProperty("ro.build.display.oplus"));
        String realme = systemProperty("ro.build.version.realmeui");
        String oxygen = systemProperty("ro.oxygen.version");

        if (!realme.isEmpty() || brand.contains("realme")) {
            return "realme UI" + (realme.isEmpty() ? "" : " " + realme) + " • Android " + release();
        }
        if (!oxygen.isEmpty() || brand.contains("oneplus")) {
            return "OxygenOS" + (oxygen.isEmpty() ? "" : " " + oxygen) + " • Android " + release();
        }
        if (!oplus.isEmpty() || brand.contains("oppo") || brand.contains("oplus")) {
            return "ColorOS" + (oplus.isEmpty() ? "" : " " + oplus) + " • Android " + release();
        }
        return "Android " + release() + " (Generic)";
    }

    public static String androidGenerationLabel() {
        int sdk = sdkInt();
        if (sdk >= API_ANDROID_17) return "Android 17+ / SDK " + sdk;
        if (sdk == API_ANDROID_16) return "Android 16 / SDK 36";
        if (sdk == API_ANDROID_15) return "Android 15 / SDK 35";
        return "Android " + release() + " / SDK " + sdk;
    }

    public static String androidSupportStatus() {
        int sdk = sdkInt();
        if (sdk == API_ANDROID_15) return "Primary target. Standard, ADB Secure, and Root paths verified by API.";
        if (sdk == API_ANDROID_16) return "Forward-compatible. Test OEM-specific keys and overlays per ROM.";
        if (sdk >= API_ANDROID_17) return "Preview/future target. Safe fallback active for OEM hooks.";
        if (sdk >= Build.VERSION_CODES.S) return "Modern Android support (12–14).";
        return "Legacy support (Android 8–11). Some controls use OEM settings shortcuts.";
    }

    public static String systemProperty(String key) {
        try {
            Class<?> c = Class.forName("android.os.SystemProperties");
            Object v = c.getMethod("get", String.class, String.class).invoke(null, key, "");
            return v == null ? "" : v.toString().trim();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static boolean hasRootManager(Context context) {
        return !findFirstInstalled(context, ROOT_MANAGER_PACKAGES).isEmpty();
    }

    public static boolean hasLsposedManager(Context context) {
        return !findFirstInstalled(context, LSPOSED_PACKAGES).isEmpty();
    }

    public static boolean hasShizuku(Context context) {
        return isPackageInstalled(context, SHIZUKU_PACKAGE);
    }

    public static String rootManagerPackage(Context context) {
        return findFirstInstalled(context, ROOT_MANAGER_PACKAGES);
    }

    public static String rootManagerLabel(Context context) {
        String pkg = rootManagerPackage(context);
        if ("com.topjohnwu.magisk".equals(pkg)) return "Magisk";
        if ("me.weishu.kernelsu".equals(pkg)) return "KernelSU";
        if ("com.rifsxd.ksunext".equals(pkg)) return "KernelSU Next";
        if ("me.bmax.apatch".equals(pkg)) return "APatch";
        return "";
    }

    public static String lsposedPackage(Context context) {
        return findFirstInstalled(context, LSPOSED_PACKAGES);
    }

    public static String themeStorePackage(Context context) {
        return findFirstInstalled(context, THEME_STORE_PACKAGES);
    }

    public static String defaultLauncherPackage(Context context) {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = context.getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        if (info == null || info.activityInfo == null) return "Not detected";
        return info.activityInfo.packageName;
    }

    public static List<Integer> supportedRefreshRates(Context context) {
        Set<Integer> rates = new LinkedHashSet<>();
        try {
            Display display = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && context instanceof Activity) {
                display = ((Activity) context).getDisplay();
            }
            if (display == null) {
                WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
                if (wm != null) display = wm.getDefaultDisplay();
            }
            if (display != null) {
                for (Display.Mode mode : display.getSupportedModes()) {
                    int hz = Math.round(mode.getRefreshRate());
                    if (hz >= 48 && hz <= 240) rates.add(hz);
                }
            }
        } catch (Throwable ignored) { }
        List<Integer> list = new ArrayList<>(rates);
        Collections.sort(list);
        return list;
    }

    public static int activeRefreshRate(Context context) {
        try {
            Display display = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && context instanceof Activity) {
                display = ((Activity) context).getDisplay();
            }
            if (display == null) {
                WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
                if (wm != null) display = wm.getDefaultDisplay();
            }
            if (display != null) return Math.round(display.getRefreshRate());
        } catch (Throwable ignored) { }
        return 0;
    }

    public static boolean isPackageInstalled(Context context, String packageName) {
        return getPackageInfoSafe(context, packageName) != null;
    }

    public static PackageInfo getPackageInfoSafe(Context context, String packageName) {
        if (packageName == null || packageName.isEmpty()) return null;
        try {
            PackageManager pm = context.getPackageManager();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0));
            }
            return pm.getPackageInfo(packageName, 0);
        } catch (PackageManager.NameNotFoundException ignored) {
            return null;
        }
    }

    public static List<PackageEntry> scanKnownPackages(Context context) {
        String[][] defs = {
                {"com.oplus.themestore", "Theme Store (OPlus)", "Theme"},
                {"com.heytap.themestore", "Theme Store (HeyTap)", "Theme"},
                {"com.coloros.themestore", "Theme Store (ColorOS)", "Theme"},
                {"com.oplus.uxdesign", "Personalizations / UX Design", "Theme"},
                {"com.coloros.uxdesign", "UX Design (Legacy)", "Theme"},
                {"com.oplus.wallpapers", "Wallpapers", "Theme"},
                {"com.android.wallpaper.livepicker", "Live Wallpaper Picker", "Theme"},
                {"com.oplus.aod", "Always-On Display (OPlus)", "Display"},
                {"com.coloros.aod", "Always-On Display (Legacy)", "Display"},
                {"com.oplus.eyeprotect", "Eye Comfort", "Display"},
                {"com.oplus.launcher", "System Launcher (OPlus)", "Home"},
                {"com.android.launcher", "System Launcher", "Home"},
                {"com.oppo.launcher", "OPPO Launcher (Legacy)", "Home"},
                {"net.oneplus.launcher", "OnePlus Launcher", "Home"},
                {"com.oplus.battery", "Battery", "System"},
                {"com.coloros.oppoguardelf", "Power Guard (Legacy)", "System"},
                {"com.oplus.notificationmanager", "Notification Manager", "System"},
                {"com.oplus.games", "Game Space / Games", "System"},
                {"com.oplus.ota", "Software Update (OTA)", "Protected"},
                {"com.oplus.camera", "Camera (OPlus)", "Device"},
                {"com.oneplus.camera", "Camera (OnePlus)", "Device"},
                {"com.coloros.gallery3d", "Gallery (ColorOS)", "Device"},
                {"com.oneplus.gallery", "Gallery (OnePlus)", "Device"},
                {"com.coloros.filemanager", "File Manager (ColorOS)", "Device"},
                {"com.oneplus.filemanager", "File Manager (OnePlus)", "Device"},
                {"com.oplus.safecenter", "Phone Manager (OPlus)", "Device"},
                {"com.coloros.safecenter", "Phone Manager (ColorOS)", "Device"},
                {"com.oneplus.opbackup", "Clone Phone / Backup", "Device"},
                {"com.topjohnwu.magisk", "Magisk", "Root"},
                {"me.weishu.kernelsu", "KernelSU", "Root"},
                {"com.rifsxd.ksunext", "KernelSU Next", "Root"},
                {"me.bmax.apatch", "APatch", "Root"},
                {"org.lsposed.manager", "LSPosed Manager", "Hooks"},
                {"io.github.lsposed.manager", "LSPosed (Fork)", "Hooks"},
                {SHIZUKU_PACKAGE, "Shizuku (No-Root ADB)", "Power"}
        };
        List<PackageEntry> result = new ArrayList<>();
        for (String[] def : defs) {
            PackageInfo info = getPackageInfoSafe(context, def[0]);
            result.add(new PackageEntry(
                    def[0],
                    def[1],
                    def[2],
                    info != null,
                    info != null && info.versionName != null ? info.versionName : ""
            ));
        }
        return result;
    }

    public static String supportReport(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("Device: ").append(marketName()).append(" (").append(model()).append(")\n");
        sb.append("Brand / Maker: ").append(brand()).append(" / ").append(manufacturer()).append('\n');
        sb.append("Codename: ").append(device()).append('\n');
        sb.append("OS: ").append(skinLabel()).append('\n');
        sb.append("Android Target: ").append(androidGenerationLabel()).append('\n');
        sb.append("Security Patch: ").append(safe(Build.VERSION.SECURITY_PATCH)).append('\n');
        sb.append("Build ID: ").append(safe(Build.DISPLAY)).append('\n');
        sb.append("OPlus Family: ").append(isOplusFamilyDevice()).append('\n');
        sb.append("Supported Hz: ").append(supportedRefreshRates(context)).append(" (active ")
                .append(activeRefreshRate(context)).append(" Hz)\n");
        sb.append("Default Launcher: ").append(defaultLauncherPackage(context)).append('\n');
        sb.append("Theme Store: ").append(firstNonEmpty(themeStorePackage(context), "not found")).append('\n');
        sb.append("Root Manager: ").append(firstNonEmpty(rootManagerLabel(context), "none")).append('\n');
        sb.append("LSPosed Manager: ").append(firstNonEmpty(lsposedPackage(context), "none")).append('\n');
        sb.append("Shizuku: ").append(hasShizuku(context) ? "installed" : "none").append('\n');
        return sb.toString();
    }

    /** Full honest device report for Device Center; blanks stay "unknown". */
    public static String fullDeviceReport(Context context) {
        StringBuilder sb = new StringBuilder(supportReport(context));
        sb.append(DeviceCenter.line("Product", Build.PRODUCT));
        sb.append(DeviceCenter.line("Hardware / Board", Build.HARDWARE + " / " + Build.BOARD));
        sb.append(DeviceCenter.line("Bootloader", Build.BOOTLOADER));
        sb.append(DeviceCenter.line("Baseband (radio)", Build.getRadioVersion()));
        sb.append(DeviceCenter.line("Kernel", System.getProperty("os.version", "")));
        sb.append(DeviceCenter.line("CPU ABIs", join(Build.SUPPORTED_ABIS)));
        sb.append(DeviceCenter.line("Fingerprint", Build.FINGERPRINT));
        sb.append(DeviceCenter.line("OPlus ROM prop", systemProperty("ro.build.version.oplusrom")));
        sb.append(DeviceCenter.line("realme UI prop", systemProperty("ro.build.version.realmeui")));
        sb.append(DeviceCenter.line("OxygenOS prop", systemProperty("ro.oxygen.version")));
        sb.append(DeviceCenter.line("Locale", Locale.getDefault().toLanguageTag()));
        sb.append(DeviceCenter.line("Uptime", DeviceCenter.formatUptime(
                android.os.SystemClock.elapsedRealtime())));
        return sb.toString();
    }

    private static String join(String[] values) {
        if (values == null || values.length == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (String v : values) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(v);
        }
        return sb.toString();
    }

    /** Launch the first installed package from a DeviceCenter brand group. */
    public static boolean openBrandApp(Context context, String[] group) {
        for (int i = 1; i < group.length; i++) {
            if (isPackageInstalled(context, group[i]) && launchPackage(context, group[i])) return true;
        }
        return false;
    }

    public static boolean brandAppInstalled(Context context, String[] group) {
        for (int i = 1; i < group.length; i++) {
            if (isPackageInstalled(context, group[i])) return true;
        }
        return false;
    }

    // ---------- safe launchers & deep links ----------

    public static boolean launchPackage(Context context, String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent == null) return false;
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException ignored) {
            return false;
        }
    }

    public static boolean openAppInfo(Context context, String pkg) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + pkg));
        return startSafe(context, intent);
    }

    public static boolean openFirstAvailable(Context context, Intent... candidates) {
        PackageManager pm = context.getPackageManager();
        for (Intent intent : candidates) {
            if (intent == null) continue;
            if (intent.resolveActivity(pm) != null && startSafe(context, intent)) {
                return true;
            }
        }
        return startSafe(context, new Intent(Settings.ACTION_SETTINGS));
    }

    public static boolean openPersonalizations(Context context) {
        return openFirstAvailable(context,
                componentIntent("com.oplus.uxdesign", "com.oplus.uxdesign.personal.PersonalizationActivity"),
                componentIntent("com.coloros.uxdesign", "com.coloros.uxdesign.personal.PersonalizationActivity"),
                new Intent("com.oplus.intent.action.PERSONALIZATION_SETTINGS"),
                new Intent("android.settings.WALLPAPER_SETTINGS"),
                new Intent(Settings.ACTION_DISPLAY_SETTINGS));
    }

    public static boolean openAodSettings(Context context) {
        return openFirstAvailable(context,
                componentIntent("com.oplus.aod", "com.oplus.aod.settings.AodMainSettingsActivity"),
                componentIntent("com.coloros.aod", "com.coloros.aod.settings.AodMainSettingsActivity"),
                new Intent("com.oplus.aod.SETTINGS"),
                new Intent("android.settings.LOCK_SCREEN_SETTINGS"),
                new Intent(Settings.ACTION_DISPLAY_SETTINGS));
    }

    public static boolean openStatusBarSettings(Context context) {
        return openFirstAvailable(context,
                new Intent("com.oplus.notificationmanager.action.NOTIFICATION_STATUS_BAR"),
                new Intent(Settings.ACTION_NOTIFICATION_ASSISTANT_SETTINGS),
                new Intent(Settings.ACTION_DISPLAY_SETTINGS),
                new Intent(Settings.ACTION_SETTINGS));
    }

    public static boolean openBatterySettings(Context context) {
        return openFirstAvailable(context,
                componentIntent("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerConsumptionActivity"),
                componentIntent("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"),
                new Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
                new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS));
    }

    public static boolean openNavigationSettings(Context context) {
        return openFirstAvailable(context,
                new Intent("com.oplus.gesture.SETTINGS"),
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                new Intent(Settings.ACTION_DISPLAY_SETTINGS));
    }

    public static boolean openThemeStore(Context context) {
        String pkg = themeStorePackage(context);
        if (!pkg.isEmpty() && launchPackage(context, pkg)) return true;
        return openPersonalizations(context);
    }

    public static boolean openDeveloperOptions(Context context) {
        return openFirstAvailable(context,
                new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
                new Intent(Settings.ACTION_SETTINGS));
    }

    public static boolean startSafe(Context context, Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException ignored) {
            return false;
        }
    }

    private static Intent componentIntent(String pkg, String cls) {
        return new Intent().setComponent(new ComponentName(pkg, cls));
    }

    private static String findFirstInstalled(Context context, String[] packages) {
        for (String pkg : packages) {
            if (isPackageInstalled(context, pkg)) return pkg;
        }
        return "";
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) return true;
        }
        return false;
    }

    private static String firstNonEmpty(String... values) {
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return "";
    }

    private static String safe(String value) {
        return value == null || value.trim().isEmpty() ? "unknown" : value.trim();
    }
}
