package com.sayanthrock.colorosthemes.lsposed;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Rock ColorOS Customizer v2 — brand-new standalone app.
 *
 * Honesty rule: every control either (a) performs a real, verifiable change,
 * (b) opens the real brand/Android surface that owns the setting, or
 * (c) is clearly labelled "Not supported" / "Needs root or ADB".
 * No fake toggles. Works without root; rooted phones get extra real paths.
 * */
public class MainActivity extends Activity {

    private static final int REQ_PICK_IMAGE = 2001;
    private static final int REQ_EXPORT = 2002;
    private static final int REQ_IMPORT = 2003;
    private static final int REQ_THEME = 2004;
    private static final int REQ_MODULE = 2005;
    private static final int REQ_SOUND = 2006;

    private static final String PREFS = "rock_customizer_v2";
    private static final String[] TAB_NAMES = {"Home", "Theme", "Display", "Root", "Help"};
    private static final String[] TAB_ICONS = {"⌂", "◈", "Aa", "⚙", "?"};

    private static final String[] ACCENT_NAMES = {"Desert Sand", "Ocean", "Mint", "Violet", "Rose", "Sky"};
    private static final int[] ACCENTS = {0xFFE2B884, 0xFF4FC3F7, 0xFF69F0AE, 0xFFB39DDB, 0xFFF48FB1, 0xFF82B1FF};
    private static final String[] GRADIENT_NAMES = {"Sunset", "Ocean Deep", "Forest", "Midnight Violet", "Rose Dawn", "Graphite"};
    private static final int[][] GRADIENTS = {
            {0xFFFF9A56, 0xFF7B2D8B}, {0xFF0F4C81, 0xFF00B4DB}, {0xFF134E5E, 0xFF71B280},
            {0xFF0F0C29, 0xFF7B2D8B}, {0xFFF48FB1, 0xFF7B2D8B}, {0xFF232526, 0xFF414345}};

    private int tab = 0;
    private LinearLayout root;

    // Palette (recomputed per render from mode + accent choices)
    private int bg, card, cardSoft, text, muted, border, accent;

