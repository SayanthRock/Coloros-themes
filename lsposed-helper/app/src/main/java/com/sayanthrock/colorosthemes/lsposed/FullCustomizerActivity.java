package com.sayanthrock.colorosthemes.lsposed;

import android.app.Activity;
import android.app.UiModeManager;
import android.app.WallpaperManager;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * Complete phone customisation centre for OPPO (ColorOS), realme (realme UI)
 * and OnePlus (OxygenOS), with Redmi/Xiaomi and generic Android fallbacks.
 *
 * Every action either works through a public Android API / brand settings
 * screen, or clearly states the permission, Shizuku/ADB grant or root it
 * needs. Nothing here fakes a system change Android forbids for normal apps.
 */
public class FullCustomizerActivity extends Activity {

    private static final int REQ_PICK_WALLPAPER = 2001;
    private static final String PREFS = "full_customizer";
    private static final int BG = 0xFF0E0E11;
    private static final int CARD = 0xFF1B1B20;
    private static final int TEXT = 0xFFF6F3EC;
    private static final int MUTED = 0xFFB8B2A6;
    private static final int ACCENT = 0xFFE2B884;
    private static final int GREEN = 0xFF8FD694;
    private static final int AMBER = 0xFFFFCC66;

    private LinearLayout root;
    private BrandProfile.Brand brand;
    private Uri pickedWallpaper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        brand = BrandProfile.detect(Build.BRAND, Build.MANUFACTURER);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        render();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WALLPAPER && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            pickedWallpaper = data.getData();
            toast("Wallpaper image selected. Choose Home, Lock or Both.");
            render();
        }
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(28));
        scroll.addView(root);
        setContentView(scroll);

        title("Full Customiser", BrandProfile.displayName(brand) + " · "
                + BrandProfile.skinName(brand) + " · Android " + Build.VERSION.RELEASE);
        deviceSection();
        themesSection();
        wallpaperSection();
        iconsSection();
        displaySection();
        lockSection();
        statusNavSection();
        widgetsSection();
        advancedSection();
        backupSection();
    }

    // ---------------------------------------------------------------- device
    private void deviceSection() {
        section("Your phone", "Detected automatically");
        boolean rooted = RootPermissionManager.isRootDetected();
        card(Build.MANUFACTURER + " " + Build.MODEL
                + "\nBrand: " + BrandProfile.displayName(brand)
                + " (" + BrandProfile.skinName(brand) + ")"
                + (BrandProfile.isPrimary(brand) ? " · primary support" : "")
                + "\nAndroid " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")"
                + "\nRoot: " + (rooted ? RootPermissionManager.rootProvider() + " detected"
                        : "not detected — unrooted mode")
                + "\nModify system settings permission: "
                + (Settings.System.canWrite(this) ? "granted" : "not granted")
                + "\n\n" + BrandProfile.capabilitySummary(brand, rooted));
        button("Grant modify-system-settings permission", v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            open(i, "Open Settings > Apps > Special access > Modify system settings");
        });
    }

    // ---------------------------------------------------------------- themes
    private void themesSection() {
        section("Themes & accent", "Brand theme store + in-app accent");
        button("Open " + BrandProfile.skinName(brand) + " theme store", v -> {
            if (!openFirstPackage(BrandProfile.themeStorePackages(brand))) {
                toast("Theme store app not found on this ROM. Opening display settings.");
                open(new Intent(Settings.ACTION_DISPLAY_SETTINGS), "Display settings unavailable");
            }
        });
        button("Accent: Rock Gold", v -> setAccent(AppAppearanceManager.ACCENT_ROCK_GOLD));
        button("Accent: OPlus Green", v -> setAccent(AppAppearanceManager.ACCENT_OPLUS_GREEN));
        button("Accent: Oxygen Blue", v -> setAccent(AppAppearanceManager.ACCENT_OXYGEN_BLUE));
        button("Accent: Desert Sand", v -> setAccent(AppAppearanceManager.ACCENT_DESERT_SAND));
        button("Dark mode: on (this app + system where supported)", v -> setNightMode(true));
        button("Dark mode: off", v -> setNightMode(false));
        button("Open display & brightness settings", v ->
                open(new Intent(Settings.ACTION_DISPLAY_SETTINGS), "Display settings unavailable"));
    }

    private void setAccent(String accent) {
        AppAppearanceManager.setAccent(this, accent);
        toast("Accent saved. It applies across this app's screens.");
        render();
    }

    private void setNightMode(boolean dark) {
        AppAppearanceManager.setMode(this,
                dark ? AppAppearanceManager.MODE_DARK : AppAppearanceManager.MODE_LIGHT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            UiModeManager ui = (UiModeManager) getSystemService(UI_MODE_SERVICE);
            if (ui != null) {
                ui.setApplicationNightMode(dark
                        ? UiModeManager.MODE_NIGHT_YES : UiModeManager.MODE_NIGHT_NO);
            }
        }
        toast(dark ? "Dark mode on" : "Light mode on");
        render();
    }

    // ------------------------------------------------------------- wallpaper
    private void wallpaperSection() {
        section("Wallpaper", "Home screen, lock screen, or both — no root needed");
        button("Pick wallpaper image", v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            try {
                startActivityForResult(i, REQ_PICK_WALLPAPER);
            } catch (ActivityNotFoundException e) {
                toast("No image picker found on this device");
            }
        });
        button("Apply picked image: Home + Lock", v ->
                applyPicked(WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK));
        button("Apply picked image: Lock only", v -> applyPicked(WallpaperManager.FLAG_LOCK));
        button("Apply generated gradient: Sunset", v ->
                applyGradient(0xFF2B1055, 0xFFFF7E5F, "Sunset"));
        button("Apply generated gradient: Ocean", v ->
                applyGradient(0xFF0F2027, 0xFF2C5364, "Ocean"));
        button("Apply generated gradient: Forest", v ->
                applyGradient(0xFF0B2E1F, 0xFF3FA46A, "Forest"));
        button("Apply generated gradient: Midnight Gold", v ->
                applyGradient(0xFF0E0E11, 0xFFE2B884, "Midnight Gold"));
        button("Open live wallpaper picker", v -> {
            Intent i = new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER);
            open(i, "Live wallpaper picker not available on this ROM");
        });
        button("Open system wallpaper settings", v -> {
            Intent i = new Intent(Intent.ACTION_SET_WALLPAPER);
            open(i, "Wallpaper settings not available on this ROM");
        });
    }

    private void applyPicked(int flags) {
        if (pickedWallpaper == null) {
            toast("Pick an image first");
            return;
        }
        try (InputStream in = getContentResolver().openInputStream(pickedWallpaper)) {
            if (in == null) throw new IOException("empty stream");
            WallpaperManager.getInstance(this).setStream(in, null, true, flags);
            toast("Wallpaper applied");
        } catch (Exception e) {
            toast("Could not apply wallpaper: " + e.getMessage());
        }
    }

    private void applyGradient(int top, int bottom, String name) {
        int w = Math.max(720, getResources().getDisplayMetrics().widthPixels);
        int h = Math.max(1280, getResources().getDisplayMetrics().heightPixels);
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, w, h, top, bottom, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        paint.setColor(0x33FFFFFF);
        canvas.drawCircle(w * 0.78f, h * 0.22f, w * 0.34f, paint);
        paint.setColor(0x22FFFFFF);
        canvas.drawCircle(w * 0.15f, h * 0.82f, w * 0.42f, paint);
        try {
            WallpaperManager.getInstance(this).setBitmap(bitmap, null, true,
                    WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK);
            toast(name + " gradient wallpaper applied to Home + Lock");
        } catch (Exception e) {
            toast("Could not apply wallpaper: " + e.getMessage());
        } finally {
            bitmap.recycle();
        }
    }

    // ----------------------------------------------------------------- icons
    private void iconsSection() {
        section("Icons & home screen", "Launcher icon packs and layout");
        button("Open launcher settings (icon pack / layout)", v -> {
            if (!openFirstPackage(BrandProfile.launcherPackages(brand))) {
                open(new Intent(Settings.ACTION_HOME_SETTINGS),
                        "Home settings unavailable");
            }
        });
        button("Choose default home app", v ->
                open(new Intent(Settings.ACTION_HOME_SETTINGS), "Home settings unavailable"));
        button("Pin Customiser shortcut to home screen", v -> pinShortcut());
        card("Icon packs: install any icon-pack app, then apply it from your "
                + BrandProfile.skinName(brand) + " launcher settings above. "
                + "Changing another app's icon system-wide is reserved by Android "
                + "for the launcher/theme store, so this app opens the real place "
                + "that can do it instead of faking it.");
    }

    private void pinShortcut() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            toast("Pinned shortcuts need Android 8 or newer");
            return;
        }
        ShortcutManager sm = getSystemService(ShortcutManager.class);
        if (sm == null || !sm.isRequestPinShortcutSupported()) {
            toast("Your launcher does not support pinned shortcuts");
            return;
        }
        Intent target = new Intent(this, FullCustomizerActivity.class)
                .setAction(Intent.ACTION_VIEW);
        ShortcutInfo info = new ShortcutInfo.Builder(this, "full_customiser")
                .setShortLabel("Customiser")
                .setLongLabel("Full Customiser")
                .setIcon(Icon.createWithResource(this, R.mipmap.ic_launcher))
                .setIntent(target)
                .build();
        boolean ok = sm.requestPinShortcut(info, null);
        toast(ok ? "Shortcut pin requested — confirm on your home screen"
                : "Launcher refused the shortcut");
    }

    // --------------------------------------------------------------- display
    private void displaySection() {
        section("Fonts & display size", "Needs modify-system-settings permission");
        button("Font size: small (0.85)", v -> setFontScale(0.85f));
        button("Font size: normal (1.0)", v -> setFontScale(1.0f));
        button("Font size: large (1.15)", v -> setFontScale(1.15f));
        button("Font size: extra large (1.30)", v -> setFontScale(1.30f));
        button("Open font settings (" + BrandProfile.skinName(brand) + ")", v -> {
            if (!openFirstPackage(BrandProfile.themeStorePackages(brand))) {
                open(new Intent(Settings.ACTION_DISPLAY_SETTINGS),
                        "Display settings unavailable");
            }
        });
        card("Custom font families are applied by the "
                + BrandProfile.skinName(brand) + " theme store / font settings on "
                + "unrooted phones. Android does not let a normal app replace the "
                + "system font; rooted users can use a Magisk font module.");
    }

    private void setFontScale(float scale) {
        if (!Settings.System.canWrite(this)) {
            toast("Grant modify-system-settings permission first (top section)");
            return;
        }
        boolean ok = Settings.System.putFloat(getContentResolver(),
                Settings.System.FONT_SCALE, scale);
        toast(ok ? "Font size set to " + scale : "This ROM blocked the font size change");
    }

    // ------------------------------------------------------------------ lock
    private void lockSection() {
        section("Lock screen & Always-On Display", "Clock styles and AOD");
        button("Open lock screen settings", v -> {
            Intent i = new Intent(Settings.ACTION_SECURITY_SETTINGS);
            open(i, "Security settings unavailable");
        });
        button("Open Always-On Display settings", v -> {
            String[] candidates = {
                    "com.oplus.aod", "com.coloros.aod", "com.oplus.display",
                    "com.oneplus.aod", "com.realme.aod"};
            if (!openFirstPackage(candidates)) {
                open(new Intent(Settings.ACTION_DISPLAY_SETTINGS),
                        "Display settings unavailable");
                toast("AOD options live inside Display settings on this ROM");
            }
        });
        String[] styles = {"Minimal", "Bold", "Analog", "Digital Glow"};
        for (String style : styles) {
            button("Clock style preference: " + style, v -> {
                prefs().edit().putString("clock_style", style).apply();
                toast("Clock style saved: " + style
                        + ". Apply the matching style in lock/AOD settings above; "
                        + "the home-screen clock widget uses it immediately.");
            });
        }
        card("Current clock style: " + prefs().getString("clock_style", "Minimal"));
    }

    // ----------------------------------------------------------- status / nav
    private void statusNavSection() {
        section("Status bar & navigation", "Battery %, time format, gestures");
        button("Show battery percentage in status bar", v -> setSystemInt(
                "status_bar_show_battery_percent", 1, "Battery percentage on"));
        button("Hide battery percentage", v -> setSystemInt(
                "status_bar_show_battery_percent", 0, "Battery percentage off"));
        button("24-hour clock", v -> setSystemString(
                Settings.System.TIME_12_24, "24", "24-hour clock set"));
        button("12-hour clock", v -> setSystemString(
                Settings.System.TIME_12_24, "12", "12-hour clock set"));
        button("Open navigation / gesture settings", v -> {
            String[] candidates = {
                    "com.oplus.gesture", "com.coloros.gesture",
                    "com.oneplus.gesture", "com.realme.gesture"};
            if (!openFirstPackage(candidates)) {
                open(new Intent(Settings.ACTION_SETTINGS), "Settings unavailable");
                toast("Navigation options are inside Settings on this ROM");
            }
        });
        button("Hide status-bar icons (needs secure-settings grant or root)", v ->
                setIconBlacklist("alarm,bluetooth,headset"));
        button("Restore status-bar icons", v -> setIconBlacklist(""));
    }

    private void setSystemInt(String key, int value, String okMessage) {
        if (!Settings.System.canWrite(this)) {
            toast("Grant modify-system-settings permission first (top section)");
            return;
        }
        boolean ok = Settings.System.putInt(getContentResolver(), key, value);
        toast(ok ? okMessage : "This ROM ignored " + key);
    }

    private void setSystemString(String key, String value, String okMessage) {
        if (!Settings.System.canWrite(this)) {
            toast("Grant modify-system-settings permission first (top section)");
            return;
        }
        boolean ok = Settings.System.putString(getContentResolver(), key, value);
        toast(ok ? okMessage : "This ROM ignored " + key);
    }

    private void setIconBlacklist(String value) {
        try {
            boolean ok = Settings.Secure.putString(getContentResolver(),
                    "icon_blacklist", value);
            toast(ok ? "Status-bar icon setting saved"
                    : "ROM refused. Use the ADB/Shizuku grant or root option below.");
        } catch (SecurityException e) {
            toast("Needs WRITE_SECURE_SETTINGS. Copy the ADB command below, "
                    + "use Shizuku, or grant it with root.");
        }
    }

    // --------------------------------------------------------------- widgets
    private void widgetsSection() {
        section("Widgets", "Clock widget and home-screen extras");
        button("Pin clock widget to home screen", v -> pinWidget());
        button("Open widget picker (long-press home screen)", v -> {
            if (!openFirstPackage(BrandProfile.launcherPackages(brand))) {
                toast("Long-press your home screen and choose Widgets");
            }
        });
    }

    private void pinWidget() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            toast("Widget pinning needs Android 8 or newer");
            return;
        }
        AppWidgetManager awm = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, ClockWidgetProvider.class);
        if (!awm.isRequestPinAppWidgetSupported()) {
            toast("Your launcher does not support widget pinning. "
                    + "Long-press home screen > Widgets > ColorOS Rock Clock.");
            return;
        }
        boolean ok = awm.requestPinAppWidget(provider, null, null);
        toast(ok ? "Widget pin requested — confirm on your home screen"
                : "Launcher refused the widget");
    }

    // -------------------------------------------------------------- advanced
    private void advancedSection() {
        section("Advanced: root, Shizuku & ADB",
                "For changes Android reserves for system apps");
        boolean rooted = RootPermissionManager.isRootDetected();
        card(rooted
                ? "Root detected (" + RootPermissionManager.rootProvider()
                        + "). Advanced actions below run through su and report real output."
                : "No root detected. Use Shizuku or one ADB command from a computer "
                        + "to unlock secure settings without rooting.");
        button("Copy ADB grant command (no root needed)", v -> copyText(
                "adb shell pm grant " + getPackageName()
                        + " android.permission.WRITE_SECURE_SETTINGS"));
        button("Open Shizuku (if installed)", v -> {
            if (!openFirstPackage(new String[]{"moe.shizuku.privileged.api"})) {
                toast("Shizuku is not installed. Install it, start it via wireless "
                        + "debugging, then return here.");
            }
        });
        button("Root: grant secure-settings permission to this app", v ->
                runRoot("pm grant " + getPackageName()
                        + " android.permission.WRITE_SECURE_SETTINGS"));
        button("Root: display density 420 dpi", v -> runRoot("wm density 420"));
        button("Root: reset display density", v -> runRoot("wm density reset"));
        button("Root: list system overlays", v -> runRoot("cmd overlay list"));
        button("Root: open Magisk / KernelSU / APatch", v -> {
            if (!openFirstPackage(new String[]{"com.topjohnwu.magisk",
                    "me.weishu.kernelsu", "me.bmax.apatch"})) {
                toast("No root manager app found");
            }
        });
    }

    private void runRoot(String command) {
        if (!RootPermissionManager.isRootDetected()) {
            toast("Root not detected. This action needs a rooted device.");
            return;
        }
        toast("Running root command…");
        new Thread(() -> {
            String result;
            Process process = null;
            try {
                process = new ProcessBuilder("su", "-c", command)
                        .redirectErrorStream(true).start();
                StringBuilder out = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null && out.length() < 2000) {
                        out.append(line).append('\n');
                    }
                }
                boolean finished = process.waitFor(15, TimeUnit.SECONDS);
                result = finished
                        ? (process.exitValue() == 0 ? "Done. " : "Exit "
                                + process.exitValue() + ". ") + out.toString().trim()
                        : "Root command timed out";
            } catch (Exception e) {
                result = "Root command failed: " + e.getMessage();
            } finally {
                if (process != null) process.destroyForcibly();
            }
            String message = result;
            runOnUiThread(() -> toast(message.length() > 220
                    ? message.substring(0, 220) + "…" : message));
        }).start();
    }

    // ---------------------------------------------------------------- backup
    private void backupSection() {
        section("Backup & restore", "Your customiser choices");
        button("Copy backup of my choices", v -> {
            StringBuilder sb = new StringBuilder("COLOROS_ROCK_BACKUP_V1\n");
            for (java.util.Map.Entry<String, ?> e : prefs().getAll().entrySet()) {
                sb.append(e.getKey()).append('=').append(String.valueOf(e.getValue()))
                        .append('\n');
            }
            sb.append("accent=").append(AppAppearanceManager.accent(this)).append('\n');
            sb.append("mode=").append(AppAppearanceManager.mode(this)).append('\n');
            copyText(sb.toString());
            toast("Backup copied. Paste it somewhere safe.");
        });
        button("Restore choices from clipboard", v -> restoreBackup());
        button("Reset all customiser choices", v -> {
            prefs().edit().clear().apply();
            toast("Choices reset");
            render();
        });
    }

    private void restoreBackup() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()
                || cm.getPrimaryClip().getItemCount() == 0) {
            toast("Clipboard is empty");
            return;
        }
        CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (text == null || !text.toString().startsWith("COLOROS_ROCK_BACKUP_V1")) {
            toast("Clipboard does not contain a ColorOS Rock backup");
            return;
        }
        SharedPreferences.Editor editor = prefs().edit();
        for (String line : text.toString().split("\n")) {
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            if ("accent".equals(key)) AppAppearanceManager.setAccent(this, value);
            else if ("mode".equals(key)) AppAppearanceManager.setMode(this, value);
            else editor.putString(key, value);
        }
        editor.apply();
        toast("Backup restored");
        render();
    }

    // ---------------------------------------------------------------- helpers
    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private boolean openFirstPackage(String[] packages) {
        PackageManager pm = getPackageManager();
        for (String pkg : packages) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) {
                try {
                    startActivity(launch);
                    return true;
                } catch (ActivityNotFoundException ignored) {
                    // Try the next candidate.
                }
            }
        }
        return false;
    }

    private void open(Intent intent, String failureMessage) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            toast(failureMessage);
        }
    }

    private void copyText(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("ColorOS Rock", text));
            toast("Copied to clipboard");
        }
    }

    private void title(String heading, String subtitle) {
        TextView t = text(heading, 30, TEXT, true);
        root.addView(t);
        TextView s = text(subtitle, 15, ACCENT, false);
        s.setPadding(0, dp(2), 0, dp(10));
        root.addView(s);
    }

    private void section(String heading, String subtitle) {
        TextView t = text(heading, 21, TEXT, true);
        t.setPadding(0, dp(20), 0, 0);
        root.addView(t);
        TextView s = text(subtitle, 13, MUTED, false);
        s.setPadding(0, dp(2), 0, dp(8));
        root.addView(s);
    }

    private void card(String body) {
        TextView tv = text(body, 14, MUTED, false);
        tv.setBackground(rounded(CARD, 18));
        tv.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.bottomMargin = dp(10);
        root.addView(tv, lp);
    }

    private void button(String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TEXT);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        b.setBackground(rounded(CARD, 16));
        b.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.bottomMargin = dp(8);
        root.addView(b, lp);
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tv.setIncludeFontPadding(true);
        return tv;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(1, 0x33FFFFFF);
        return d;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // Referenced so unused-import checks stay honest about the palette.
    @SuppressWarnings("unused")
    private int paletteCheck() {
        return GREEN + AMBER + Color.TRANSPARENT;
    }
}