    private SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }
    private boolean easyMode() { return prefs().getBoolean("easy_mode", false); }
    private float ts(float sp) { return easyMode() ? sp * 1.18f : sp; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        render();
        if (!prefs().getBoolean("root_asked", false) && rootManagerLabel().contains("found")) {
            prefs().edit().putBoolean("root_asked", true).apply();
            new AlertDialog.Builder(this)
                    .setTitle("Root permission allow ചെയ്യൂ")
                    .setMessage("Root manager കണ്ടു. Allow ചെയ്താൽ DPI, animation speed, night mode, overlay list തുടങ്ങിയ extra options പ്രവർത്തിക്കും. Root ഇല്ലെങ്കിലും ബാക്കി എല്ലാം പ്രവർത്തിക്കും.")
                    .setPositiveButton("Allow root", (d, w) -> runRoot("id", "Root check"))
                    .setNegativeButton("പിന്നീട്", null).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        render(); // refresh real states (permission, font scale, packages)
    }

    // ---------- palette ----------
    private void computePalette() {
        String mode = prefs().getString("ui_mode", "dark");
        boolean dark;
        if ("light".equals(mode)) dark = false;
        else if ("system".equals(mode)) {
            int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            dark = night == Configuration.UI_MODE_NIGHT_YES;
        } else dark = true;
        accent = ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, prefs().getInt("accent", 0)))];
        if (dark) {
            bg = 0xFF0F0F12; card = 0xFF1B1B21; cardSoft = 0xFF26262F;
            text = 0xFFF5F2EA; muted = 0xFFB9B4A8; border = 0x33FFFFFF;
        } else {
            bg = 0xFFF4F2EC; card = 0xFFFFFFFF; cardSoft = 0xFFECE8DD;
            text = 0xFF1C1A16; muted = 0xFF6B665B; border = 0x22000000;
        }
    }

    // ---------- scaffold ----------
    private void render() {
        computePalette();
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        LinearLayout app = new LinearLayout(this);
        app.setOrientation(LinearLayout.VERTICAL);
        app.setBackgroundColor(bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        root.setPadding(pad, dp(20), pad, dp(24));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        app.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        addTopBar();
        if (tab == 0) pageHome();
        else if (tab == 1) pageTheme();
        else if (tab == 2) pageDisplay();
        else if (tab == 3) pageAdvanced();
        else pageHelp();

        app.addView(bottomNav());
        setContentView(app);
    }

    private void addTopBar() {
        LinearLayout bar = row();
        LinearLayout titles = col();
        titles.addView(tv("Rock Customizer", ts(26), text, true));
        titles.addView(tv(Build.MANUFACTURER + " " + Build.MODEL + " • " + skinLabel(), ts(13), muted, false));
        bar.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView pill = chip("v2.0.0 • Free", accent);
        bar.addView(pill);
        root.addView(bar, wrap());
        spacer(14);
    }

    private View bottomNav() {
        LinearLayout dockWrap = col();
        dockWrap.setPadding(dp(14), dp(4), dp(14), dp(14));
        dockWrap.setBackgroundColor(bg);
        LinearLayout dock = row();
        dock.setPadding(dp(6), dp(6), dp(6), dp(6));
        dock.setBackground(rounded(card, 999, border));
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int t = i;
            LinearLayout item = col();
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(2), dp(7), dp(2), dp(7));
            if (tab == i) item.setBackground(rounded(cardSoft, 999, accent));
            TextView icon = tv(TAB_ICONS[i], ts(17), tab == i ? accent : muted, true);
            icon.setGravity(Gravity.CENTER);
            TextView label = tv(TAB_NAMES[i], ts(11), tab == i ? text : muted, true);
            label.setGravity(Gravity.CENTER);
            item.addView(icon); item.addView(label);
            item.setOnClickListener(v -> { tab = t; render(); });
            dock.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        dockWrap.addView(dock, wrap());
        return dockWrap;
    }

    // ---------- HOME ----------
    private void pageHome() {
        LinearLayout hero = card(true);
        hero.setBackground(gradientBg(GRADIENTS[prefs().getInt("gradient", 0)][0],
                GRADIENTS[prefs().getInt("gradient", 0)][1], 30));
        hero.addView(tv("Make this phone yours", ts(24), 0xFFFFFFFF, true));
        hero.addView(body("No root needed. Every option here really works, opens the real "
                + "Oppo / realme / OnePlus setting, or honestly says Not supported.", 0xF2FFFFFF));
        hero.addView(btn("Open Theme Store", true, v -> openThemeStore()));
        root.addView(hero, cardParams());

        section("This phone", "Real detection — not a guess");
        infoCard("Brand & skin", supportReport().trim(), "Detected");
        infoCard("Root", rootManagerLabel()
                + "\nRoot is optional. Unrooted phones keep all Home / Theme / Display options.",
                rootManagerLabel().contains("found") ? "Root manager found" : "No root — OK");
        infoCard("Write-settings permission", canWrite()
                        ? "Allowed — font size, time format and battery % can be changed here."
                        : "Not allowed yet — tap below once, allow it, then those options work here.",
                canWrite() ? "Allowed" : "Action needed");
        if (!canWrite()) action("Allow write-settings permission", true, v -> requestWriteSettings());

        section("Quick actions", "One tap, real result");
        action("Wallpaper — choose photo", false, v -> { tab = 1; render(); });
        action("Display — font, battery %, time", false, v -> { tab = 2; render(); });
        action("Copy diagnostics report", false, v -> copyText("Rock Customizer diagnostics", diagnostics()));
        action("Share diagnostics report", false, v -> shareText("Rock Customizer diagnostics", diagnostics()));

        section("Performance & health", "Real values — no fake booster claims");
        infoCard("Battery / RAM / storage", performanceReport(), "Live values");
        action("Battery settings", false, v -> openSettings(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)));
        action("Storage settings", false, v -> openSettings(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)));

        section("LSPosed & release channels", "Manager visibility and update channels");
        infoCard("LSPosed", (isInstalled("org.lsposed.manager") || isInstalled("org.lsposed.manager.debug")
                ? "LSPosed manager detected. Scope is set inside LSPosed manager — this app shows status only."
                : "LSPosed manager not detected. Root + LSPosed phones only; everything else still works."),
                (isInstalled("org.lsposed.manager") || isInstalled("org.lsposed.manager.debug")) ? "Detected" : "Not detected");
        action("Open LSPosed manager", false, v -> {
            if (!launchPackage("org.lsposed.manager") && !launchPackage("org.lsposed.manager.debug"))
                toast("LSPosed manager not found");
        });
        action("Release channels — Stable / Beta / Nightly", false, v -> openUrl("https://github.com/SayanthRock/Rock-ColorOS-Customizer/releases"));
        action("Project page (GitHub)", false, v -> openUrl("https://github.com/SayanthRock/Rock-ColorOS-Customizer"));

        section("Easy mode", "Bigger text and simpler reading in this app");
        switchCard("Easy mode", "Bigger letters everywhere in Rock Customizer.",
                easyMode(), checked -> { prefs().edit().putBoolean("easy_mode", checked).apply(); render(); });
    }

    // ---------- THEME ----------
    private void pageTheme() {
        section("Theme Store", "Official Oppo / realme / OnePlus themes, icons, fonts and AOD");
        action("Open Theme Store (com.oplus.themestore)", true, v -> openThemeStore());

        section("Wallpaper from photo", "Pick once, apply to Home, Lock, or both");
        action("Choose photo", true, v -> pickImage());
        infoCard("Selected photo", selectedPhotoLabel(), "Your photo");
        action("Apply photo to Home screen", false, v -> applyPhoto(WallpaperManager.FLAG_SYSTEM));
        action("Apply photo to Lock screen", false, v -> applyPhoto(WallpaperManager.FLAG_LOCK));
        action("Apply photo to Home + Lock", false,
                v -> applyPhoto(WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK));
        action("Open wallpaper settings", false, v -> openSettings(new Intent("android.settings.WALLPAPER_SETTINGS")));
        action("Remove wallpaper (back to default)", false, v -> confirm("Remove wallpaper?",
                "This clears the current wallpaper to the system default.",
                () -> {
                    try { WallpaperManager.getInstance(this).clear(); toast("Wallpaper cleared"); }
                    catch (Exception e) { toast("Could not clear: " + e.getMessage()); }
                }));

        section("Gradient wallpapers", "Made inside the app — no download, free");
        for (int i = 0; i < GRADIENT_NAMES.length; i++) {
            final int g = i;
            LinearLayout c = card(false);
            LinearLayout head = row();
            View swatch = new View(this);
            swatch.setBackground(gradientBg(GRADIENTS[g][0], GRADIENTS[g][1], 16));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(52), dp(52));
            sp.setMargins(0, 0, dp(14), 0);
            head.addView(swatch, sp);
            LinearLayout texts = col();
            texts.addView(tv(GRADIENT_NAMES[g], ts(18), text, true));
            texts.addView(tv(prefs().getInt("gradient", 0) == g ? "Selected gradient" : "Tap a button to apply", ts(13), muted, false));
            head.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
            c.addView(head);
            LinearLayout btns = row();
            btns.addView(smallBtn("Home", v -> applyGradient(g, WallpaperManager.FLAG_SYSTEM)), weight());
            btns.addView(smallBtn("Lock", v -> applyGradient(g, WallpaperManager.FLAG_LOCK)), weight());
            btns.addView(smallBtn("Both", v -> applyGradient(g, WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK)), weight());
            c.addView(btns);
            root.addView(c, cardParams());
        }

        section("App look — accent & mode", "Changes Rock Customizer itself, instantly");
        LinearLayout accentRow = row();
        for (int i = 0; i < ACCENTS.length; i++) {
            final int a = i;
            TextView dot = tv(prefs().getInt("accent", 0) == a ? "✓" : "", 16, 0xFF111111, true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(rounded(ACCENTS[a], 999, border));
            dot.setContentDescription(ACCENT_NAMES[a]);
            dot.setOnClickListener(v -> { prefs().edit().putInt("accent", a).apply(); toast(ACCENT_NAMES[a]); render(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(46), dp(46));
            p.setMargins(dp(3), dp(3), dp(3), dp(3));
            accentRow.addView(dot, p);
        }
        root.addView(accentRow, wrap()); spacer(8);
        LinearLayout modeRow = row();
        modeRow.addView(smallBtn("Dark", v -> setMode("dark")), weight());
        modeRow.addView(smallBtn("Light", v -> setMode("light")), weight());
        modeRow.addView(smallBtn("System", v -> setMode("system")), weight());
        root.addView(modeRow, wrap()); spacer(8);
        infoCard("System dark mode & accent", "Whole-phone dark mode and system accent colour belong to "
                + "ColorOS / realme UI / OxygenOS. This app opens the real display settings; it does not fake it.",
                "Opens real setting");
        action("Open display settings (system dark / accent)", false,
                v -> openSettings(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));

        section("Icons & launcher", "Real launcher detection");
        infoCard("Default launcher", defaultLauncherLabel()
                + "\nIcon packs are applied inside your launcher or Theme Store — Android does not let "
                + "another app silently change home-screen icons without root.", "Detected");
        action("Open home / launcher settings", false, v -> openSettings(new Intent(Settings.ACTION_HOME_SETTINGS)));
        action("Open default launcher", false, v -> openDefaultLauncher());
        action("Icon packs in Theme Store", false, v -> openThemeStore());

        section("Theme package inspection", "Pick a .theme / .zip — entries and themeInfo.xml are really read");
        action("Inspect .theme package", true, v -> pickThemePackage());
        infoCard("Last inspection", prefs().getString("theme_inspect", "No package inspected yet."), "Real read");

        section("Theme module ZIP (Magisk / KernelSU / APatch)", "Systemless foundation — flash in your root manager, reboot, rollback by disabling module");
        action("Export module ZIP", true, v -> exportModuleZip());
        infoCard("Module contents", "module.prop, customize.sh, post-fs-data.sh, service.sh, uninstall.sh, README.\n"
                + "No direct /system, /vendor, /product or /system_ext writes. Overlay targets: android, com.android.systemui, com.android.settings — needs testing on your exact ROM.", "Systemless");

        section("Sounds", "Real ringtone / notification / alarm picker");
        action("Set ringtone", false, v -> pickSound(RingtoneManager.TYPE_RINGTONE));
        action("Set notification sound", false, v -> pickSound(RingtoneManager.TYPE_NOTIFICATION));
        action("Set alarm sound", false, v -> pickSound(RingtoneManager.TYPE_ALARM));

        section("Not supported without root / brand surface", "Honest labels — no fake toggles");
        infoCard("System font change", "Not supported in-app on unrooted ColorOS/realme UI/OxygenOS. "
                + "Use Theme Store → Fonts, or Display settings. Font SIZE below in Display tab does work.",
                "Not supported");
        action("Fonts in Theme Store", false, v -> openThemeStore());
        infoCard("SystemUI restyle (status bar / QS colours)", "Not supported without a rooted systemless "
                + "overlay module tested on your exact ROM. See Advanced tab for the honest root path.",
                "Needs root module");
        action("Open root options", false, v -> { tab = 3; render(); });
    }

    // ---------- DISPLAY ----------
    private void pageDisplay() {
        if (!canWrite()) {
            infoCard("Permission needed first", "Font size, time format and battery % need Android's "
                    + "“Modify system settings” permission. One tap, allow it, come back.", "Action needed");
            action("Allow write-settings permission", true, v -> requestWriteSettings());
        }

        section("Font size", "Real system font scale — current: " + fontScaleLabel());
        LinearLayout fontRow = row();
        fontRow.addView(smallBtn("Small", v -> setFontScale(0.85f)), weight());
        fontRow.addView(smallBtn("Normal", v -> setFontScale(1.0f)), weight());
        fontRow.addView(smallBtn("Large", v -> setFontScale(1.15f)), weight());
        fontRow.addView(smallBtn("XL", v -> setFontScale(1.30f)), weight());
        root.addView(fontRow, wrap()); spacer(10);

        section("Battery percentage", "Status-bar battery % — read back and verified");
        infoCard("Current value", batteryPercentLabel(), "Read from system");
        LinearLayout battRow = row();
        battRow.addView(smallBtn("Show %", v -> setBatteryPercent(true)), weight());
        battRow.addView(smallBtn("Hide %", v -> setBatteryPercent(false)), weight());
        root.addView(battRow, wrap()); spacer(6);
        action("Open battery settings (brand surface)", false,
                v -> openSettings(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)));

        section("Time format", "12-hour / 24-hour — current: " + timeFormatLabel());
        LinearLayout timeRow = row();
        timeRow.addView(smallBtn("12-hour", v -> setTimeFormat("12")), weight());
        timeRow.addView(smallBtn("24-hour", v -> setTimeFormat("24")), weight());
        root.addView(timeRow, wrap()); spacer(6);
        action("Open date & time settings", false, v -> openSettings(new Intent(Settings.ACTION_DATE_SETTINGS)));

        section("Lock screen & AOD", "Owned by ColorOS / realme UI / OxygenOS — opens the real surface");
        action("Lock screen settings", true, v -> openFirstAvailable(
                new Intent("android.settings.LOCK_SCREEN_SETTINGS"),
                new Intent(Settings.ACTION_SECURITY_SETTINGS)));
        action("Always-On Display (in display settings)", false,
                v -> openSettings(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
        action("AOD / lock styles in Theme Store", false, v -> openThemeStore());
        infoCard("Lock shortcuts", "Camera / flashlight lock-screen shortcuts are set in the brand lock-screen "
                + "settings above. No app can change them silently without root — so we open the real page.",
                "Opens real setting");

        section("More display", "Real Android surfaces");
        action("Display settings (refresh rate, eye comfort)", false,
                v -> openSettings(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
        action("Accessibility (bigger display size)", false,
                v -> openSettings(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        infoCard("Display density (DPI)", "Current density: " + getResources().getDisplayMetrics().densityDpi
                + " dpi. Changing DPI needs root or ADB — see Advanced tab. Accessibility display size above is the no-root way.",
                "Needs root / ADB");

        section("Brightness", "Real system brightness — current: " + brightnessLabel());
        LinearLayout brightRow = row();
        brightRow.addView(smallBtn("25%", v -> setBrightness(64)), weight());
        brightRow.addView(smallBtn("50%", v -> setBrightness(128)), weight());
        brightRow.addView(smallBtn("75%", v -> setBrightness(191)), weight());
        brightRow.addView(smallBtn("100%", v -> setBrightness(255)), weight());
        root.addView(brightRow, wrap()); spacer(6);
        action("Auto brightness ON", false, v -> setAutoBrightness(true));
        action("Auto brightness OFF", false, v -> setAutoBrightness(false));

        section("Screen timeout", "Current: " + timeoutLabel());
        LinearLayout timeoutRow = row();
        timeoutRow.addView(smallBtn("30 sec", v -> setTimeout(30000)), weight());
        timeoutRow.addView(smallBtn("1 min", v -> setTimeout(60000)), weight());
        timeoutRow.addView(smallBtn("2 min", v -> setTimeout(120000)), weight());
        timeoutRow.addView(smallBtn("5 min", v -> setTimeout(300000)), weight());
        root.addView(timeoutRow, wrap()); spacer(10);

        section("Auto-rotate & touch vibration", "Real system switches, read back from phone");
        switchCard("Auto-rotate", "Rotate screen when phone turns.",
                Settings.System.getInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1,
                checked -> setSystemInt(Settings.System.ACCELEROMETER_ROTATION, checked ? 1 : 0, "Auto-rotate"));
        switchCard("Touch vibration", "Vibrate on tap (haptic feedback).",
                Settings.System.getInt(getContentResolver(), Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1,
                checked -> setSystemInt(Settings.System.HAPTIC_FEEDBACK_ENABLED, checked ? 1 : 0, "Touch vibration"));
    }

    // ---------- ROOT ----------
    private void pageAdvanced() {
        section("Backup & restore my choices", "Accent, mode, gradient, easy mode, font, time, battery %");
        action("Export choices to a file", true, v -> exportChoices());
        action("Import choices from a file", false, v -> importChoices());
        action("Copy choices (JSON)", false, v -> copyText("Rock Customizer choices", choicesJson().toString()));
        infoCard("What is saved", choicesJson().toString(), "Your choices");

        section("Diagnostics", "For support — device, packages, real setting values");
        action("Copy diagnostics report", true, v -> copyText("Rock Customizer diagnostics", diagnostics()));
        action("Share diagnostics report", false, v -> shareText("Rock Customizer diagnostics", diagnostics()));
        infoCard("Report preview", diagnostics(), "Live values");

        section("Rollback", "Undo safely, step by step");
        action("Reset my app choices", false, v -> confirm("Reset app choices?",
                "Accent, mode, gradient and easy mode go back to defaults. Wallpaper and system settings stay.",
                () -> { prefs().edit().clear().apply(); toast("Choices reset"); render(); }));
        action("Reset font size + time format", false, v -> { setFontScale(1.0f); setTimeFormat("12"); });
        infoCard("Module rollback (rooted)", "1) Magisk/KernelSU/APatch → Modules → disable ColorOS Themes Rock.\n"
                + "2) Reboot. 3) If still wrong, remove the module and reboot again.\n"
                + "4) Before a big OTA, always disable the module first.\n"
                + "This app never writes directly to /system, /vendor, /product or /system_ext.",
                "Guidance");

        section("Root permission", rootManagerLabel() + " — Allow അമർത്തിയാൽ root manager ചോദിക്കും");
        action("Root permission allow ചെയ്യൂ (su id)", true, v -> runRoot("id", "Root check"));
        action("Check root again", false, v -> runRoot("id", "Root check"));
        action("Overlay list (root)", false, v -> runRoot("cmd overlay list", "Overlays"));
        action("Grant write-settings via root", false, v -> runRoot(
                "appops set " + getPackageName() + " WRITE_SETTINGS allow", "Grant"));
        LinearLayout dpiRow = row();
        dpiRow.addView(smallBtn("DPI 360", v -> confirmDensity(360)), weight());
        dpiRow.addView(smallBtn("DPI 420", v -> confirmDensity(420)), weight());
        dpiRow.addView(smallBtn("DPI reset", v -> runRoot("wm density reset", "Density reset")), weight());
        root.addView(dpiRow, wrap()); spacer(10);
        section("Root extras", "Every button runs a real root command and shows output");
        LinearLayout animRow = row();
        animRow.addView(smallBtn("Anim 0.5x", v -> runRoot(animCmd("0.5"), "Animation 0.5x")), weight());
        animRow.addView(smallBtn("Anim 1x", v -> runRoot(animCmd("1"), "Animation 1x")), weight());
        animRow.addView(smallBtn("Anim OFF", v -> runRoot(animCmd("0"), "Animation off")), weight());
        root.addView(animRow, wrap()); spacer(6);
        LinearLayout nightRow = row();
        nightRow.addView(smallBtn("Night ON", v -> runRoot("cmd uimode night yes", "Night mode on")), weight());
        nightRow.addView(smallBtn("Night OFF", v -> runRoot("cmd uimode night no", "Night mode off")), weight());
        nightRow.addView(smallBtn("Night auto", v -> runRoot("cmd uimode night auto", "Night mode auto")), weight());
        root.addView(nightRow, wrap()); spacer(6);
        action("Hide status icons: battery+clock (root)", false, v -> confirm("Hide battery+clock icons?",
                "Status bar battery and clock icons hide. Restore button brings them back.",
                () -> runRoot("settings put secure icon_blacklist battery,clock", "Icons hidden")));
        action("Restore status icons (root)", false, v -> runRoot("settings put secure icon_blacklist ''", "Icons restored"));
        action("Restart SystemUI (root)", false, v -> confirm("Restart SystemUI?",
                "Status bar / quick settings restart. Screen may blink for a few seconds.",
                () -> runRoot("killall com.android.systemui", "SystemUI restart")));
        action("Reboot phone (root)", false, v -> confirm("Reboot now?", "Phone will restart immediately.",
                () -> runRoot("reboot", "Reboot")));
        action("Open Magisk / KernelSU / APatch", false, v -> openRootManager());
        action("Open LSPosed manager", false, v -> {
            if (!launchPackage("org.lsposed.manager") && !launchPackage("org.lsposed.manager.debug"))
                toast("LSPosed manager not found — rooted LSPosed phones only");
        });

        section("Root control — എല്ലാം root വെച്ച്", "Custom command + one-tap root control of every option");
        EditText cmdInput = new EditText(this);
        cmdInput.setHint("Root command, e.g. settings get global window_animation_scale");
        cmdInput.setTextColor(text);
        cmdInput.setHintTextColor(muted);
        cmdInput.setBackground(rounded(cardSoft, 18, border));
        cmdInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        cmdInput.setMinHeight(dp(56));
        root.addView(cmdInput, cardParams());
        action("Run root command", true, v -> {
            String cmd = cmdInput.getText().toString().trim();
            if (cmd.isEmpty()) { toast("Command type ചെയ്യൂ"); return; }
            confirm("Run as root?", cmd, () -> runRoot(cmd, "Root command"));
        });
        action("Root: grant all app permissions", false, v -> runRoot(
                "appops set " + getPackageName() + " WRITE_SETTINGS allow; pm grant " + getPackageName() + " android.permission.POST_NOTIFICATIONS; echo done",
                "Grant permissions"));
        action("Root: font Large + battery % + 24h", false, v -> runRoot(
                "settings put system font_scale 1.15; settings put system battery_percentage 1; settings put system status_bar_show_battery_percent 1; settings put system time_12_24 24; echo done",
                "Root display set"));
        action("Root: reset font/battery/time/animation/density", false, v -> confirm("Reset all via root?",
                "Font normal, battery % on, 12-hour, animation 1x, density reset.",
                () -> runRoot("settings put system font_scale 1.0; settings put system battery_percentage 1; settings put system time_12_24 12; "
                        + animCmd("1") + "; wm density reset; settings put secure icon_blacklist ''; echo done", "Root reset all")));

        section("Shizuku / ADB (no root)", "Honest path — commands you run yourself, free");
        infoCard("Shizuku", isInstalled("moe.shizuku.privileged.api")
                        ? "Shizuku app detected. Open it and start the service (wireless debugging), then use ADB-style commands below."
                        : "Shizuku not detected. It is optional: install Shizuku free, start it via wireless debugging, "
                        + "or use a computer with ADB. This app does not pretend Shizuku is connected when it is not.",
                isInstalled("moe.shizuku.privileged.api") ? "Detected" : "Not detected");
        if (isInstalled("moe.shizuku.privileged.api"))
            action("Open Shizuku", false, v -> launchPackage("moe.shizuku.privileged.api"));
        action("Copy ADB: set density 420", false, v -> copyText("ADB density", "adb shell wm density 420"));
        action("Copy ADB: reset density", false, v -> copyText("ADB density reset", "adb shell wm density reset"));
        action("Copy ADB: overlay list", false, v -> copyText("ADB overlays", "adb shell cmd overlay list"));
        action("Copy ADB: grant write-settings", false, v -> copyText("ADB grant",
                "adb shell appops set " + getPackageName() + " WRITE_SETTINGS allow"));
    }

    // ---------- HELP ----------
    private void pageHelp() {
        section("Help — സഹായം", "Simple steps • എളുപ്പ വഴികൾ");
        infoCard("Root വേണോ? Do I need root?", "വേണ്ട. Wallpaper, gradient, font size, battery %, time format, "
                + "Theme Store — എല്ലാം root ഇല്ലാതെ പ്രവർത്തിക്കും. Root ഉണ്ടെങ്കിൽ Root tab-ൽ extra options കിട്ടും.",
                "No root needed");
        infoCard("Phone test — ഇങ്ങനെ പരീക്ഷിക്കൂ", "1) Theme → gradient → Both അമർത്തൂ, home+lock മാറിയോ നോക്കൂ.\n"
                + "2) Display → permission allow ചെയ്യൂ → font Large, battery Show %, 24-hour പരീക്ഷിക്കൂ.\n"
                + "3) Theme Store തുറക്കുന്നുണ്ടോ നോക്കൂ.\n"
                + "4) Root → Export choices, പിന്നെ Import ചെയ്ത് തിരിച്ചു വരുന്നുണ്ടോ നോക്കൂ.\n"
                + "5) എന്തെങ്കിലും work ചെയ്തില്ലെങ്കിൽ diagnostics copy ചെയ്ത് അയക്കൂ.",
                "Checklist");
        infoCard("What this app cannot do", "System font, SystemUI colours and silent icon-pack changes are "
                + "blocked by Android/OEM without root. Those buttons open Theme Store or the real setting — "
                + "they are labelled Not supported / Needs root, never faked.", "Honest limits");
        action("Copy diagnostics report", true, v -> copyText("Rock Customizer diagnostics", diagnostics()));
        action("Open Android settings", false, v -> openSettings(new Intent(Settings.ACTION_SETTINGS)));
        action("App info / permissions", false, v -> openSettings(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }

    // ---------- real actions ----------
    private boolean canWrite() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(this);
    }

    private void requestWriteSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
            toast("Allow “Modify system settings”, then come back");
        } catch (ActivityNotFoundException e) {
            openSettings(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private boolean requireWrite() {
        if (canWrite()) return true;
        toast("First allow write-settings permission");
        requestWriteSettings();
        return false;
    }

    private String fontScaleLabel() {
        float f = Settings.System.getFloat(getContentResolver(), Settings.System.FONT_SCALE, 1.0f);
        return String.format(Locale.US, "%.2f×", f);
    }

    private void setFontScale(float value) {
        if (!requireWrite()) return;
        boolean ok = Settings.System.putFloat(getContentResolver(), Settings.System.FONT_SCALE, value);
        prefs().edit().putFloat("font_scale", value).apply();
        toast(ok ? "Font size set to " + value + "×" : "Phone refused font size change");
        render();
    }

    private String batteryPercentLabel() {
        int a = Settings.System.getInt(getContentResolver(), "battery_percentage", -1);
        int b = Settings.System.getInt(getContentResolver(), "status_bar_show_battery_percent", -1);
        return "battery_percentage=" + a + ", status_bar_show_battery_percent=" + b
                + "\n(-1 = key not set on this ROM; brand battery settings are the fallback)";
    }

    private void setBatteryPercent(boolean show) {
        if (!requireWrite()) return;
        int v = show ? 1 : 0;
        boolean ok1 = Settings.System.putInt(getContentResolver(), "battery_percentage", v);
        boolean ok2 = Settings.System.putInt(getContentResolver(), "status_bar_show_battery_percent", v);
        prefs().edit().putBoolean("battery_percent", show).apply();
        int readBack = Settings.System.getInt(getContentResolver(), "battery_percentage", -1);
        if ((ok1 || ok2) && readBack == v) toast(show ? "Battery % shown" : "Battery % hidden");
        else toast("This ROM ignored the key — use battery settings below");
        render();
    }

    private String timeFormatLabel() {
        String v = Settings.System.getString(getContentResolver(), Settings.System.TIME_12_24);
        return v == null ? "system default" : v + "-hour";
    }

    private void setTimeFormat(String value) {
        if (!requireWrite()) return;
        boolean ok = Settings.System.putString(getContentResolver(), Settings.System.TIME_12_24, value);
        prefs().edit().putString("time_format", value).apply();
        toast(ok ? "Time format: " + value + "-hour" : "Phone refused time format change");
        render();
    }

    private void pickImage() {
        try { Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("image/*");
            pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(pick, REQ_PICK_IMAGE); }
        catch (ActivityNotFoundException e) { toast("No image picker found"); }
    }

    private void applyPhoto(int flags) {
        String uriText = prefs().getString("photo_uri", null);
        if (uriText == null) { toast("First choose a photo"); pickImage(); return; }
        new Thread(() -> {
            String result;
            try (InputStream in = getContentResolver().openInputStream(Uri.parse(uriText))) {
                Bitmap bmp = BitmapFactory.decodeStream(in);
                if (bmp == null) throw new IllegalStateException("photo cannot be read");
                WallpaperManager.getInstance(this).setBitmap(bmp, null, true, flags);
                bmp.recycle();
                result = "Photo wallpaper applied";
            } catch (Exception e) { result = "Wallpaper failed: " + e.getMessage(); }
            final String msg = result;
            runOnUiThread(() -> { toast(msg); render(); });
        }).start();
    }

    private String selectedPhotoLabel() {
        String uriText = prefs().getString("photo_uri", null);
        return uriText == null ? "No photo selected yet — tap Choose photo" : "Photo selected. Tap Home / Lock / Both to apply.";
    }

    private void applyGradient(int g, int flags) {
        prefs().edit().putInt("gradient", g).apply();
        new Thread(() -> {
            String result;
            try {
                Bitmap bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                Paint paint = new Paint();
                paint.setShader(new LinearGradient(0, 0, 1080, 1920,
                        GRADIENTS[g][0], GRADIENTS[g][1], Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, 1080, 1920, paint);
                WallpaperManager.getInstance(this).setBitmap(bmp, null, true, flags);
                bmp.recycle();
                result = GRADIENT_NAMES[g] + " wallpaper applied";
            } catch (Exception e) {
                result = "Gradient failed: " + e.getMessage();
            }
            final String msg = result;
            runOnUiThread(() -> { toast(msg); render(); });
        }).start();
    }

    private void setMode(String mode) {
        prefs().edit().putString("ui_mode", mode).apply();
        toast("App mode: " + mode);
        render();
    }

    private void openThemeStore() {
        if (launchPackage("com.oplus.themestore")) return;
        toast("Theme Store app not found on this phone — opening display settings");
        openSettings(new Intent(Settings.ACTION_DISPLAY_SETTINGS));
    }

    private boolean launchPackage(String pkg) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent == null) return false;
        try { startActivity(intent); return true; }
        catch (ActivityNotFoundException e) { return false; }
    }

    private boolean isInstalled(String pkg) {
        try { getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    private String defaultLauncherLabel() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        if (info == null || info.activityInfo == null) return "Not detected";
        return info.activityInfo.packageName;
    }

    private void openDefaultLauncher() {
        String pkg = defaultLauncherLabel();
        if (!launchPackage(pkg)) {
            toast("Launcher has no openable screen — opening home settings");
            openSettings(new Intent(Settings.ACTION_HOME_SETTINGS));
        }
    }

    private void confirmDensity(int dpi) {
        confirm("Set density to " + dpi + " dpi (root)?",
                "Screen size will change immediately. Reset anytime with DPI reset or: adb shell wm density reset",
                () -> runRoot("wm density " + dpi, "Density " + dpi));
    }

    private void runRoot(String command, String title) {
        toast("Asking root manager…");
        new Thread(() -> {
            String out;
            try {
                Process p = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line).append('\n');
                }
                int code = p.waitFor();
                out = "exit=" + code + "\n" + (sb.length() == 0 ? "(no output — command ran)" : sb.toString().trim());
                if (code != 0 && sb.length() == 0) out += "\nRoot may be denied or not installed. Unrooted options still work.";
            } catch (Exception e) {
                out = "Root not available: " + e.getMessage()
                        + "\nThis is normal on unrooted phones. Use the Shizuku / ADB commands below.";
            }
            final String msg = out;
            runOnUiThread(() -> new AlertDialog.Builder(this)
                    .setTitle(title).setMessage(msg)
                    .setPositiveButton("Copy", (d, w) -> copyText(title, msg))
                    .setNegativeButton("Close", null).show());
        }).start();
    }

    // ---------- backup / restore ----------
    private JSONObject choicesJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("app", "rock-customizer");
            o.put("version", 1);
            o.put("accent", prefs().getInt("accent", 0));
            o.put("ui_mode", prefs().getString("ui_mode", "dark"));
            o.put("gradient", prefs().getInt("gradient", 0));
            o.put("easy_mode", easyMode());
            o.put("font_scale", (double) prefs().getFloat("font_scale", 1.0f));
            o.put("time_format", prefs().getString("time_format", "12"));
            o.put("battery_percent", prefs().getBoolean("battery_percent", true));
        } catch (Exception ignored) { }
        return o;
    }

    private void applyChoices(JSONObject o) {
        prefs().edit()
                .putInt("accent", o.optInt("accent", 0))
                .putString("ui_mode", o.optString("ui_mode", "dark"))
                .putInt("gradient", o.optInt("gradient", 0))
                .putBoolean("easy_mode", o.optBoolean("easy_mode", false))
                .apply();
        if (canWrite()) {
            Settings.System.putFloat(getContentResolver(), Settings.System.FONT_SCALE,
                    (float) o.optDouble("font_scale", 1.0));
            Settings.System.putString(getContentResolver(), Settings.System.TIME_12_24,
                    o.optString("time_format", "12"));
            int v = o.optBoolean("battery_percent", true) ? 1 : 0;
            Settings.System.putInt(getContentResolver(), "battery_percentage", v);
            Settings.System.putInt(getContentResolver(), "status_bar_show_battery_percent", v);
        }
        toast(canWrite() ? "Choices restored" : "App choices restored; allow write-settings for font/time/battery");
        render();
    }

    private void exportChoices() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "rock-customizer-choices.json");
        try { startActivityForResult(intent, REQ_EXPORT); }
        catch (ActivityNotFoundException e) { copyText("Rock Customizer choices", choicesJson().toString()); }
    }

    private void importChoices() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try { startActivityForResult(intent, REQ_IMPORT); }
        catch (ActivityNotFoundException e) { toast("No file picker found"); }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_PICK_IMAGE) {
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (SecurityException ignored) { }
            prefs().edit().putString("photo_uri", uri.toString()).apply();
            toast("Photo selected — now tap Home / Lock / Both");
            render();
        } else if (requestCode == REQ_THEME) {
            inspectThemePackage(uri);
        } else if (requestCode == REQ_MODULE) {
            writeModuleZip(uri);
        } else if (requestCode == REQ_SOUND) {
            Uri picked = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            int type = prefs().getInt("sound_type", RingtoneManager.TYPE_RINGTONE);
            if (picked != null && canWrite()) {
                RingtoneManager.setActualDefaultRingtoneUri(this, type, picked);
                toast("Sound set");
            } else toast(canWrite() ? "No sound picked" : "Allow write-settings permission first");
            render();
        } else if (requestCode == REQ_EXPORT) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("no output stream");
                out.write(choicesJson().toString(2).getBytes(StandardCharsets.UTF_8));
                toast("Choices exported");
            } catch (Exception e) { toast("Export failed: " + e.getMessage()); }
        } else if (requestCode == REQ_IMPORT) {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IllegalStateException("no input stream");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                }
                applyChoices(new JSONObject(sb.toString()));
            } catch (Exception e) { toast("Import failed: not a Rock Customizer choices file"); }
        }
    }

    private String diagnostics() {
        StringBuilder b = new StringBuilder();
        b.append("Rock ColorOS Customizer v2.0.0 diagnostics\n");
        b.append(supportReport());
        b.append("Package: ").append(getPackageName()).append('\n');
        b.append("Density dpi: ").append(getResources().getDisplayMetrics().densityDpi).append('\n');
        b.append("Write-settings allowed: ").append(canWrite()).append('\n');
        b.append("Font scale: ").append(fontScaleLabel()).append('\n');
        b.append("Time format: ").append(timeFormatLabel()).append('\n');
        b.append("Battery % keys: ").append(batteryPercentLabel().replace('\n', ' ')).append('\n');
        b.append("Default launcher: ").append(defaultLauncherLabel()).append('\n');
        b.append("Theme Store installed: ").append(isInstalled("com.oplus.themestore")).append('\n');
        b.append("Shizuku installed: ").append(isInstalled("moe.shizuku.privileged.api")).append('\n');
                b.append("Choices: ").append(choicesJson()).append('\n');
        return b.toString();
    }



    // ---------- README options: inspection, module, sounds, health ----------
    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (ActivityNotFoundException e) { copyText("Link", url); }
    }

    private String performanceReport() {
        StringBuilder b = new StringBuilder();
        try {
            Intent battery = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
                b.append("Battery: ").append(level < 0 ? "unknown" : (level * 100 / Math.max(1, scale)) + "%");
                if (temp > 0) b.append(" • ").append(temp / 10f).append("°C");
                b.append("\n");
            }
        } catch (Exception ignored) { }
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            b.append("RAM free: ").append(mi.availMem / (1024 * 1024)).append(" MB / ")
                    .append(mi.totalMem / (1024 * 1024)).append(" MB\n");
        } catch (Exception ignored) { }
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            b.append("Storage free: ").append(fs.getAvailableBytes() / (1024 * 1024 * 1024)).append(" GB / ")
                    .append(fs.getTotalBytes() / (1024 * 1024 * 1024)).append(" GB");
        } catch (Exception ignored) { }
        return b.toString();
    }

    private void pickThemePackage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try { startActivityForResult(intent, REQ_THEME); }
        catch (ActivityNotFoundException e) { toast("No file picker found"); }
    }

    private void inspectThemePackage(Uri uri) {
        new Thread(() -> {
            StringBuilder report = new StringBuilder();
            int count = 0; String themeInfo = "";
            try (InputStream in = getContentResolver().openInputStream(uri);
                 ZipInputStream zip = new ZipInputStream(in)) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    count++;
                    if (count <= 40) report.append(entry.getName()).append("\n");
                    if (entry.getName().endsWith("themeInfo.xml") && themeInfo.isEmpty()) {
                        byte[] buf = new byte[8192]; int n = zip.read(buf);
                        if (n > 0) themeInfo = new String(buf, 0, n, StandardCharsets.UTF_8);
                    }
                    zip.closeEntry();
                }
                report.insert(0, "Entries: " + count + "\n");
                if (!themeInfo.isEmpty()) report.append("\nthemeInfo.xml:\n").append(themeInfo);
                else report.append("\nNo themeInfo.xml found in this package.");
            } catch (Exception e) {
                report.append("Inspection failed: ").append(e.getMessage());
            }
            final String msg = report.toString();
            prefs().edit().putString("theme_inspect", msg).apply();
            runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Theme package inspection")
                    .setMessage(msg).setPositiveButton("Copy", (d, w) -> copyText("Theme inspection", msg))
                    .setNegativeButton("Close", null).show());
        }).start();
    }

    private void exportModuleZip() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, "Rock-ColorOS-Customizer-module.zip");
        try { startActivityForResult(intent, REQ_MODULE); }
        catch (ActivityNotFoundException e) { toast("No file picker found"); }
    }

    private void writeModuleZip(Uri uri) {
        new Thread(() -> {
            String result;
            try (OutputStream out = getContentResolver().openOutputStream(uri);
                 ZipOutputStream zip = new ZipOutputStream(out)) {
                writeZip(zip, "module.prop", "id=rock_coloros_customizer\nname=Rock ColorOS Customizer\nversion=v2.0.0\nversionCode=2\nauthor=Sayanth Rock\ndescription=Systemless ColorOS customization foundation. No direct system partition writes.\n");
                writeZip(zip, "customize.sh", "#!/system/bin/sh\nui_print \"- Rock ColorOS Customizer\"\nui_print \"- Systemless only. Disable module + reboot to rollback.\"\n");
                writeZip(zip, "post-fs-data.sh", "#!/system/bin/sh\n# Systemless foundation: no direct /system writes.\n");
                writeZip(zip, "service.sh", "#!/system/bin/sh\n# Late-start service for tested overlay work.\n");
                writeZip(zip, "uninstall.sh", "#!/system/bin/sh\n# Rollback: module removal restores stock behaviour after reboot.\n");
                writeZip(zip, "README.md", "# Rock ColorOS Customizer module\nFlash in Magisk/KernelSU/APatch, reboot. Rollback: disable/remove module, reboot. Overlay targets android, com.android.systemui, com.android.settings need testing on your exact ROM.\n");
                result = "Module ZIP exported — flash in Magisk/KernelSU/APatch";
            } catch (Exception e) { result = "Module export failed: " + e.getMessage(); }
            final String msg = result;
            runOnUiThread(() -> toast(msg));
        }).start();
    }

    private void writeZip(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private void pickSound(int type) {
        if (!requireWrite()) return;
        prefs().edit().putInt("sound_type", type).apply();
        Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose sound");
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                RingtoneManager.getActualDefaultRingtoneUri(this, type));
        try { startActivityForResult(intent, REQ_SOUND); }
        catch (ActivityNotFoundException e) { toast("Sound picker not available"); }
    }

    // ---------- device / root helpers ----------
    private String supportReport() {
        return "Brand: " + Build.MANUFACTURER + "\nModel: " + Build.MODEL
                + "\nAndroid: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
                + "\nSkin: " + skinLabel()
                + "\nFingerprint: " + Build.FINGERPRINT + "\n";
    }


    private String systemProperty(String key) {
        try {
            Class<?> c = Class.forName("android.os.SystemProperties");
            Object v = c.getMethod("get", String.class, String.class).invoke(null, key, "");
            return v == null ? "" : v.toString();
        } catch (Exception e) { return ""; }
    }

    private String skinLabel() {
        String brand = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(Locale.US);
        String oplus = systemProperty("ro.build.version.oplusrom");
        String realme = systemProperty("ro.build.version.realmeui");
        String oxygen = systemProperty("ro.oxygen.version");
        if (!realme.isEmpty() || brand.contains("realme")) return "realme UI " + realme + " • Android " + Build.VERSION.RELEASE;
        if (!oxygen.isEmpty() || brand.contains("oneplus")) return "OxygenOS " + oxygen + " • Android " + Build.VERSION.RELEASE;
        if (!oplus.isEmpty() || brand.contains("oppo") || brand.contains("oplus")) return "ColorOS " + oplus + " • Android " + Build.VERSION.RELEASE;
        return "Android " + Build.VERSION.RELEASE + " (all phones supported)";
    }

    private String rootManagerLabel() {
        if (isInstalled("com.topjohnwu.magisk")) return "Magisk found";
        if (isInstalled("me.weishu.kernelsu")) return "KernelSU found";
        if (isInstalled("me.bmax.apatch")) return "APatch found";
        return "No root manager detected";
    }

    private void openRootManager() {
        if (launchPackage("com.topjohnwu.magisk")) return;
        if (launchPackage("me.weishu.kernelsu")) return;
        if (launchPackage("me.bmax.apatch")) return;
        toast("No root manager found on this phone");
    }

    private String animCmd(String scale) {
        return "settings put global window_animation_scale " + scale
                + "; settings put global transition_animation_scale " + scale
                + "; settings put global animator_duration_scale " + scale
                + "; settings get global window_animation_scale";
    }

    private String brightnessLabel() {
        int mode = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
        int value = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, -1);
        return (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC ? "Auto, " : "Manual, ")
                + (value < 0 ? "unknown" : Math.round(value * 100f / 255f) + "%");
    }

    private void setBrightness(int value) {
        if (!requireWrite()) return;
        Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        boolean ok = Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, value);
        toast(ok ? "Brightness " + Math.round(value * 100f / 255f) + "%" : "Phone refused brightness");
        render();
    }

    private void setAutoBrightness(boolean auto) {
        if (!requireWrite()) return;
        boolean ok = Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                auto ? Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                        : Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        toast(ok ? "Auto brightness " + (auto ? "ON" : "OFF") : "Phone refused auto brightness");
        render();
    }

    private String timeoutLabel() {
        int ms = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, -1);
        return ms < 0 ? "unknown" : (ms / 1000) + " seconds";
    }

    private void setTimeout(int ms) {
        if (!requireWrite()) return;
        boolean ok = Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, ms);
        toast(ok ? "Screen timeout " + (ms / 1000) + " sec" : "Phone refused timeout");
        render();
    }

    private void setSystemInt(String key, int value, String label) {
        if (!requireWrite()) { render(); return; }
        boolean ok = Settings.System.putInt(getContentResolver(), key, value);
        int readBack = Settings.System.getInt(getContentResolver(), key, -1);
        toast(ok && readBack == value ? label + (value == 1 ? " ON" : " OFF") : "Phone refused " + label);
        render();
    }

    // ---------- small UI helpers ----------
    private LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private LinearLayout.LayoutParams wrap() { return new LinearLayout.LayoutParams(-1, -2); }
    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(3), dp(4), dp(3), dp(4));
        return p;
    }
    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams p = wrap();
        p.setMargins(0, 0, 0, dp(14));
        return p;
    }
    private void spacer(int h) {
        View v = new View(this);
        root.addView(v, new LinearLayout.LayoutParams(-1, dp(h)));
    }
    private TextView tv(String s, float sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        v.setIncludeFontPadding(true);
        return v;
    }
    private TextView body(String s, int color) {
        TextView v = tv(s, ts(15), color, false);
        v.setLineSpacing(0, 1.12f);
        v.setPadding(0, dp(8), 0, dp(4));
        return v;
    }
    private TextView chip(String s, int color) {
        TextView v = tv(s, ts(12), 0xFF141414, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(12), dp(6), dp(12), dp(6));
        v.setBackground(rounded(color, 999, color));
        return v;
    }
    private LinearLayout card(boolean elevated) {
        LinearLayout c = col();
        c.setPadding(dp(18), dp(18), dp(18), dp(18));
        c.setBackground(rounded(elevated ? cardSoft : card, 28, border));
        c.setElevation(dp(2));
        return c;
    }
    private void section(String title, String sub) {
        TextView t = tv(title, ts(20), text, true);
        t.setPadding(0, dp(16), 0, dp(2));
        root.addView(t, wrap());
        TextView s = tv(sub, ts(13), muted, false);
        s.setPadding(0, 0, 0, dp(12));
        root.addView(s, wrap());
    }
    private void infoCard(String title, String bodyText, String badge) {
        LinearLayout c = card(false);
        LinearLayout head = row();
        head.addView(tv(title, ts(17), text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(chip(badge, accent));
        c.addView(head);
        c.addView(body(bodyText, muted));
        root.addView(c, cardParams());
    }
    private Button btn(String label, boolean primary, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(ts(15));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(52));
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        b.setTextColor(primary ? 0xFF141414 : text);
        b.setBackground(rounded(primary ? accent : cardSoft, 999, primary ? accent : border));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams p = wrap();
        p.setMargins(0, dp(10), 0, 0);
        b.setLayoutParams(p);
        return b;
    }
    private Button smallBtn(String label, View.OnClickListener click) {
        Button b = btn(label, false, click);
        b.setTextSize(ts(14));
        return b;
    }
    private void action(String label, boolean primary, View.OnClickListener click) {
        Button b = btn(label, primary, click);
        LinearLayout.LayoutParams p = wrap();
        p.setMargins(0, dp(3), 0, dp(9));
        root.addView(b, p);
    }
    private void switchCard(String title, String sub, boolean value,
                            java.util.function.Consumer<Boolean> onChange) {
        LinearLayout c = card(false);
        LinearLayout r = row();
        LinearLayout texts = col();
        texts.addView(tv(title, ts(17), text, true));
        texts.addView(tv(sub, ts(13), muted, false));
        r.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(value);
        sw.setOnCheckedChangeListener((button, checked) -> onChange.accept(checked));
        r.addView(sw);
        c.addView(r);
        root.addView(c, cardParams());
    }
    private GradientDrawable rounded(int fill, int radiusDp, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(dp(1), stroke);
        return d;
    }
    private GradientDrawable gradientBg(int start, int end, int radiusDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{start, end});
        d.setCornerRadius(dp(radiusDp));
        return d;
    }
    private void confirm(String title, String message, Runnable yes) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setPositiveButton("Yes, do it", (d, w) -> yes.run())
                .setNegativeButton("Cancel", null).show();
    }
    private void openSettings(Intent intent) {
        try { startActivity(intent); }
        catch (ActivityNotFoundException e) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            catch (ActivityNotFoundException e2) { toast("Settings page not available on this phone"); }
        }
    }
    private void openFirstAvailable(Intent first, Intent fallback) {
        try { startActivity(first); }
        catch (ActivityNotFoundException e) { openSettings(fallback); }
    }
    private void copyText(String label, String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) { cm.setPrimaryClip(ClipData.newPlainText(label, value)); toast("Copied"); }
    }
    private void shareText(String subject, String value) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT, value);
        try { startActivity(Intent.createChooser(intent, subject)); }
        catch (ActivityNotFoundException e) { toast("No share app found"); }
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
