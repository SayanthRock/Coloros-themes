package com.sayanthrock.colorosthemes.lsposed;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Rock ColorOS Customizer v3.0.0 — complete standalone toolkit for
 * OPPO (ColorOS), realme (realme UI), OnePlus (OxygenOS), and all Android 8–17 devices.
 *
 * Works smoothly across three real authorization tiers:
 *   1) Standard (no root, no ADB) — wallpapers, custom gradient studio, sounds, volumes,
 *      brightness, font scale, battery %, 12/24h, timeout, rotate, haptics, theme inspector,
 *      systemless module builder, backup/restore, package scanner, diagnostics & OEM shortcuts.
 *   2) ADB / Shizuku (WRITE_SECURE_SETTINGS, no root) — animations, disable window blurs,
 *      15 individual status bar icon toggles, clock seconds, stay awake, full batch script.
 *   3) Root (Magisk / KernelSU / APatch) — DPI, refresh rate overrides, dark mode command,
 *      overlay explorer, permission auto-grant, SystemUI restart, reboot options, root shell.
 */
public class MainActivity extends Activity {

    private static final int REQ_PICK_IMAGE = 3001;
    private static final int REQ_EXPORT_BACKUP = 3002;
    private static final int REQ_IMPORT_BACKUP = 3003;
    private static final int REQ_INSPECT_THEME = 3004;
    private static final int REQ_EXPORT_MODULE = 3005;
    private static final int REQ_PICK_SOUND = 3006;
    private static final int REQ_EXPORT_ADB = 3007;

    private static final String PREFS = "rock_customizer_v3";
    private static final String REPO_URL = "https://github.com/SayanthRock/Coloros-themes";
    private static final String RELEASES_URL = "https://github.com/SayanthRock/Coloros-themes/releases";

    private static final int[] TAB_ICON_RES = {
            R.drawable.ic_tab_home,
            R.drawable.ic_tab_theme,
            R.drawable.ic_tab_tweaks,
            R.drawable.ic_tab_power,
            R.drawable.ic_tab_help
    };

    private static final int[] CUSTOM_SWATCHES = {
            0xFF0E1117, 0xFF1E293B, 0xFF0F4C81, 0xFF0B2E26,
            0xFF4A1942, 0xFFE2B884, 0xFF62E3A4, 0xFF5C9DFF,
            0xFFFF8C42, 0xFFA78BFA, 0xFFF472B6, 0xFFF8FAFC
    };

    private int currentTab = 0;
    private int insetTop = 0;
    private int insetBottom = 0;

    // Persistent scaffold views (avoids flicker & keeps scroll position)
    private LinearLayout shell;
    private LinearLayout headerWrap;
    private ScrollView scrollView;
    private LinearLayout content;
    private LinearLayout navWrap;
    private UiKit ui;

    // Transient UI state preserved across refreshes
    private boolean expandIcons = false;
    private boolean expandPackages = false;
    private String savedRootCmd = "";
    private String moduleNameDraft = "Rock ColorOS Tweaks";
    private String moduleRefreshDraft = "auto";
    private String moduleAnimDraft = "fast";
    private String moduleBatteryDraft = "balanced";
    private boolean moduleBlurOffDraft = false;
    private Bitmap cachedPreviewBmp = null;
    private String cachedPreviewKey = "";

    private SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }
    private boolean isMl() { return "ml".equals(prefs().getString("language", "en")); }
    private boolean isEasy() { return prefs().getBoolean("easy_mode", false); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            currentTab = savedInstanceState.getInt("tab", 0);
            savedRootCmd = savedInstanceState.getString("root_cmd", "");
        }
        SystemTweaks.saveOriginalSnapshotIfMissing(this);
        buildScaffold();
        render(false);

        // Silent non-blocking probe only if a root binary/manager is present
        if (RootEngine.hasRootBinaryOrManager(this) && !RootEngine.isRootChecked()) {
            if (prefs().getBoolean("auto_probe_root", false)) {
                RootEngine.probeRootAsync(res -> render(true));
            } else if (!prefs().getBoolean("root_intro_shown", false)) {
                prefs().edit().putBoolean("root_intro_shown", true).apply();
                showRootPrompt();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", currentTab);
        outState.putString("root_cmd", savedRootCmd);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (shell != null) render(true);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cachedPreviewBmp != null && !cachedPreviewBmp.isRecycled()) {
            cachedPreviewBmp.recycle();
            cachedPreviewBmp = null;
        }
    }

    private void showRootPrompt() {
        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Root manager detected", "Root മാനേജർ കണ്ടെത്തി"))
                .setMessage(ui.tr(
                        "Grant root access to unlock DPI, systemless overlays, SystemUI restart, and one-tap permission setup. Everything else still works without root.",
                        "DPI, systemless overlays, SystemUI restart, one-tap permission setup തുടങ്ങിയവയ്ക്ക് root allow ചെയ്യൂ. Root ഇല്ലെങ്കിലും ബാക്കി എല്ലാം പ്രവർത്തിക്കും."))
                .setPositiveButton(ui.tr("Allow & verify", "Allow ചെയ്യൂ"), (d, w) -> {
                    prefs().edit().putBoolean("auto_probe_root", true).apply();
                    RootEngine.runAsync("id", "Root check", res -> {
                        if (res.isOk() && res.output.contains("uid=0")) {
                            toast(ui.tr("Root active!", "Root സജീവമാണ്!"));
                        } else {
                            toast(ui.tr("Root not granted — using no-root mode", "Root അനുവദിച്ചില്ല — no-root mode"));
                        }
                        render(true);
                    });
                })
                .setNegativeButton(ui.tr("Not now", "പിന്നീട്"), null)
                .show();
    }

    // ---------- Edge-to-edge scaffold ----------

    private void buildScaffold() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false);
        } else {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }

        shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);

        headerWrap = new LinearLayout(this);
        headerWrap.setOrientation(LinearLayout.VERTICAL);
        shell.addView(headerWrap, new LinearLayout.LayoutParams(-1, -2));

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(content, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1f));

        navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.VERTICAL);
        shell.addView(navWrap, new LinearLayout.LayoutParams(-1, -2));

        shell.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsets.Type.ime());
                insetTop = bars.top;
                insetBottom = Math.max(bars.bottom, ime.bottom);
            } else {
                insetTop = insets.getSystemWindowInsetTop();
                insetBottom = insets.getSystemWindowInsetBottom();
            }
            applyInsets();
            return insets;
        });

        setContentView(shell);
        shell.requestApplyInsets();
    }

    private void applyInsets() {
        if (ui == null) return;
        int padH = ui.dp(16);
        headerWrap.setPadding(padH, insetTop + ui.dp(10), padH, ui.dp(8));
        content.setPadding(padH, ui.dp(4), padH, ui.dp(18));
        navWrap.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), insetBottom + ui.dp(10));
    }

    private void applySystemBarAppearance(UiKit.Palette pal) {
        Window w = getWindow();
        w.getDecorView().setBackgroundColor(pal.bg);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController ctrl = w.getInsetsController();
            if (ctrl != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ctrl.setSystemBarsAppearance(pal.dark ? 0 : mask, mask);
            }
        } else {
            int flags = w.getDecorView().getSystemUiVisibility();
            if (pal.dark) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    private UiKit makeUi() {
        String mode = prefs().getString("ui_mode", "dark");
        int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean sysDark = night == Configuration.UI_MODE_NIGHT_YES;
        int accent = prefs().getInt("accent", 0);
        UiKit.Palette pal = new UiKit.Palette(mode, sysDark, accent);
        return new UiKit(this, pal, isEasy(), isMl());
    }

    private void render(boolean keepScroll) {
        final int prevY = keepScroll ? scrollView.getScrollY() : 0;
        ui = makeUi();
        applySystemBarAppearance(ui.p);
        shell.setBackgroundColor(ui.p.bg);
        headerWrap.setBackgroundColor(ui.p.bg);
        navWrap.setBackgroundColor(ui.p.bg);
        applyInsets();

        renderHeader();
        content.removeAllViews();
        if (currentTab == 0) pageHome();
        else if (currentTab == 1) pageTheme();
        else if (currentTab == 2) pageTweaks();
        else if (currentTab == 3) pagePower();
        else pageHelp();
        renderBottomNav();

        scrollView.post(() -> scrollView.scrollTo(0, keepScroll ? prevY : 0));
    }

    private void switchTab(int target) {
        if (currentTab == target) return;
        currentTab = target;
        render(false);
    }

    private void renderHeader() {
        headerWrap.removeAllViews();
        LinearLayout bar = ui.row();
        LinearLayout titles = ui.col();
        titles.addView(ui.tv("Rock Customizer", ui.ts(22), ui.p.text, true));
        TextView sub = ui.tv(DeviceCompatibility.marketName() + " • " + DeviceCompatibility.skinLabel(),
                ui.ts(11.5f), ui.p.muted, false);
        sub.setPadding(0, ui.dp(3), ui.dp(8), 0);
        titles.addView(sub);
        bar.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));

        String modeLabel = RootEngine.accessBadge(this);
        int modeTint = RootEngine.isRootGrantedCached() ? ui.p.ok
                : (RootEngine.hasWriteSecureSettings(this) ? ui.p.accent : ui.p.muted);
        TextView statusPill = ui.softChip(modeLabel, modeTint);
        statusPill.setOnClickListener(v -> switchTab(3));
        bar.addView(statusPill);
        headerWrap.addView(bar, ui.wrap());
    }

    private void renderBottomNav() {
        navWrap.removeAllViews();
        String[] labels = {
                ui.tr("Home", "ഹോം"),
                ui.tr("Theme", "തീം"),
                ui.tr("Tweaks", "ട്വീക്സ്"),
                ui.tr("Power", "പവർ"),
                ui.tr("Help", "സഹായം")
        };
        LinearLayout dock = ui.row();
        dock.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(6));
        dock.setBackground(ui.rounded(ui.p.navBg, 999, ui.p.border));
        dock.setElevation(ui.dp(6));
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean active = currentTab == i;
            LinearLayout item = ui.col();
            item.setGravity(Gravity.CENTER);
            item.setPadding(ui.dp(4), ui.dp(7), ui.dp(4), ui.dp(7));
            if (active) {
                item.setBackground(ui.rounded(ContrastUtils.withAlpha(ui.p.accent, ui.p.dark ? 0x2E : 0x24),
                        999, ContrastUtils.withAlpha(ui.p.accent, 0x66)));
            }
            item.addView(ui.vectorIcon(TAB_ICON_RES[i], 20, active ? ui.p.accent : ui.p.muted));
            TextView lbl = ui.tv(labels[i], ui.ts(10.5f), active ? ui.p.text : ui.p.muted, active);
            lbl.setPadding(0, ui.dp(3), 0, 0);
            item.addView(lbl);
            item.setOnClickListener(v -> switchTab(idx));
            dock.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        navWrap.addView(dock, ui.wrap());
    }

    // =========================================================================
    // TAB 0 — HOME
    // =========================================================================

    private void pageHome() {
        int g = ContrastUtils.clampInt(prefs().getInt("gradient", 0), 0, WallpaperStudio.PRESET_COLORS.length - 1);
        LinearLayout hero = ui.col();
        hero.setPadding(ui.dp(18), ui.dp(18), ui.dp(18), ui.dp(18));
        hero.setBackground(ui.gradientBox(WallpaperStudio.PRESET_COLORS[g][0],
                WallpaperStudio.PRESET_COLORS[g][1], 24, ui.p.border));

        LinearLayout heroTop = ui.row();
        heroTop.addView(ui.chip(DeviceCompatibility.isOplusFamilyDevice()
                ? ui.tr("OPlus Detected", "OPlus കണ്ടെത്തി") : "Android", 0x33FFFFFF, 0xFFFFFFFF));
        View fill = new View(this);
        heroTop.addView(fill, new LinearLayout.LayoutParams(0, 1, 1f));
        heroTop.addView(ui.chip("v" + BuildConfig.VERSION_NAME.replace("-debug", "") + " • Free", 0x33000000, 0xFFFFFFFF));
        hero.addView(heroTop);

        TextView heroTitle = ui.tv(ui.tr("Your phone, refined.", "നിങ്ങളുടെ ഫോൺ, നിങ്ങളുടെ ശൈലിയിൽ."),
                ui.ts(22), 0xFFFFFFFF, true);
        heroTitle.setPadding(0, ui.dp(14), 0, ui.dp(4));
        hero.addView(heroTitle);
        hero.addView(ui.body(ui.tr(
                "No ads. No fake toggles. Built for ColorOS, realme UI, OxygenOS and every Android device — works non-rooted, unlocked further with ADB/Shizuku or Root.",
                "പരസ്യങ്ങളില്ല. വ്യാജ സ്വിച്ചുകളില്ല. ColorOS, realme UI, OxygenOS എന്നിവയ്ക്ക് വേണ്ടി നിർമ്മിച്ചത് — root ഇല്ലാതെയും root ഉണ്ടെങ്കിലും പ്രവർത്തിക്കും."),
                0xECFFFFFF));

        LinearLayout heroBtns = ui.row();
        heroBtns.setPadding(0, ui.dp(12), 0, 0);
        Button bStore = ui.button(ui.tr("Theme Store", "തീം സ്റ്റോർ"), true, v -> DeviceCompatibility.openThemeStore(this));
        Button bPers = ui.button(ui.tr("Personalizations", "പേഴ്‌സണലൈസേഷൻ"), false, v -> DeviceCompatibility.openPersonalizations(this));
        bPers.setTextColor(0xFFFFFFFF);
        bPers.setBackground(ui.rippleBg(0x38000000, 14, 0x55FFFFFF));
        heroBtns.addView(bStore, ui.weight(3));
        heroBtns.addView(bPers, ui.weight(3));
        hero.addView(heroBtns);
        content.addView(hero, ui.cardLp());

        // Capability strip (shows exact real unlocked state)
        ui.addSection(content, ui.tr("Active capabilities", "സജീവമായ സവിശേഷതകൾ"),
                ui.tr("Tap any chip to configure or grant permission", "ക്രമീകരിക്കാൻ ടാപ്പ് ചെയ്യൂ"));
        LinearLayout capRow = ui.row();
        capRow.addView(statusCap(ui.tr("Basic", "ബേസിക്"), true), ui.weight(2));
        capRow.addView(statusCap(ui.tr("Write", "റൈറ്റ്"), RootEngine.canWriteSettings(this)), ui.weight(2));
        capRow.addView(statusCap("ADB", RootEngine.hasWriteSecureSettings(this)), ui.weight(2));
        capRow.addView(statusCap("Root", RootEngine.isRootGrantedCached()), ui.weight(2));
        content.addView(capRow, ui.cardLp());

        // 2x2 Quick actions
        ui.addSection(content, ui.tr("Quick studio", "ക്വിക്ക് സ്റ്റുഡിയോ"), "");
        ui.addTileRow(content,
                ui.tr("Wallpapers & Theme", "വാൾപേപ്പർ & തീം"),
                ui.tr("Live preview, 8 gradients & custom", "ലൈവ് പ്രിവ്യൂ, ഗ്രേഡിയന്റ്, ഫോട്ടോ"),
                v -> switchTab(1),
                ui.tr("UI Tweaks", "UI ട്വീക്സ്"),
                ui.tr("Hz, speed, status bar & volumes", "Hz, വേഗത, സ്റ്റാറ്റസ് ബാർ, ശബ്ദം"),
                v -> switchTab(2));
        ui.addTileRow(content,
                ui.tr("Root & Shizuku", "Root & Shizuku"),
                ui.tr("DPI, overlays, ADB script & backup", "DPI, overlays, ADB & ബാക്കപ്പ്"),
                v -> switchTab(3),
                ui.tr("Diagnostics", "ഡയഗ്നോസ്റ്റിക്സ്"),
                ui.tr("Packages, health & support report", "പാക്കേജുകൾ, റിപ്പോർട്ട്"),
                v -> switchTab(4));

        // Live hardware gauges
        ui.addSection(content, ui.tr("Device health", "ഫോൺ ആരോഗ്യം"),
                ui.tr("Real live readings — no fake RAM booster", "യഥാർത്ഥ ലൈവ് വിവരങ്ങൾ"));
        LinearLayout healthCard = ui.card(false);
        addLiveHealthGauges(healthCard);
        content.addView(healthCard, ui.cardLp());

        // Brand settings shortcuts
        ui.addSection(content, ui.tr("OPPO / realme / OnePlus shortcuts", "സിസ്റ്റം ഷോർട്ട്‌കട്ടുകൾ"),
                ui.tr("Opens the real OEM settings screen directly", "യഥാർത്ഥ സെറ്റിംഗ്സ് പേജ് തുറക്കും"));
        ui.addTileRow(content,
                ui.tr("Always-On Display", "Always-On Display"),
                ui.tr("Lock clock & AOD styles", "ലോക്ക് ക്ലോക്ക് & AOD"),
                v -> DeviceCompatibility.openAodSettings(this),
                ui.tr("Status Bar", "സ്റ്റാറ്റസ് ബാർ"),
                ui.tr("Battery icon, speed & notifications", "ബാറ്ററി, വേഗത, നോട്ടിഫിക്കേഷൻ"),
                v -> DeviceCompatibility.openStatusBarSettings(this));
        ui.addTileRow(content,
                ui.tr("Battery & Charging", "ബാറ്ററി & ചാർജിംഗ്"),
                ui.tr("Standby & app power control", "പവർ നിയന്ത്രണം"),
                v -> DeviceCompatibility.openBatterySettings(this),
                ui.tr("Navigation", "നാവിഗേഷൻ"),
                ui.tr("Gestures, buttons & accessibility", "ജെസ്റ്ററുകൾ, ബട്ടണുകൾ"),
                v -> DeviceCompatibility.openNavigationSettings(this));

        // Accessibility & language
        ui.addSection(content, ui.tr("Reading & language", "വായനയും ഭാഷയും"), "");
        ui.addSwitchCard(content,
                ui.tr("Easy mode", "ഈസി മോഡ്"),
                ui.tr("Larger text across Rock Customizer", "ആപ്പിൽ വലിയ അക്ഷരങ്ങൾ"),
                isEasy(), "", ui.p.accent, checked -> {
                    prefs().edit().putBoolean("easy_mode", checked).apply();
                    render(true);
                });
        LinearLayout langCard = ui.card(false);
        langCard.addView(ui.tv(ui.tr("App language", "ആപ്പ് ഭാഷ"), ui.ts(14.5f), ui.p.text, true));
        LinearLayout langRow = ui.row();
        langRow.setPadding(0, ui.dp(10), 0, 0);
        langRow.addView(ui.pillBtn("English", !isMl(), v -> {
            prefs().edit().putString("language", "en").apply();
            render(true);
        }), ui.weight(3));
        langRow.addView(ui.pillBtn("മലയാളം", isMl(), v -> {
            prefs().edit().putString("language", "ml").apply();
            render(true);
        }), ui.weight(3));
        langCard.addView(langRow);
        content.addView(langCard, ui.cardLp());
    }

    private TextView statusCap(String label, boolean active) {
        TextView chip = ui.softChip((active ? "✓ " : "○ ") + label, active ? ui.p.ok : ui.p.muted);
        chip.setOnClickListener(v -> switchTab(3));
        return chip;
    }

    private void addLiveHealthGauges(LinearLayout parent) {
        try {
            Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bat != null) {
                int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                int scale = Math.max(1, bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
                int pct = level * 100 / scale;
                int temp = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
                int status = bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                        || status == BatteryManager.BATTERY_STATUS_FULL;
                String lbl = pct + "%" + (temp > 0 ? String.format(Locale.US, " • %.1f°C", temp / 10f) : "")
                        + (charging ? " • ⚡" : "");
                ui.addGauge(parent, ui.tr("Battery", "ബാറ്ററി"), lbl, pct,
                        pct < 20 ? ui.p.danger : (pct < 40 ? ui.p.warn : ui.p.ok));
            }
        } catch (Exception ignored) { }

        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                int usedPct = mi.totalMem > 0 ? (int) (((mi.totalMem - mi.availMem) * 100L) / mi.totalMem) : 0;
                String ramTxt = String.format(Locale.US, "%.1f / %.1f GB free",
                        mi.availMem / (1024f * 1024f * 1024f), mi.totalMem / (1024f * 1024f * 1024f));
                ui.addGauge(parent, "RAM", ramTxt, usedPct, ui.p.accent);
            }
        } catch (Exception ignored) { }

        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            long total = fs.getTotalBytes();
            long avail = fs.getAvailableBytes();
            int usedPct = total > 0 ? (int) (((total - avail) * 100L) / total) : 0;
            String storeTxt = String.format(Locale.US, "%.0f / %.0f GB free",
                    avail / (1024f * 1024f * 1024f), total / (1024f * 1024f * 1024f));
            ui.addGauge(parent, ui.tr("Storage", "സ്റ്റോറേജ്"), storeTxt, usedPct,
                    usedPct > 90 ? ui.p.danger : ui.p.accent);
        } catch (Exception ignored) { }

        List<Integer> hzList = DeviceCompatibility.supportedRefreshRates(this);
        int activeHz = DeviceCompatibility.activeRefreshRate(this);
        TextView info = ui.tv(
                ui.tr("Display: ", "ഡിസ്‌പ്ലേ: ")
                        + getResources().getDisplayMetrics().widthPixels + "×"
                        + getResources().getDisplayMetrics().heightPixels
                        + " • " + getResources().getDisplayMetrics().densityDpi + " dpi"
                        + (activeHz > 0 ? " • " + activeHz + " Hz" : "")
                        + (hzList.isEmpty() ? "" : " " + hzList),
                ui.ts(11.5f), ui.p.muted, false);
        parent.addView(info);
    }

    // =========================================================================
    // TAB 1 — THEME & WALLPAPER STUDIO
    // =========================================================================

    private void pageTheme() {
        int activeGrad = ContrastUtils.clampInt(prefs().getInt("gradient", 0), 0, WallpaperStudio.PRESET_COLORS.length - 1);
        int customStart = prefs().getInt("custom_start", 0xFF0F4C81);
        int customEnd = prefs().getInt("custom_end", 0xFF62E3A4);
        int customStyle = ContrastUtils.clampInt(prefs().getInt("custom_style", 0), 0, 2);
        String previewMode = prefs().getString("preview_mode", "preset");
        String photoUri = prefs().getString("photo_uri", null);

        String previewKey = previewMode + "|" + activeGrad + "|" + customStart + "|" + customEnd + "|" + customStyle + "|" + photoUri;
        String caption = "photo".equals(previewMode) ? ui.tr("Selected photo", "തിരഞ്ഞെടുത്ത ഫോട്ടോ")
                : ("custom".equals(previewMode) ? ui.tr("Custom blend", "കസ്റ്റം നിറം")
                : WallpaperStudio.PRESET_NAMES[activeGrad]);

        ensurePreviewBitmap(previewKey, previewMode, activeGrad, customStart, customEnd, customStyle, photoUri);

        // Phone preview hero
        LinearLayout prevWrap = ui.card(false);
        prevWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        prevWrap.addView(ui.phonePreview(cachedPreviewBmp, caption));
        LinearLayout prevActions = ui.row();
        prevActions.setPadding(0, ui.dp(12), 0, 0);
        prevActions.addView(ui.pillBtn(ui.tr("Home", "ഹോം"), false, v -> applyCurrentPreview(WallpaperManager.FLAG_SYSTEM)), ui.weight(2));
        prevActions.addView(ui.pillBtn(ui.tr("Lock", "ലോക്ക്"), false, v -> applyCurrentPreview(WallpaperManager.FLAG_LOCK)), ui.weight(2));
        prevActions.addView(ui.pillBtn(ui.tr("Both", "രണ്ടും"), true, v -> applyCurrentPreview(WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK)), ui.weight(2));
        prevWrap.addView(prevActions, ui.wrap());
        content.addView(prevWrap, ui.cardLp());

        // Photo wallpaper
        ui.addSection(content, ui.tr("Photo wallpaper", "ഫോട്ടോ വാൾപേപ്പർ"),
                ui.tr("EXIF-safe decode & smart center-crop (no OOM)", "ക്രോപ്പ് ചെയ്ത് സുരക്ഷിതമായി സെറ്റ് ചെയ്യും"));
        LinearLayout photoRow = ui.row();
        photoRow.addView(ui.button(ui.tr("Pick photo", "ഫോട്ടോ തിരഞ്ഞെടുക്കൂ"), true, v -> pickImage()), ui.weight(3));
        photoRow.addView(ui.button(ui.tr("Clear", "നീക്കം ചെയ്യൂ"), false, v -> confirm(
                ui.tr("Reset wallpaper?", "വാൾപേപ്പർ നീക്കണോ?"),
                ui.tr("Restores the system default wallpaper.", "സിസ്റ്റം ഡിഫോൾട്ട് വാൾപേപ്പർ തിരിച്ചു വരും."),
                () -> {
                    try { WallpaperManager.getInstance(this).clear(); toast(ui.tr("Wallpaper cleared", "വാൾപേപ്പർ നീക്കി")); }
                    catch (Exception e) { toast("Failed: " + e.getMessage()); }
                })), ui.weight(3));
        content.addView(photoRow, ui.cardLp());

        // 8 Curated gradients
        ui.addSection(content, ui.tr("Curated wallpapers", "ഗ്രേഡിയന്റ് വാൾപേപ്പറുകൾ"),
                ui.tr("Tap to preview, apply, or save PNG to gallery", "പ്രിവ്യൂ ചെയ്യുക അല്ലെങ്കിൽ ഗാലറിയിൽ സേവ് ചെയ്യുക"));
        for (int i = 0; i < WallpaperStudio.PRESET_NAMES.length; i++) {
            final int g = i;
            boolean sel = "preset".equals(previewMode) && activeGrad == g;
            LinearLayout c = ui.card(false);
            LinearLayout head = ui.row();
            View swatch = new View(this);
            swatch.setBackground(ui.gradientBox(WallpaperStudio.PRESET_COLORS[g][0],
                    WallpaperStudio.PRESET_COLORS[g][1], 14, sel ? ui.p.accent : ui.p.border));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ui.dp(46), ui.dp(46));
            sp.setMargins(0, 0, ui.dp(12), 0);
            head.addView(swatch, sp);
            LinearLayout tx = ui.col();
            tx.addView(ui.tv(WallpaperStudio.PRESET_NAMES[g], ui.ts(14.5f), ui.p.text, true));
            tx.addView(ui.tv(sel ? ui.tr("In preview above", "പ്രിവ്യൂവിൽ കാണുന്നു")
                    : ContrastUtils.toHexRgb(WallpaperStudio.PRESET_COLORS[g][0]) + " → "
                    + ContrastUtils.toHexRgb(WallpaperStudio.PRESET_COLORS[g][1]),
                    ui.ts(11.5f), ui.p.muted, false));
            head.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            head.setOnClickListener(v -> {
                prefs().edit().putInt("gradient", g).putString("preview_mode", "preset").apply();
                render(true);
            });
            c.addView(head);
            LinearLayout btns = ui.row();
            btns.setPadding(0, ui.dp(8), 0, 0);
            btns.addView(ui.pillBtn(ui.tr("Home", "ഹോം"), false, v -> applyGradient(g, WallpaperManager.FLAG_SYSTEM)), ui.weight(2));
            btns.addView(ui.pillBtn(ui.tr("Lock", "ലോക്ക്"), false, v -> applyGradient(g, WallpaperManager.FLAG_LOCK)), ui.weight(2));
            btns.addView(ui.pillBtn(ui.tr("Both", "രണ്ടും"), sel, v -> applyGradient(g, WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK)), ui.weight(2));
            btns.addView(ui.pillBtn("Save", false, v -> savePresetToGallery(g)), ui.weight(2));
            c.addView(btns);
            content.addView(c, ui.cardLp());
        }

        // Custom 2-color generator
        ui.addSection(content, ui.tr("Custom wallpaper studio", "കസ്റ്റം വാൾപേപ്പർ സ്റ്റുഡിയോ"),
                ui.tr("Pick two colors and blend style", "രണ്ട് നിറങ്ങളും ശൈലിയും തിരഞ്ഞെടുക്കൂ"));
        LinearLayout customCard = ui.card(false);
        customCard.addView(ui.tv(ui.tr("Color 1", "നിറം 1"), ui.ts(12.5f), ui.p.muted, true));
        customCard.addView(colorSwatchRow(customStart, col -> {
            prefs().edit().putInt("custom_start", col).putString("preview_mode", "custom").apply();
            render(true);
        }));
        customCard.addView(ui.spacer(8));
        customCard.addView(ui.tv(ui.tr("Color 2", "നിറം 2"), ui.ts(12.5f), ui.p.muted, true));
        customCard.addView(colorSwatchRow(customEnd, col -> {
            prefs().edit().putInt("custom_end", col).putString("preview_mode", "custom").apply();
            render(true);
        }));
        customCard.addView(ui.spacer(8));
        LinearLayout styleRow = ui.row();
        for (int i = 0; i < WallpaperStudio.STYLE_NAMES.length; i++) {
            final int st = i;
            styleRow.addView(ui.pillBtn(WallpaperStudio.STYLE_NAMES[i], customStyle == st, v -> {
                prefs().edit().putInt("custom_style", st).putString("preview_mode", "custom").apply();
                render(true);
            }), ui.weight(2));
        }
        customCard.addView(styleRow);
        LinearLayout applyCustomRow = ui.row();
        applyCustomRow.setPadding(0, ui.dp(8), 0, 0);
        applyCustomRow.addView(ui.button(ui.tr("Apply Both", "രണ്ടും സെറ്റ്"), true, v ->
                applyBitmapWallpaper(customStart, customEnd, customStyle,
                        WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK, "Custom")), ui.weight(3));
        applyCustomRow.addView(ui.button(ui.tr("Save PNG", "PNG സേവ്"), false, v ->
                saveCustomToGallery(customStart, customEnd, customStyle)), ui.weight(3));
        customCard.addView(applyCustomRow);
        content.addView(customCard, ui.cardLp());

        // App appearance
        ui.addSection(content, ui.tr("App appearance", "ആപ്പ് രൂപം"),
                ui.tr("Updates Rock Customizer instantly", "ഉടൻ മാറും"));
        LinearLayout appCard = ui.card(false);
        String curMode = prefs().getString("ui_mode", "dark");
        LinearLayout modeRow = ui.row();
        String[][] modes = {{"dark", "Dark"}, {"amoled", "AMOLED"}, {"light", "Light"}, {"system", "System"}};
        for (String[] m : modes) {
            modeRow.addView(ui.pillBtn(m[1], m[0].equals(curMode), v -> {
                prefs().edit().putString("ui_mode", m[0]).apply();
                render(true);
            }), ui.weight(2));
        }
        appCard.addView(modeRow);
        appCard.addView(ui.spacer(10));
        int curAccent = prefs().getInt("accent", 0);
        LinearLayout accRow = ui.row();
        for (int i = 0; i < UiKit.ACCENT_COLORS.length; i++) {
            final int a = i;
            TextView dot = ui.tv(curAccent == a ? "✓" : "", 14, ContrastUtils.onColor(UiKit.ACCENT_COLORS[a]), true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(ui.rounded(UiKit.ACCENT_COLORS[a], 999, curAccent == a ? ui.p.text : ui.p.border));
            dot.setContentDescription(UiKit.ACCENT_NAMES[a]);
            dot.setOnClickListener(v -> {
                prefs().edit().putInt("accent", a).apply();
                toast(UiKit.ACCENT_NAMES[a]);
                render(true);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(38), 1f);
            lp.setMargins(ui.dp(3), 0, ui.dp(3), 0);
            accRow.addView(dot, lp);
        }
        appCard.addView(accRow);
        content.addView(appCard, ui.cardLp());

        // Icons, Fonts & Theme Store
        ui.addSection(content, ui.tr("Icons, fonts & Theme Store", "ഐക്കണുകൾ, ഫോണ്ടുകൾ, തീം സ്റ്റോർ"),
                ui.tr("Default launcher: ", "ഡിഫോൾട്ട് ലോഞ്ചർ: ") + DeviceCompatibility.defaultLauncherPackage(this));
        ui.addTileRow(content,
                ui.tr("Theme Store", "തീം സ്റ്റോർ"),
                ui.tr("Official themes, fonts & icons", "തീം, ഫോണ്ട്, ഐക്കൺ"),
                v -> DeviceCompatibility.openThemeStore(this),
                ui.tr("Home Settings", "ഹോം സെറ്റിംഗ്സ്"),
                ui.tr("Change launcher & icon packs", "ലോഞ്ചർ & ഐക്കൺ മാറ്റാം"),
                v -> DeviceCompatibility.openFirstAvailable(this,
                        new Intent(Settings.ACTION_HOME_SETTINGS),
                        new Intent(Settings.ACTION_DISPLAY_SETTINGS)));

        // .theme / .zip Inspector
        ui.addSection(content, ui.tr("Theme package inspector", "തീം പാക്കേജ് ഇൻസ്പെക്ടർ"),
                ui.tr("Inspects .theme / .zip entries, metadata & zip-slip safety", "പാക്കേജ് ഉള്ളടക്കം പരിശോധിക്കാം"));
        ui.addAction(content, ui.tr("Inspect .theme / .zip file", ".theme / .zip പരിശോധിക്കൂ"), true, v -> pickForResult(REQ_INSPECT_THEME, "*/*"));
        ui.addInfoCard(content, ui.tr("Last report", "അവസാന റിപ്പോർട്ട്"),
                prefs().getString("theme_inspect", ui.tr("No package inspected yet.", "ഇതുവരെ പരിശോധിച്ചിട്ടില്ല.")),
                ui.tr("Safe read", "സുരക്ഷിതം"), ui.p.ok);

        // Interactive Systemless Module ZIP Builder
        ui.addSection(content, ui.tr("Systemless module ZIP builder", "Systemless മൊഡ്യൂൾ ZIP ബിൽഡർ"),
                ui.tr("Generates a real Magisk / KernelSU / APatch module with your presets", "സ്വന്തം മൊഡ്യൂൾ ZIP നിർമ്മിക്കൂ"));
        LinearLayout modCard = ui.card(false);
        EditText nameEt = new EditText(this);
        nameEt.setHint(ui.tr("Module name", "മൊഡ്യൂളിന്റെ പേര്"));
        nameEt.setText(moduleNameDraft);
        nameEt.setTextColor(ui.p.text);
        nameEt.setHintTextColor(ui.p.muted);
        nameEt.setBackground(ui.rounded(ui.p.cardSoft, 14, ui.p.border));
        nameEt.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10));
        nameEt.addTextChangedListener(simpleWatcher(s -> moduleNameDraft = s));
        modCard.addView(nameEt, ui.wrap());
        modCard.addView(ui.spacer(8));

        modCard.addView(ui.tv(ui.tr("Boot refresh rate", "റിഫ്രഷ് റേറ്റ്"), ui.ts(12), ui.p.muted, true));
        LinearLayout mHz = ui.row();
        for (String hz : new String[]{"auto", "60", "90", "120", "144"}) {
            mHz.addView(ui.pillBtn(hz.equals("auto") ? "Auto" : hz, moduleRefreshDraft.equals(hz), v -> {
                moduleRefreshDraft = hz;
                render(true);
            }), ui.weight(2));
        }
        modCard.addView(mHz);
        modCard.addView(ui.spacer(6));

        modCard.addView(ui.tv(ui.tr("Boot animations", "ആനിമേഷൻ"), ui.ts(12), ui.p.muted, true));
        LinearLayout mAnim = ui.row();
        for (String a : new String[]{"default", "fast", "off"}) {
            mAnim.addView(ui.pillBtn(a.equals("fast") ? "0.5×" : (a.equals("off") ? "OFF" : "1×"),
                    moduleAnimDraft.equals(a), v -> {
                        moduleAnimDraft = a;
                        render(true);
                    }), ui.weight(2));
        }
        modCard.addView(mAnim);
        modCard.addView(ui.spacer(6));

        modCard.addView(ui.tv(ui.tr("Battery mode", "ബാറ്ററി മോഡ്"), ui.ts(12), ui.p.muted, true));
        LinearLayout mBat = ui.row();
        for (String bm : new String[]{"balanced", "saver", "performance"}) {
            mBat.addView(ui.pillBtn(bm, moduleBatteryDraft.equals(bm), v -> {
                moduleBatteryDraft = bm;
                render(true);
            }), ui.weight(2));
        }
        modCard.addView(mBat);
        modCard.addView(ui.spacer(6));

        ui.addSwitchCard(modCard, ui.tr("Disable window blurs on boot", "ബൂട്ടിൽ ബ്ലർ ഓഫ്"),
                ui.tr("Reduces GPU lag on low-RAM phones", "ലാഗ് കുറയ്ക്കാൻ സഹായിക്കും"),
                moduleBlurOffDraft, "Root", ui.p.accent, checked -> moduleBlurOffDraft = checked);

        modCard.addView(ui.tv(ui.tr("Target: ", "ടാർഗെറ്റ്: ") + ThemeTargetRegistry.selectedLabel(this)
                + " • Accent: " + ContrastUtils.toHexRgb(ui.p.accent), ui.ts(11.5f), ui.p.muted, false));
        modCard.addView(ui.spacer(8));
        modCard.addView(ui.button(ui.tr("Export flashable module ZIP", "മൊഡ്യൂൾ ZIP എക്സ്പോർട്ട്"), true,
                v -> createDoc(REQ_EXPORT_MODULE, "application/zip", "Rock-ColorOS-Customizer-v3.zip")));
        content.addView(modCard, ui.cardLp());
    }

    private View colorSwatchRow(int selectedColor, java.util.function.IntConsumer onPick) {
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = ui.row();
        row.setPadding(0, ui.dp(6), 0, ui.dp(2));
        for (int col : CUSTOM_SWATCHES) {
            boolean sel = (col | 0xFF000000) == (selectedColor | 0xFF000000);
            TextView dot = ui.tv(sel ? "✓" : "", 13, ContrastUtils.onColor(col), true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(ui.rounded(col, 999, sel ? ui.p.text : ui.p.border));
            dot.setOnClickListener(v -> onPick.accept(col));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ui.dp(34), ui.dp(34));
            lp.setMargins(0, 0, ui.dp(8), 0);
            row.addView(dot, lp);
        }
        hsv.addView(row);
        return hsv;
    }

    private void ensurePreviewBitmap(String key, String mode, int g, int start, int end, int style, String photoUri) {
        if (key.equals(cachedPreviewKey) && cachedPreviewBmp != null && !cachedPreviewBmp.isRecycled()) {
            return;
        }
        cachedPreviewKey = key;
        if ("photo".equals(mode) && photoUri != null) {
            new Thread(() -> {
                try {
                    Bitmap b = WallpaperStudio.decodeSafePhoto(this, Uri.parse(photoUri), 360, 640);
                    runOnUiThread(() -> {
                        if (key.equals(cachedPreviewKey)) {
                            replacePreviewBitmap(b);
                            if (currentTab == 1) render(true);
                        } else b.recycle();
                    });
                } catch (Exception ignored) { }
            }).start();
            return;
        }
        int s = "custom".equals(mode) ? start : WallpaperStudio.PRESET_COLORS[g][0];
        int e = "custom".equals(mode) ? end : WallpaperStudio.PRESET_COLORS[g][1];
        int st = "custom".equals(mode) ? style : 0;
        replacePreviewBitmap(WallpaperStudio.renderGradient(360, 640, s, e, st));
    }

    private void replacePreviewBitmap(Bitmap bmp) {
        Bitmap old = cachedPreviewBmp;
        cachedPreviewBmp = bmp;
        if (old != null && old != bmp && !old.isRecycled()) old.recycle();
    }

    // =========================================================================
    // TAB 2 — TWEAKS (OPPO / realme / OnePlus UI Improvements)
    // =========================================================================

    private void pageTweaks() {
        // Smart access banner
        boolean hasWrite = RootEngine.canWriteSettings(this);
        boolean hasSecure = RootEngine.hasWriteSecureSettings(this);
        boolean hasRoot = RootEngine.isRootGrantedCached();

        if (!hasWrite || (!hasSecure && !hasRoot)) {
            LinearLayout banner = ui.card(true);
            banner.addView(ui.tv(ui.tr("Unlock more controls", "കൂടുതൽ നിയന്ത്രണങ്ങൾ തുറക്കൂ"), ui.ts(15), ui.p.text, true));
            banner.addView(ui.body(
                    !hasWrite
                            ? ui.tr("Allow Modify System Settings for font size, brightness, battery %, timeout, rotate & haptics (no root).",
                            "ഫോൺ സൈസ്, ബ്രൈറ്റ്നസ്, ബാറ്ററി %, ടൈംഔട്ട് എന്നിവയ്ക്ക് Write permission അനുവദിക്കൂ.")
                            : ui.tr("Basic tweaks are unlocked! Grant WRITE_SECURE_SETTINGS once via ADB/Shizuku (no root) or Root for animations, blur lag-fix & status bar icons.",
                            "ബേസിക് ട്വീക്സ് റെഡി! ആനിമേഷൻ, ബ്ലർ ഓഫ്, സ്റ്റാറ്റസ് ബാർ ഐക്കണുകൾക്ക് ADB/Shizuku അല്ലെങ്കിൽ Root നൽകൂ."),
                    ui.p.muted));
            LinearLayout bRow = ui.row();
            bRow.setPadding(0, ui.dp(8), 0, 0);
            if (!hasWrite) {
                bRow.addView(ui.pillBtn(ui.tr("Allow Write", "Allow ചെയ്യൂ"), true, v -> requestWriteSettings()), ui.weight(2));
            }
            if (!hasSecure && !hasRoot) {
                bRow.addView(ui.pillBtn(ui.tr("Copy ADB Unlock", "ADB കോപ്പി"), hasWrite,
                        v -> copyText("ADB unlock", RootEngine.grantSecureSettingsCmd(this))), ui.weight(2));
            }
            if (RootEngine.hasRootBinaryOrManager(this) && !hasRoot) {
                bRow.addView(ui.pillBtn(ui.tr("Use Root", "Root"), false, v -> showRootPrompt()), ui.weight(2));
            }
            banner.addView(bRow);
            content.addView(banner, ui.cardLp());
        }

        // --- Display & Smoothness ---
        ui.addSection(content, ui.tr("Display & smoothness", "ഡിസ്‌പ്ലേ & വേഗത"),
                ui.tr("Real system values — no root needed for font, brightness & timeout", "യഥാർത്ഥ സിസ്റ്റം സെറ്റിംഗ്സ്"));

        // Font scale presets
        float curFont = SystemTweaks.getFontScale(this);
        LinearLayout fontCard = ui.card(false);
        LinearLayout fontHead = ui.row();
        fontHead.addView(ui.tv(ui.tr("Font size", "ഫോണ്ട് വലിപ്പം"), ui.ts(14.5f), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        fontHead.addView(ui.softChip(String.format(Locale.US, "%.2f×", curFont), ui.p.accent));
        fontCard.addView(fontHead);
        LinearLayout fontRow = ui.row();
        fontRow.setPadding(0, ui.dp(10), 0, 0);
        float[] scales = {0.85f, 1.0f, 1.15f, 1.30f};
        String[] sLabels = {"0.85×", "1.0×", "1.15×", "1.30×"};
        for (int i = 0; i < scales.length; i++) {
            final float sc = scales[i];
            fontRow.addView(ui.pillBtn(sLabels[i], Math.abs(curFont - sc) < 0.04f, v -> {
                handleOutcome(SystemTweaks.putSystemFloat(this, Settings.System.FONT_SCALE, sc, "Font scale"));
                render(true);
            }), ui.weight(2));
        }
        fontCard.addView(fontRow);
        content.addView(fontCard, ui.cardLp());

        // Brightness continuous slider
        int curBri = ContrastUtils.clampInt(SystemTweaks.getBrightness(this), 10, 255);
        ui.addSliderCard(content, ui.tr("Brightness", "ബ്രൈറ്റ്‌നസ്"),
                Math.round(curBri * 100f / 255f) + "%", 245, curBri - 10,
                val -> Math.round((val + 10) * 100f / 255f) + "%",
                val -> {
                    SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, "Manual brightness");
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS, val + 10, "Brightness"));
                });

        ui.addSwitchCard(content, ui.tr("Auto brightness", "ഓട്ടോ ബ്രൈറ്റ്‌നസ്"),
                ui.tr("Adjust screen brightness automatically", "വെളിച്ചത്തിനനുസരിച്ച് മാറ്റുക"),
                SystemTweaks.isAutoBrightness(this), "No root", ui.p.ok, checked -> {
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS_MODE,
                            checked ? Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                                    : Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                            "Auto brightness"));
                    render(true);
                });

        // Screen timeout
        int curTo = SystemTweaks.getTimeoutMs(this);
        LinearLayout toCard = ui.card(false);
        LinearLayout toHead = ui.row();
        toHead.addView(ui.tv(ui.tr("Screen timeout", "സ്ക്രീൻ ടൈംഔട്ട്"), ui.ts(14.5f), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        toHead.addView(ui.softChip((curTo / 1000) + "s", ui.p.accent));
        toCard.addView(toHead);
        int[] tos = {15000, 30000, 60000, 120000, 300000, 600000};
        String[] toLbls = {"15s", "30s", "1m", "2m", "5m", "10m"};
        LinearLayout toRow = ui.row();
        toRow.setPadding(0, ui.dp(10), 0, 0);
        for (int i = 0; i < tos.length; i++) {
            final int ms = tos[i];
            toRow.addView(ui.pillBtn(toLbls[i], curTo == ms, v -> {
                handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.SCREEN_OFF_TIMEOUT, ms, "Timeout"));
                render(true);
            }), ui.weight(1));
        }
        toCard.addView(toRow);
        content.addView(toCard, ui.cardLp());

        // Auto-rotate
        boolean autoRot = Settings.System.getInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        ui.addSwitchCard(content, ui.tr("Auto-rotate screen", "ഓട്ടോ റൊട്ടേറ്റ്"), "",
                autoRot, "No root", ui.p.ok, checked -> {
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.ACCELEROMETER_ROTATION, checked ? 1 : 0, "Auto-rotate"));
                    render(true);
                });

        // Refresh rate (dynamic from hardware)
        List<Integer> hzList = DeviceCompatibility.supportedRefreshRates(this);
        float peakHz = SystemTweaks.getPeakRefreshRate(this);
        LinearLayout hzCard = ui.card(false);
        LinearLayout hzHead = ui.row();
        hzHead.addView(ui.tv(ui.tr("Refresh rate", "റിഫ്രഷ് റേറ്റ്"), ui.ts(14.5f), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        hzHead.addView(ui.softChip(peakHz > 0 ? Math.round(peakHz) + " Hz" : "Auto", ui.p.accent));
        hzCard.addView(hzHead);
        hzCard.addView(ui.body(ui.tr("Hardware supports: ", "ഫോൺ സപ്പോർട്ട്: ")
                + (hzList.isEmpty() ? "60 / 90 / 120 Hz" : hzList.toString())
                + ui.tr(" (LTPO devices may still step down dynamically).", ""), ui.p.muted));
        LinearLayout hzRow = ui.row();
        hzRow.setPadding(0, ui.dp(8), 0, 0);
        hzRow.addView(ui.pillBtn("Auto", peakHz <= 0, v -> {
            handleOutcome(SystemTweaks.setRefreshRate(this, 0f));
            render(true);
        }), ui.weight(2));
        List<Integer> buttonsHz = new ArrayList<>();
        if (hzList.isEmpty()) {
            buttonsHz.add(60); buttonsHz.add(90); buttonsHz.add(120);
        } else {
            for (Integer hz : hzList) {
                if (buttonsHz.size() < 4) buttonsHz.add(hz);
            }
        }
        for (int hz : buttonsHz) {
            hzRow.addView(ui.pillBtn(hz + "", Math.abs(peakHz - hz) < 2f, v -> {
                handleOutcome(SystemTweaks.setRefreshRate(this, (float) hz));
                render(true);
            }), ui.weight(2));
        }
        hzCard.addView(hzRow);
        content.addView(hzCard, ui.cardLp());

        // Animation scales (huge ColorOS / realme UI / OxygenOS smoothness upgrade!)
        String curAnim = SystemTweaks.safeGlobalString(getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, "1.0");
        LinearLayout animCard = ui.card(false);
        LinearLayout animHead = ui.row();
        animHead.addView(ui.tv(ui.tr("Animation speed", "ആനിമേഷൻ വേഗത"), ui.ts(14.5f), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        animHead.addView(ui.softChip(curAnim + "× • ADB/Root", ui.p.warn));
        animCard.addView(animHead);
        animCard.addView(ui.body(ui.tr("0.5× makes ColorOS, realme UI & OxygenOS feel noticeably snappier.",
                "0.5× ആക്കിയാൽ ഫോൺ വളരെ വേഗതയുള്ളതായി തോന്നും."), ui.p.muted));
        LinearLayout animRow = ui.row();
        animRow.setPadding(0, ui.dp(8), 0, 0);
        String[] anims = {"0", "0.25", "0.5", "0.75", "1.0", "1.5"};
        for (String sc : anims) {
            boolean active = sc.equals(curAnim) || (sc.equals("1.0") && "1".equals(curAnim));
            animRow.addView(ui.pillBtn(sc.equals("0") ? "OFF" : sc + "×", active, v -> {
                handleOutcome(SystemTweaks.setAllAnimations(this, sc));
                render(true);
            }), ui.weight(1));
        }
        animCard.addView(animRow);
        content.addView(animCard, ui.cardLp());

        // Window blur toggle (lag fix)
        boolean blursOff = SystemTweaks.safeGlobalInt(getContentResolver(), "disable_window_blurs", 0) == 1;
        ui.addSwitchCard(content,
                ui.tr("Disable window blurs (Lag fix)", "വിൻഡോ ബ്ലർ ഓഫ് (ലാഗ് ഫിക്സ്)"),
                ui.tr("Reduces blur overhead on budget/low-RAM phones", "കുറഞ്ഞ RAM ഉള്ള ഫോണുകളിൽ ലാഗ് കുറയ്ക്കും"),
                blursOff, "ADB/Root", ui.p.warn, checked -> {
                    handleOutcome(SystemTweaks.putGlobalInt(this, "disable_window_blurs", checked ? 1 : 0, "Window blurs"));
                    render(true);
                });

        // System dark mode
        LinearLayout darkCard = ui.card(false);
        darkCard.addView(ui.tv(ui.tr("System dark mode", "സിസ്റ്റം ഡാർക്ക് മോഡ്"), ui.ts(14.5f), ui.p.text, true));
        LinearLayout dRow = ui.row();
        dRow.setPadding(0, ui.dp(10), 0, 0);
        dRow.addView(ui.pillBtn("Dark", false, v -> runUiNight("yes")), ui.weight(2));
        dRow.addView(ui.pillBtn("Light", false, v -> runUiNight("no")), ui.weight(2));
        dRow.addView(ui.pillBtn("Auto", false, v -> runUiNight("auto")), ui.weight(2));
        dRow.addView(ui.pillBtn(ui.tr("Settings", "സെറ്റിംഗ്സ്"), false, v ->
                DeviceCompatibility.openFirstAvailable(this, new Intent(Settings.ACTION_DISPLAY_SETTINGS))), ui.weight(2));
        darkCard.addView(dRow);
        content.addView(darkCard, ui.cardLp());

        // --- Status Bar & Clock ---
        ui.addSection(content, ui.tr("Status bar & clock", "സ്റ്റാറ്റസ് ബാർ & ക്ലോക്ക്"),
                ui.tr("ColorOS, realme UI & OxygenOS indicator controls", "ബാറ്ററി %, സമയം, വേഗത, ഐക്കണുകൾ"));
        LinearLayout batCard = ui.card(false);
        boolean batPctOn = SystemTweaks.getBatteryPercentState(this);
        LinearLayout bpRow = ui.row();
        bpRow.addView(ui.tv(ui.tr("Battery percentage", "ബാറ്ററി ശതമാനം"), ui.ts(14.5f), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        bpRow.addView(ui.pillBtn(ui.tr("Show %", "കാണിക്കുക"), batPctOn, v -> {
            handleOutcome(SystemTweaks.setBatteryPercent(this, true));
            render(true);
        }), ui.weight(2));
        bpRow.addView(ui.pillBtn(ui.tr("Hide", "മറയ്ക്കുക"), !batPctOn, v -> {
            handleOutcome(SystemTweaks.setBatteryPercent(this, false));
            render(true);
        }), ui.weight(2));
        batCard.addView(bpRow);

        String tf = SystemTweaks.getTimeFormat(this);
        LinearLayout tfRow = ui.row();
        tfRow.setPadding(0, ui.dp(10), 0, 0);
        tfRow.addView(ui.tv(ui.tr("Clock format", "സമയ ഫോർമാറ്റ്"), ui.ts(14.5f), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        tfRow.addView(ui.pillBtn("12h", "12".equals(tf), v -> {
            handleOutcome(SystemTweaks.putSystemString(this, Settings.System.TIME_12_24, "12", "Time format"));
            render(true);
        }), ui.weight(2));
        tfRow.addView(ui.pillBtn("24h", "24".equals(tf), v -> {
            handleOutcome(SystemTweaks.putSystemString(this, Settings.System.TIME_12_24, "24", "Time format"));
            render(true);
        }), ui.weight(2));
        batCard.addView(tfRow);
        content.addView(batCard, ui.cardLp());

        boolean netSpeed = Settings.System.getInt(getContentResolver(), "show_network_speed", 0) == 1;
        ui.addSwitchCard(content, ui.tr("Real-time network speed", "നെറ്റ്‌വർക്ക് വേഗത"),
                ui.tr("ROM-dependent; Status Bar settings fallback below", "ROM അനുസരിച്ച് പ്രവർത്തിക്കും"),
                netSpeed, "No root", ui.p.ok, checked -> {
                    handleOutcome(SystemTweaks.setNetworkSpeed(this, checked));
                    render(true);
                });

        boolean clockSec = SystemTweaks.safeSecureInt(getContentResolver(), "clock_seconds", 0) == 1;
        ui.addSwitchCard(content, ui.tr("Show clock seconds", "ക്ലോക്കിൽ സെക്കൻഡ്"),
                ui.tr("Works on AOSP-based builds; OEM may ignore", "ചില ROM-കളിൽ മാത്രമാണ്"),
                clockSec, "ADB/Root", ui.p.warn, checked -> {
                    handleOutcome(SystemTweaks.putSecureInt(this, "clock_seconds", checked ? 1 : 0, "Clock seconds"));
                    render(true);
                });

        // Collapsible 15-icon blacklist manager
        String bl = SystemTweaks.getIconBlacklist(this);
        int hiddenCount = IconBlacklistHelper.parse(bl).size();
        ui.addAction(content,
                (expandIcons ? "▾ " : "▸ ") + ui.tr("Status bar icon manager", "സ്റ്റാറ്റസ് ബാർ ഐക്കൺ മാനേജർ")
                        + " (" + hiddenCount + " " + ui.tr("hidden", "മറച്ചവ") + ")",
                false, v -> { expandIcons = !expandIcons; render(true); });
        if (expandIcons) {
            LinearLayout icCard = ui.card(false);
            icCard.addView(ui.body(ui.tr("Toggle ON to HIDE an icon from the status bar. Non-destructive (preserves other icons).",
                    "ON ആക്കിയാൽ ആ ഐക്കൺ മറയ്ക്കും."), ui.p.muted));
            icCard.addView(ui.spacer(6));
            for (IconBlacklistHelper.StatusIcon icon : IconBlacklistHelper.ICONS) {
                boolean hidden = IconBlacklistHelper.isHidden(bl, icon.key);
                ui.addSwitchCard(icCard, ui.tr(icon.label, icon.labelMl), icon.key, hidden, "", ui.p.warn, hide -> {
                    handleOutcome(SystemTweaks.toggleStatusIcon(this, icon.key, hide));
                    render(true);
                });
            }
            icCard.addView(ui.button(ui.tr("Restore all status icons", "എല്ലാ ഐക്കണുകളും തിരിച്ചു കൊണ്ടുവരൂ"), false, v -> {
                handleOutcome(SystemTweaks.putSecureString(this, "icon_blacklist", "", "Restore icons"));
                render(true);
            }));
            content.addView(icCard, ui.cardLp());
        }

        // --- Sound & Haptics (100% No Root!) ---
        ui.addSection(content, ui.tr("Sound & haptics", "ശബ്ദവും വൈബ്രേഷനും"),
                ui.tr("Live sliders & system switches — 100% no root", "Root ആവശ്യമില്ല"));

        addVolumeSlider(AudioManager.STREAM_MUSIC, ui.tr("Media volume", "മീഡിയ വോളിയം"));
        addVolumeSlider(AudioManager.STREAM_RING, ui.tr("Ring volume", "റിംഗ് വോളിയം"));
        addVolumeSlider(AudioManager.STREAM_NOTIFICATION, ui.tr("Notification volume", "നോട്ടിഫിക്കേഷൻ വോളിയം"));
        addVolumeSlider(AudioManager.STREAM_ALARM, ui.tr("Alarm volume", "അലാറം വോളിയം"));

        boolean haptics = Settings.System.getInt(getContentResolver(), Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1;
        ui.addSwitchCard(content, ui.tr("Touch vibration (haptics)", "ടച്ച് വൈബ്രേഷൻ"), "", haptics, "No root", ui.p.ok,
                c -> {
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.HAPTIC_FEEDBACK_ENABLED, c ? 1 : 0, "Touch vibration"));
                    render(true);
                });

        boolean touchSnd = Settings.System.getInt(getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, 0) == 1;
        ui.addSwitchCard(content, ui.tr("Touch sounds", "ടച്ച് ശബ്ദം"), "", touchSnd, "No root", ui.p.ok,
                c -> {
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.SOUND_EFFECTS_ENABLED, c ? 1 : 0, "Touch sounds"));
                    render(true);
                });

        boolean lockSnd = Settings.System.getInt(getContentResolver(), SystemTweaks.KEY_LOCKSCREEN_SOUNDS, 1) == 1;
        ui.addSwitchCard(content, ui.tr("Screen lock sounds", "സ്ക്രീൻ ലോക്ക് ശബ്ദം"), "", lockSnd, "No root", ui.p.ok,
                c -> {
                    handleOutcome(SystemTweaks.putSystemInt(this, SystemTweaks.KEY_LOCKSCREEN_SOUNDS, c ? 1 : 0, "Lock sounds"));
                    render(true);
                });

        LinearLayout soundBtns = ui.row();
        soundBtns.addView(ui.pillBtn(ui.tr("Ringtone", "റിംഗ്‌ടോൺ"), false, v -> pickSound(RingtoneManager.TYPE_RINGTONE)), ui.weight(2));
        soundBtns.addView(ui.pillBtn(ui.tr("Notif.", "നോട്ടിഫ്"), false, v -> pickSound(RingtoneManager.TYPE_NOTIFICATION)), ui.weight(2));
        soundBtns.addView(ui.pillBtn(ui.tr("Alarm", "അലാറം"), false, v -> pickSound(RingtoneManager.TYPE_ALARM)), ui.weight(2));
        content.addView(soundBtns, ui.cardLp());

        // --- Lock / AOD / Navigation deep links ---
        ui.addSection(content, ui.tr("Lock screen, AOD & gestures", "ലോക്ക് സ്ക്രീൻ, AOD & ജെസ്റ്ററുകൾ"), "");
        ui.addTileRow(content,
                ui.tr("Lock Screen", "ലോക്ക് സ്ക്രീൻ"),
                ui.tr("Shortcuts & lock options", "ലോക്ക് ഷോർട്ട്‌കട്ടുകൾ"),
                v -> DeviceCompatibility.openFirstAvailable(this,
                        new Intent("android.settings.LOCK_SCREEN_SETTINGS"),
                        new Intent(Settings.ACTION_SECURITY_SETTINGS)),
                ui.tr("Accessibility", "ആക്സസിബിലിറ്റി"),
                ui.tr("Display size, high contrast, motion", "ഡിസ്‌പ്ലേ സൈസ് & മോഷൻ"),
                v -> DeviceCompatibility.openFirstAvailable(this,
                        new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    }

    private void addVolumeSlider(int stream, String label) {
        int max = SystemTweaks.getMaxVolume(this, stream);
        int cur = SystemTweaks.getVolume(this, stream);
        ui.addSliderCard(content, label, Math.round(cur * 100f / max) + "%", max, cur,
                v -> Math.round(v * 100f / max) + "%",
                v -> {
                    if (!SystemTweaks.setVolume(this, stream, v)) {
                        toast(ui.tr("Blocked by Do Not Disturb or system policy", "Do Not Disturb കാരണം മാറ്റാൻ കഴിഞ്ഞില്ല"));
                    }
                });
    }

    private void runUiNight(String value) {
        if (RootEngine.isRootGrantedCached()) {
            RootEngine.runAsync("cmd uimode night " + value, "Night mode " + value,
                    res -> showResultDialog("Night mode " + value, res));
        } else {
            showNeedsPowerDialog("cmd uimode night " + value, "adb shell cmd uimode night " + value);
        }
    }

    // =========================================================================
    // TAB 3 — POWER (Root, ADB/Shizuku, Overlays, Shell, Backup & Rollback)
    // =========================================================================

    private void pagePower() {
        // Access Matrix
        ui.addSection(content, ui.tr("Access & permissions", "അനുമതികളും മോഡുകളും"),
                ui.tr("Use Standard, ADB/Shizuku (no root), or Root seamlessly", "എല്ലാ ഉപകരണങ്ങളിലും പ്രവർത്തിക്കും"));
        LinearLayout mat = ui.card(false);
        addMatrixLine(mat, ui.tr("Modify system settings", "സിസ്റ്റം സെറ്റിംഗ്സ്"),
                RootEngine.canWriteSettings(this));
        addMatrixLine(mat, "WRITE_SECURE_SETTINGS (ADB/Shizuku)",
                RootEngine.hasWriteSecureSettings(this));
        String rmLabel = DeviceCompatibility.rootManagerLabel(this);
        addMatrixLine(mat, ui.tr("Root manager", "Root മാനേജർ")
                + (rmLabel.isEmpty() ? "" : " (" + rmLabel + ")"), !rmLabel.isEmpty());
        addMatrixLine(mat, ui.tr("Root shell verified (uid=0)", "Root സ്ഥിരീകരിച്ചു"),
                RootEngine.isRootGrantedCached());
        addMatrixLine(mat, "Shizuku", DeviceCompatibility.hasShizuku(this));
        addMatrixLine(mat, "LSPosed Manager", DeviceCompatibility.hasLsposedManager(this));

        LinearLayout mBtns = ui.row();
        mBtns.setPadding(0, ui.dp(10), 0, 0);
        mBtns.addView(ui.pillBtn(ui.tr("Verify Root", "Root ചെക്ക്"), true, v ->
                RootEngine.runAsync("id", "Root check", res -> {
                    showResultDialog("Root check", res);
                    render(true);
                })), ui.weight(2));
        mBtns.addView(ui.pillBtn(ui.tr("Grant All (Root)", "Root പെർമിഷൻ"), false, v -> {
            String pkg = getPackageName();
            String cmd = "appops set " + pkg + " WRITE_SETTINGS allow; pm grant " + pkg
                    + " android.permission.WRITE_SECURE_SETTINGS; pm grant " + pkg
                    + " android.permission.POST_NOTIFICATIONS; echo Done";
            RootEngine.runAsync(cmd, "Grant permissions", res -> {
                showResultDialog("Permissions granted", res);
                render(true);
            });
        }), ui.weight(2));
        mat.addView(mBtns);

        LinearLayout mBtns2 = ui.row();
        mBtns2.setPadding(0, ui.dp(6), 0, 0);
        mBtns2.addView(ui.pillBtn(ui.tr("Allow Write", "Write അനുവദിക്കൂ"), false, v -> requestWriteSettings()), ui.weight(2));
        mBtns2.addView(ui.pillBtn(ui.tr("Copy ADB Unlock", "ADB കോപ്പി"), false,
                v -> copyText("One-time ADB unlock", RootEngine.grantAllAdbScript(this))), ui.weight(2));
        mat.addView(mBtns2);
        content.addView(mat, ui.cardLp());

        // Quick launcher for Root/Shizuku/LSPosed apps
        LinearLayout openRow = ui.row();
        openRow.addView(ui.pillBtn(ui.tr("Root Mgr", "Root Mgr"), false, v -> {
            String pkg = DeviceCompatibility.rootManagerPackage(this);
            if (!DeviceCompatibility.launchPackage(this, pkg)) toast(ui.tr("No root manager found", "Root മാനേജർ കണ്ടില്ല"));
        }), ui.weight(2));
        openRow.addView(ui.pillBtn("LSPosed", false, v -> {
            String pkg = DeviceCompatibility.lsposedPackage(this);
            if (!DeviceCompatibility.launchPackage(this, pkg)) toast(ui.tr("LSPosed not found", "LSPosed കണ്ടില്ല"));
        }), ui.weight(2));
        openRow.addView(ui.pillBtn("Shizuku", false, v -> {
            if (!DeviceCompatibility.launchPackage(this, DeviceCompatibility.SHIZUKU_PACKAGE))
                toast(ui.tr("Shizuku not installed", "Shizuku ഇൻസ്റ്റാൾ ചെയ്തിട്ടില്ല"));
        }), ui.weight(2));
        content.addView(openRow, ui.cardLp());

        // DPI Tuner
        ui.addSection(content, ui.tr("Display density (DPI)", "ഡിസ്‌പ്ലേ ഡെൻസിറ്റി (DPI)"),
                ui.tr("Current: ", "ഇപ്പോഴത്തേത്: ") + getResources().getDisplayMetrics().densityDpi + " dpi");
        LinearLayout dpiCard = ui.card(false);
        LinearLayout dpiRow1 = ui.row();
        for (int dpi : new int[]{360, 390, 411, 420, 450, 480}) {
            dpiRow1.addView(ui.pillBtn(String.valueOf(dpi), false, v -> applyDensity(dpi)), ui.weight(1));
        }
        dpiCard.addView(dpiRow1);
        LinearLayout dpiRow2 = ui.row();
        dpiRow2.setPadding(0, ui.dp(8), 0, 0);
        dpiRow2.addView(ui.pillBtn(ui.tr("Custom DPI", "കസ്റ്റം DPI"), false, v -> showCustomDpiDialog()), ui.weight(2));
        dpiRow2.addView(ui.pillBtn(ui.tr("Reset DPI", "റീസെറ്റ്"), true, v -> {
            if (RootEngine.isRootGrantedCached()) {
                RootEngine.runAsync("wm density reset", "DPI reset", res -> {
                    showResultDialog("DPI reset", res);
                    render(true);
                });
            } else {
                copyText("ADB DPI reset", "adb shell wm density reset");
            }
        }), ui.weight(2));
        dpiCard.addView(dpiRow2);
        content.addView(dpiCard, ui.cardLp());

        // Verified Theme Target Registry
        ui.addSection(content, ui.tr("Verified Theme Store target", "തീം സ്റ്റോർ ടാർഗെറ്റ്"),
                ui.tr("Closed registry — arbitrary system paths are rejected", "സുരക്ഷിതമായ systemless ടാർഗെറ്റ് മാത്രം"));
        LinearLayout tgtCard = ui.card(false);
        String selId = ThemeTargetRegistry.selectedId(this);
        for (ThemeTargetRegistry.Target t : ThemeTargetRegistry.all()) {
            boolean active = t.id.equals(selId);
            LinearLayout item = ui.row();
            item.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
            item.setBackground(ui.rounded(active ? ContrastUtils.withAlpha(ui.p.accent, 0x24) : ui.p.cardSoft,
                    14, active ? ui.p.accent : ui.p.border));
            LinearLayout tx = ui.col();
            tx.addView(ui.tv((active ? "✓ " : "") + t.label, ui.ts(13.5f), ui.p.text, true));
            tx.addView(ui.tv(t.relativePath, ui.ts(11), ui.p.muted, false));
            item.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            item.setOnClickListener(v -> {
                ThemeTargetRegistry.select(this, t.id);
                render(true);
            });
            LinearLayout.LayoutParams ilp = ui.wrap();
            ilp.setMargins(0, 0, 0, ui.dp(6));
            tgtCard.addView(item, ilp);
        }
        content.addView(tgtCard, ui.cardLp());

        // Systemless Overlay Explorer + System Controls
        ui.addSection(content, ui.tr("Overlays & system controls", "ഓവർലേകളും സിസ്റ്റം നിയന്ത്രണങ്ങളും"),
                ui.tr("Read-only overlay explorer + safe restart controls", "ഓവർലേ ലിസ്റ്റ് & സുരക്ഷിത റീസ്റ്റാർട്ട്"));
        ui.addTileRow(content,
                ui.tr("Explore Overlays", "ഓവർലേകൾ കാണുക"),
                ui.tr("Search cmd overlay list", "തിരയാൻ കഴിയുന്ന ലിസ്റ്റ്"),
                v -> openOverlayExplorer(),
                ui.tr("Restart SystemUI", "SystemUI റീസ്റ്റാർട്ട്"),
                ui.tr("Reloads status bar & QS", "സ്റ്റാറ്റസ് ബാർ റീലോഡ്"),
                v -> confirm(ui.tr("Restart SystemUI?", "SystemUI റീസ്റ്റാർട്ട് ചെയ്യണോ?"),
                        ui.tr("Screen blinks briefly while SystemUI restarts.", "കുറച്ച് സെക്കൻഡ് സ്ക്രീൻ ബ്ലിങ്ക് ആകും."),
                        () -> runRootOrCopy("killall com.android.systemui", "SystemUI restart")));

        boolean stayAwake = SystemTweaks.safeGlobalInt(getContentResolver(), Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0) != 0;
        ui.addSwitchCard(content, ui.tr("Stay awake while charging", "ചാർജ് ചെയ്യുമ്പോൾ സ്ക്രീൻ ഓൺ"),
                ui.tr("Keep screen awake on USB/AC power", "USB/AC പവറിൽ സ്ക്രീൻ ഓഫ് ആവില്ല"),
                stayAwake, "ADB/Root", ui.p.warn, checked -> {
                    handleOutcome(SystemTweaks.putGlobalInt(this, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, checked ? 7 : 0, "Stay awake"));
                    render(true);
                });

        LinearLayout rebootRow = ui.row();
        rebootRow.addView(ui.pillBtn(ui.tr("Reboot", "റീബൂട്ട്"), false, v -> confirm(
                ui.tr("Reboot device?", "ഫോൺ റീബൂട്ട് ചെയ്യണോ?"),
                ui.tr("Restarts immediately.", "ഉടൻ റീസ്റ്റാർട്ട് ആകും."),
                () -> runRootOrCopy("reboot", "Reboot"))), ui.weight(2));
        rebootRow.addView(ui.pillBtn("Recovery", false, v -> confirm(
                ui.tr("Reboot to Recovery?", "Recovery-ലേക്ക് റീബൂട്ട്?"),
                ui.tr("Useful to disable a misbehaving module.", "മൊഡ്യൂൾ ഓഫ് ചെയ്യാൻ ഉപകരിക്കും."),
                () -> runRootOrCopy("reboot recovery", "Reboot recovery"))), ui.weight(2));
        rebootRow.addView(ui.pillBtn("Bootloader", false, v -> confirm(
                ui.tr("Reboot to Bootloader?", "Bootloader-ലേക്ക് റീബൂട്ട്?"),
                ui.tr("Enters fastboot/bootloader mode.", "Fastboot മോഡിലേക്ക് പോകും."),
                () -> runRootOrCopy("reboot bootloader", "Reboot bootloader"))), ui.weight(2));
        content.addView(rebootRow, ui.cardLp());

        // Custom Root Shell (with persistent input + history + safety guard!)
        ui.addSection(content, ui.tr("Custom root shell", "കസ്റ്റം Root ഷെൽ"),
                ui.tr("Systemless-only guard blocks direct /system remounts & wipes", "സുരക്ഷാ കവചം സജീവം"));
        LinearLayout shellCard = ui.card(false);
        EditText cmdInput = new EditText(this);
        cmdInput.setHint("e.g. getprop ro.build.version.oplusrom");
        cmdInput.setText(savedRootCmd);
        cmdInput.setTextColor(ui.p.text);
        cmdInput.setHintTextColor(ui.p.muted);
        cmdInput.setTextSize(ui.ts(13));
        cmdInput.setTypeface(Typeface.MONOSPACE);
        cmdInput.setBackground(ui.rounded(ui.p.cardSoft, 14, ui.p.border));
        cmdInput.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        cmdInput.setMinHeight(ui.dp(50));
        cmdInput.addTextChangedListener(simpleWatcher(s -> savedRootCmd = s));
        shellCard.addView(cmdInput, ui.wrap());

        LinearLayout shBtns = ui.row();
        shBtns.setPadding(0, ui.dp(10), 0, 0);
        shBtns.addView(ui.button(ui.tr("Run as root", "റൺ ചെയ്യൂ"), true, v -> {
            String cmd = savedRootCmd.trim();
            if (cmd.isEmpty()) { toast(ui.tr("Enter a command first", "കമാൻഡ് ടൈപ്പ് ചെയ്യൂ")); return; }
            String danger = SafetyGuard.dangerousCommandReason(cmd);
            if (danger != null) {
                new AlertDialog.Builder(this)
                        .setTitle(ui.tr("Safety guard blocked command", "സുരക്ഷാ കാരണം നിർത്തി"))
                        .setMessage(danger).setPositiveButton("OK", null).show();
                return;
            }
            confirm(ui.tr("Execute as root?", "Root ആയി റൺ ചെയ്യണോ?"), cmd,
                    () -> RootEngine.runAsync(cmd, "Shell", res -> {
                        showResultDialog("Root output", res);
                        render(true);
                    }));
        }), ui.weight(3));
        shBtns.addView(ui.button(ui.tr("History", "ഹിസ്റ്ററി") + " (" + RootEngine.getHistory().size() + ")",
                false, v -> showShellHistory()), ui.weight(2));
        shellCard.addView(shBtns);
        content.addView(shellCard, ui.cardLp());

        // ADB Batch Script Generator
        ui.addSection(content, ui.tr("ADB / Shizuku batch script", "ADB / Shizuku സ്ക്രിപ്റ്റ്"),
                ui.tr("One script carrying all your current preferences — no root needed", "ഒറ്റ കമാൻഡിൽ എല്ലാം സെറ്റ് ചെയ്യാം"));
        LinearLayout adbRow = ui.row();
        adbRow.addView(ui.button(ui.tr("Copy script", "സ്ക്രിപ്റ്റ് കോപ്പി"), false, v ->
                copyText("Rock Customizer ADB script", RootEngine.buildAdbBatchScript(this, captureCurrentSnapshot()))), ui.weight(2));
        adbRow.addView(ui.button(ui.tr("Export .sh", ".sh സേവ്"), false, v ->
                createDoc(REQ_EXPORT_ADB, "text/plain", "rock-customizer-adb.sh")), ui.weight(2));
        content.addView(adbRow, ui.cardLp());

        // Backup, Original Snapshot & Rollback
        ui.addSection(content, ui.tr("Backup, snapshot & rollback", "ബാക്കപ്പ് & റോൾബാക്ക്"),
                ui.tr("Original snapshot: ", "ആദ്യ അവസ്ഥ: ") + SystemTweaks.snapshotSummary(this));
        ui.addTileRow(content,
                ui.tr("Capture Snapshot", "സ്നാപ്ഷോട്ട് സേവ്"),
                ui.tr("Save current device values", "ഇപ്പോഴത്തെ സെറ്റിംഗ്സ് സൂക്ഷിക്കുക"),
                v -> {
                    SystemTweaks.captureOriginalSnapshot(this);
                    toast(ui.tr("Snapshot updated", "സ്നാപ്ഷോട്ട് സേവ് ചെയ്തു"));
                    render(true);
                },
                ui.tr("Restore Original", "പഴയപടി ആക്കുക"),
                ui.tr("Undo tweaks safely", "മാറ്റങ്ങൾ തിരിച്ചുവിടുക"),
                v -> confirm(ui.tr("Restore original snapshot?", "പഴയ സെറ്റിംഗ്സ് തിരിച്ചു കൊണ്ടുവരണോ?"),
                        SystemTweaks.snapshotSummary(this),
                        () -> SystemTweaks.restoreSnapshot(this, () -> {
                            toast(ui.tr("Original values restored", "പഴയപടി ആക്കി"));
                            render(true);
                        })));
        LinearLayout bkRow = ui.row();
        bkRow.addView(ui.pillBtn(ui.tr("Export JSON", "JSON സേവ്"), true, v ->
                createDoc(REQ_EXPORT_BACKUP, "application/json", "rock-customizer-v3-backup.json")), ui.weight(2));
        bkRow.addView(ui.pillBtn(ui.tr("Import JSON", "JSON ലോഡ്"), false, v ->
                pickForResult(REQ_IMPORT_BACKUP, "*/*")), ui.weight(2));
        bkRow.addView(ui.pillBtn(ui.tr("Reset App", "ആപ്പ് റീസെറ്റ്"), false, v -> confirm(
                ui.tr("Reset app choices?", "ആപ്പ് ചോയ്സ് റീസെറ്റ് ചെയ്യണോ?"),
                ui.tr("Resets accent, mode, language & gradient choices. System settings stay unchanged.",
                        "ആപ്പ് നിറവും തീമും മാത്രമേ റീസെറ്റ് ആകൂ."),
                () -> {
                    prefs().edit().clear().apply();
                    toast(ui.tr("App choices reset", "ആപ്പ് റീസെറ്റ് ചെയ്തു"));
                    render(true);
                })), ui.weight(2));
        content.addView(bkRow, ui.cardLp());
    }

    private void addMatrixLine(LinearLayout parent, String label, boolean ok) {
        LinearLayout r = ui.row();
        r.setPadding(0, ui.dp(4), 0, ui.dp(4));
        r.addView(ui.tv(label, ui.ts(13), ui.p.text, false), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(ui.softChip(ok ? "Active" : "Off", ok ? ui.p.ok : ui.p.muted));
        parent.addView(r);
    }

    private void applyDensity(int dpi) {
        confirm(ui.tr("Set display density to ", "DPI മാറ്റണോ: ") + dpi + " dpi?",
                ui.tr("UI scaling changes immediately. Undo anytime with Reset DPI or: adb shell wm density reset",
                        "ഉടൻ മാറും. Reset DPI ഉപയോഗിച്ച് പഴയപടി ആക്കാം."),
                () -> runRootOrCopy("wm density " + dpi, "Density " + dpi));
    }

    private void showCustomDpiDialog() {
        EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setHint("e.g. 380 – 520");
        et.setText(String.valueOf(getResources().getDisplayMetrics().densityDpi));
        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Custom DPI (240–640)", "കസ്റ്റം DPI (240–640)"))
                .setView(et)
                .setPositiveButton(ui.tr("Apply", "പ്രയോഗിക്കുക"), (d, w) -> {
                    try {
                        int val = Integer.parseInt(et.getText().toString().trim());
                        if (val < 240 || val > 640) {
                            toast(ui.tr("Use a safe DPI between 240 and 640", "240-640 ഇടയിൽ നൽകൂ"));
                            return;
                        }
                        applyDensity(val);
                    } catch (NumberFormatException ignored) {
                        toast(ui.tr("Invalid number", "ശരിയായ നമ്പർ നൽകൂ"));
                    }
                })
                .setNegativeButton(ui.tr("Cancel", "റദ്ദാക്കൂ"), null)
                .show();
    }

    private void openOverlayExplorer() {
        if (!RootEngine.isRootGrantedCached()) {
            showNeedsPowerDialog("cmd overlay list", "adb shell cmd overlay list");
            return;
        }
        toast(ui.tr("Reading overlays…", "ഓവർലേകൾ വായിക്കുന്നു…"));
        RootEngine.runAsync("cmd overlay list", "Overlays", res -> {
            if (!res.isOk()) {
                showResultDialog("Overlays", res);
                return;
            }
            showSearchableOverlayDialog(res.output);
        });
    }

    private void showSearchableOverlayDialog(String rawList) {
        LinearLayout box = ui.col();
        int pad = ui.dp(16);
        box.setPadding(pad, ui.dp(8), pad, 0);
        EditText filter = new EditText(this);
        filter.setHint(ui.tr("Filter (e.g. oplus, systemui, settings)", "തിരയുക (oplus, systemui)"));
        box.addView(filter, ui.wrap());
        ScrollView sv = new ScrollView(this);
        TextView out = new TextView(this);
        out.setTextSize(12);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextIsSelectable(true);
        out.setPadding(0, ui.dp(10), 0, ui.dp(10));
        out.setText(rawList);
        sv.addView(out);
        box.addView(sv, new LinearLayout.LayoutParams(-1, ui.dp(340)));

        final String[] lines = rawList.split("\n");
        filter.addTextChangedListener(simpleWatcher(q -> {
            String needle = q.trim().toLowerCase(Locale.US);
            if (needle.isEmpty()) { out.setText(rawList); return; }
            StringBuilder sb = new StringBuilder();
            for (String line : lines) {
                if (line.toLowerCase(Locale.US).contains(needle)) sb.append(line).append('\n');
            }
            out.setText(sb.length() == 0 ? "(no matches)" : sb.toString().trim());
        }));

        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Systemless Overlay Explorer", "ഓവർലേ എക്സ്പ്ലോറർ"))
                .setView(box)
                .setPositiveButton(ui.tr("Copy all", "കോപ്പി"), (d, w) -> copyText("Overlay list", rawList))
                .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null)
                .show();
    }

    private void showShellHistory() {
        List<RootEngine.LogEntry> logs = RootEngine.getHistory();
        if (logs.isEmpty()) {
            toast(ui.tr("No root commands run yet", "ഇതുവരെ കമാൻഡ് റൺ ചെയ്തിട്ടില്ല"));
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (RootEngine.LogEntry e : logs) {
            sb.append('[').append(e.time).append("] ").append(e.title)
                    .append(" (exit=").append(e.exitCode).append(")\n$ ").append(e.command)
                    .append('\n').append(e.output).append("\n\n");
        }
        final String full = sb.toString().trim();
        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Shell history", "ഷെൽ ഹിസ്റ്ററി"))
                .setMessage(full)
                .setPositiveButton(ui.tr("Copy", "കോപ്പി"), (d, w) -> copyText("Root history", full))
                .setNeutralButton(ui.tr("Clear", "ക്ലിയർ"), (d, w) -> { RootEngine.clearHistory(); render(true); })
                .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null)
                .show();
    }

    // =========================================================================
    // TAB 4 — HELP, DIAGNOSTICS & PACKAGE SCANNER
    // =========================================================================

    private void pageHelp() {
        ui.addSection(content, ui.tr("What works where", "എന്തൊക്കെ എങ്ങനെ പ്രവർത്തിക്കും"),
                ui.tr("Honest capability labels — zero fake buttons", "വ്യാജ ബട്ടണുകളില്ലാത്ത സുതാര്യമായ വിവരങ്ങൾ"));
        ui.addInfoCard(content, ui.tr("No root needed", "Root വേണ്ട"),
                ui.tr("Wallpapers (photo, 8 gradients, custom generator, gallery export), Theme Store & OEM deep links, Font size, Brightness, Auto-brightness, Screen timeout, Auto-rotate, Battery %, 12/24h, Live Volume sliders, Haptics, Touch/Lock sounds, Ringtones, Theme inspector, Systemless module builder, Backup/Restore, Diagnostics & Package Scanner.",
                        "വാൾപേപ്പറുകൾ, തീം സ്റ്റോർ, ഫോണ്ട് സൈസ്, ബ്രൈറ്റ്‌നസ്, ടൈംഔട്ട്, ബാറ്ററി %, 12/24h, വോളിയം സ്ലൈഡറുകൾ, വൈബ്രേഷൻ, തീം ഇൻസ്പെക്ടർ, മൊഡ്യൂൾ ബിൽഡർ, ബാക്കപ്പ്, ഡയഗ്നോസ്റ്റിക്സ്."),
                ui.tr("Works now", "സജീവം"), ui.p.ok);
        ui.addInfoCard(content, "ADB / Shizuku (no root)",
                ui.tr("Grant WRITE_SECURE_SETTINGS once via Shizuku or PC ADB to unlock animation scales (0×–1.5×), disable window blurs lag-fix, 15 individual status bar icon toggles, clock seconds & stay awake.",
                        "ഒറ്റത്തവണ ADB/Shizuku വഴി അനുവാദം നൽകിയാൽ ആനിമേഷൻ വേഗത, ബ്ലർ ഓഫ്, സ്റ്റാറ്റസ് ബാർ ഐക്കൺ നിയന്ത്രണം എന്നിവ പ്രവർത്തിക്കും."),
                ui.tr("1-time unlock", "1-തവണ"), ui.p.accent);
        ui.addInfoCard(content, ui.tr("Root / OEM limits", "Root / സിസ്റ്റം പരിധികൾ"),
                ui.tr("DPI changes, dark mode CLI, overlay explorer, SystemUI restart & reboot need Root (or PC ADB). System fonts & silent icon packs stay owned by Theme Store / Launcher. LSPosed hook runs in safe verify-only mode.",
                        "DPI, ഓവർലേ ലിസ്റ്റ്, SystemUI റീസ്റ്റാർട്ട് എന്നിവയ്ക്ക് Root വേണം. സിസ്റ്റം ഫോണ്ടും ഐക്കൺ പാക്കും തീം സ്റ്റോർ വഴിയാണ്."),
                ui.tr("Honest", "വ്യക്തം"), ui.p.warn);

        // Diagnostics
        ui.addSection(content, ui.tr("Diagnostics & support report", "ഡയഗ്നോസ്റ്റിക്സ് റിപ്പോർട്ട്"), "");
        LinearLayout diagRow = ui.row();
        diagRow.addView(ui.button(ui.tr("Copy report", "റിപ്പോർട്ട് കോപ്പി"), true,
                v -> copyText("Rock Customizer diagnostics", buildDiagnostics())), ui.weight(2));
        diagRow.addView(ui.button(ui.tr("Share", "ഷെയർ"), false,
                v -> shareText("Rock Customizer diagnostics", buildDiagnostics())), ui.weight(2));
        content.addView(diagRow, ui.cardLp());
        ui.addInfoCard(content, ui.tr("Live report preview", "ലൈവ് റിപ്പോർട്ട്"), buildDiagnostics(),
                ui.tr("Live", "ലൈവ്"), ui.p.accent);

        // OPlus Package Scanner
        ui.addAction(content,
                (expandPackages ? "▾ " : "▸ ") + ui.tr("OPPO / realme / OnePlus package scanner", "പാക്കേജ് സ്കാനർ"),
                false, v -> { expandPackages = !expandPackages; render(true); });
        if (expandPackages) {
            List<DeviceCompatibility.PackageEntry> list = DeviceCompatibility.scanKnownPackages(this);
            LinearLayout pkgCard = ui.card(false);
            for (DeviceCompatibility.PackageEntry e : list) {
                LinearLayout row = ui.row();
                row.setPadding(0, ui.dp(6), 0, ui.dp(6));
                LinearLayout tx = ui.col();
                tx.addView(ui.tv(e.label, ui.ts(13), ui.p.text, true));
                tx.addView(ui.tv(e.packageName + (e.installed && !e.versionName.isEmpty() ? " • v" + e.versionName : ""),
                        ui.ts(10.5f), ui.p.muted, false));
                row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView badge = ui.softChip(e.installed ? "OK" : "—", e.installed ? ui.p.ok : ui.p.muted);
                if (e.installed) {
                    badge.setOnClickListener(v -> {
                        if (!DeviceCompatibility.launchPackage(this, e.packageName)) {
                            DeviceCompatibility.openAppInfo(this, e.packageName);
                        }
                    });
                }
                row.addView(badge);
                pkgCard.addView(row);
            }
            content.addView(pkgCard, ui.cardLp());
        }

        // Performance & battery advisor
        ui.addSection(content, ui.tr("Battery & lag-fix advisor", "ബാറ്ററി & ലാഗ് ഫിക്സ് നിർദ്ദേശങ്ങൾ"), "");
        StringBuilder tips = new StringBuilder();
        tips.append(BatteryOptimizationAdvisor.optimizationStatus(this)).append("\n\n");
        for (String tip : BatteryOptimizationAdvisor.recommendations(this)) {
            tips.append("• ").append(tip).append('\n');
        }
        ui.addInfoCard(content, ui.tr("Recommendations", "നിർദ്ദേശങ്ങൾ"), tips.toString().trim(),
                ui.tr("Safe", "സുരക്ഷിതം"), ui.p.ok);
        ui.addAction(content, ui.tr("App info / permissions", "ആപ്പ് ഇൻഫോ / പെർമിഷൻസ്"), false,
                v -> DeviceCompatibility.openAppInfo(this, getPackageName()));

        // Links
        ui.addSection(content, ui.tr("Project & updates", "പ്രൊജക്ട് & അപ്‌ഡേറ്റുകൾ"), "");
        ui.addTileRow(content,
                "GitHub Repo", "SayanthRock/Coloros-themes",
                v -> openUrl(REPO_URL),
                ui.tr("Releases", "റിലീസുകൾ"), ui.tr("Latest APK & module ZIPs", "പുതിയ APK & ZIP"),
                v -> openUrl(RELEASES_URL));
    }

    // =========================================================================
    // ACTIONS, PICKERS & DIALOGS
    // =========================================================================

    private void applyCurrentPreview(int flags) {
        String mode = prefs().getString("preview_mode", "preset");
        if ("photo".equals(mode)) {
            applyPhotoWallpaper(flags);
        } else if ("custom".equals(mode)) {
            applyBitmapWallpaper(prefs().getInt("custom_start", 0xFF0F4C81),
                    prefs().getInt("custom_end", 0xFF62E3A4),
                    prefs().getInt("custom_style", 0), flags, "Custom");
        } else {
            applyGradient(prefs().getInt("gradient", 0), flags);
        }
    }

    private void applyGradient(int g, int flags) {
        int idx = ContrastUtils.clampInt(g, 0, WallpaperStudio.PRESET_COLORS.length - 1);
        prefs().edit().putInt("gradient", idx).putString("preview_mode", "preset").apply();
        applyBitmapWallpaper(WallpaperStudio.PRESET_COLORS[idx][0],
                WallpaperStudio.PRESET_COLORS[idx][1], 0, flags, WallpaperStudio.PRESET_NAMES[idx]);
    }

    private void applyBitmapWallpaper(int start, int end, int style, int flags, String name) {
        toast(ui.tr("Applying wallpaper…", "വാൾപേപ്പർ സെറ്റ് ചെയ്യുന്നു…"));
        new Thread(() -> {
            String msg;
            try {
                int[] sz = WallpaperStudio.screenSize(this);
                Bitmap bmp = WallpaperStudio.renderGradient(sz[0], sz[1], start, end, style);
                WallpaperStudio.applyWallpaper(this, bmp, flags);
                bmp.recycle();
                msg = name + " wallpaper applied!";
            } catch (Exception e) {
                msg = "Wallpaper failed: " + e.getMessage();
            }
            final String out = msg;
            runOnUiThread(() -> { toast(out); render(true); });
        }).start();
    }

    private void applyPhotoWallpaper(int flags) {
        String uriStr = prefs().getString("photo_uri", null);
        if (uriStr == null) { pickImage(); return; }
        toast(ui.tr("Processing & applying photo…", "ഫോട്ടോ പ്രോസസ്സ് ചെയ്യുന്നു…"));
        new Thread(() -> {
            String msg;
            try {
                int[] sz = WallpaperStudio.screenSize(this);
                Bitmap bmp = WallpaperStudio.decodeSafePhoto(this, Uri.parse(uriStr), sz[0], sz[1]);
                WallpaperStudio.applyWallpaper(this, bmp, flags);
                bmp.recycle();
                msg = "Photo wallpaper applied!";
            } catch (Exception e) {
                msg = "Photo failed: " + e.getMessage();
            }
            final String out = msg;
            runOnUiThread(() -> { toast(out); render(true); });
        }).start();
    }

    private void savePresetToGallery(int g) {
        int idx = ContrastUtils.clampInt(g, 0, WallpaperStudio.PRESET_COLORS.length - 1);
        saveGeneratedToGallery(WallpaperStudio.PRESET_COLORS[idx][0],
                WallpaperStudio.PRESET_COLORS[idx][1], 0,
                "rock_" + WallpaperStudio.PRESET_NAMES[idx].toLowerCase(Locale.US).replace(' ', '_'));
    }

    private void saveCustomToGallery(int start, int end, int style) {
        saveGeneratedToGallery(start, end, style, "rock_custom_" + System.currentTimeMillis() / 1000);
    }

    private void saveGeneratedToGallery(int start, int end, int style, String name) {
        new Thread(() -> {
            String msg;
            try {
                int[] sz = WallpaperStudio.screenSize(this);
                Bitmap bmp = WallpaperStudio.renderGradient(sz[0], sz[1], start, end, style);
                msg = WallpaperStudio.saveToGallery(this, bmp, name);
                bmp.recycle();
            } catch (Exception e) {
                msg = "Save failed: " + e.getMessage();
            }
            final String out = msg;
            runOnUiThread(() -> toast(out));
        }).start();
    }

    private void handleOutcome(SystemTweaks.Outcome outcome) {
        if (outcome.isOk()) {
            toast(outcome.message);
        } else if (outcome.status == SystemTweaks.Status.NEED_WRITE_SETTINGS) {
            new AlertDialog.Builder(this)
                    .setTitle(ui.tr("Permission required", "പെർമിഷൻ ആവശ്യമാണ്"))
                    .setMessage(outcome.message)
                    .setPositiveButton(ui.tr("Open Settings", "സെറ്റിംഗ്സ് തുറക്കൂ"), (d, w) -> requestWriteSettings())
                    .setNeutralButton(ui.tr("Copy ADB", "ADB കോപ്പി"), (d, w) -> copyText("ADB grant", RootEngine.grantWriteSettingsCmd(this)))
                    .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null)
                    .show();
        } else if (outcome.status == SystemTweaks.Status.NEED_SECURE_OR_ROOT) {
            showNeedsPowerDialog(null, outcome.adbCommand);
        } else {
            toast(outcome.message);
        }
    }

    private void showNeedsPowerDialog(String rootCmd, String adbCmd) {
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(ui.tr("Needs ADB/Shizuku or Root", "ADB/Shizuku അല്ലെങ്കിൽ Root വേണം"))
                .setMessage(ui.tr(
                        "Android restricts this setting to ADB/Shizuku (WRITE_SECURE_SETTINGS) or Root.\n\nCommand:\n",
                        "ഈ സെറ്റിംഗ്സിന് ADB/Shizuku അല്ലെങ്കിൽ Root വേണം.\n\nകമാൻഡ്:\n") + adbCmd)
                .setPositiveButton(ui.tr("Copy ADB command", "ADB കോപ്പി"), (d, w) -> copyText("ADB command", adbCmd))
                .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null);
        if (RootEngine.hasRootBinaryOrManager(this)) {
            b.setNeutralButton(ui.tr("Grant Root", "Root നൽകൂ"), (d, w) -> showRootPrompt());
        } else if (DeviceCompatibility.hasShizuku(this)) {
            b.setNeutralButton("Open Shizuku", (d, w) ->
                    DeviceCompatibility.launchPackage(this, DeviceCompatibility.SHIZUKU_PACKAGE));
        }
        b.show();
    }

    private void runRootOrCopy(String rootCmd, String title) {
        if (RootEngine.isRootGrantedCached()) {
            RootEngine.runAsync(rootCmd, title, res -> showResultDialog(title, res));
        } else {
            showNeedsPowerDialog(rootCmd, "adb shell " + rootCmd);
        }
    }

    private void showResultDialog(String title, RootEngine.Result res) {
        String text = "exit=" + res.exitCode + "\n\n" + res.output;
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(text)
                .setPositiveButton(ui.tr("Copy", "കോപ്പി"), (d, w) -> copyText(title, text))
                .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null)
                .show();
    }

    private void requestWriteSettings() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + getPackageName()));
        try {
            startActivity(intent);
            toast(ui.tr("Enable permission, then return", "ഓൺ ആക്കി തിരിച്ചു വരൂ"));
        } catch (ActivityNotFoundException e) {
            DeviceCompatibility.openAppInfo(this, getPackageName());
        }
    }

    private void pickImage() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("image/*");
        pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(pick, REQ_PICK_IMAGE); }
        catch (ActivityNotFoundException e) { toast(ui.tr("No image picker found", "ഗാലറി കണ്ടില്ല")); }
    }

    private void pickSound(int type) {
        if (!RootEngine.canWriteSettings(this) && !RootEngine.isRootGrantedCached()) {
            handleOutcome(new SystemTweaks.Outcome(SystemTweaks.Status.NEED_WRITE_SETTINGS,
                    ui.tr("Allow Modify system settings to change ringtones.", "റിംഗ്‌ടോൺ മാറ്റാൻ പെർമിഷൻ വേണം."),
                    RootEngine.grantWriteSettingsCmd(this)));
            return;
        }
        prefs().edit().putInt("sound_type", type).apply();
        Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                RingtoneManager.getActualDefaultRingtoneUri(this, type));
        try { startActivityForResult(intent, REQ_PICK_SOUND); }
        catch (ActivityNotFoundException e) { toast(ui.tr("Sound picker unavailable", "സൗണ്ട് പിക്കർ കണ്ടില്ല")); }
    }

    private void pickForResult(int req, String mime) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        try { startActivityForResult(intent, req); }
        catch (ActivityNotFoundException e) { toast(ui.tr("No file picker found", "ഫയൽ പിക്കർ കണ്ടില്ല")); }
    }

    private void createDoc(int req, String mime, String title) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_TITLE, title);
        try { startActivityForResult(intent, req); }
        catch (ActivityNotFoundException e) { toast(ui.tr("No file manager found", "ഫയൽ മാനേജർ കണ്ടില്ല")); }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_PICK_IMAGE) {
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (SecurityException ignored) { }
            prefs().edit().putString("photo_uri", uri.toString()).putString("preview_mode", "photo").apply();
            toast(ui.tr("Photo ready in preview — tap Home, Lock or Both", "പ്രിവ്യൂവിൽ വന്നു — Home/Lock/Both അമർത്തൂ"));
            render(true);
        } else if (requestCode == REQ_INSPECT_THEME) {
            toast(ui.tr("Inspecting package…", "പരിശോധിക്കുന്നു…"));
            new Thread(() -> {
                String rep = ThemePackageInspector.inspect(this, uri);
                prefs().edit().putString("theme_inspect", rep).apply();
                runOnUiThread(() -> {
                    new AlertDialog.Builder(this)
                            .setTitle(ui.tr("Package inspection", "പാക്കേജ് പരിശോധന"))
                            .setMessage(rep)
                            .setPositiveButton(ui.tr("Copy", "കോപ്പി"), (d, w) -> copyText("Theme report", rep))
                            .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null)
                            .show();
                    render(true);
                });
            }).start();
        } else if (requestCode == REQ_EXPORT_MODULE) {
            new Thread(() -> {
                String msg;
                ThemeModuleBuilder.ModuleConfig cfg = new ThemeModuleBuilder.ModuleConfig(
                        moduleNameDraft, moduleRefreshDraft, moduleAnimDraft, moduleBatteryDraft,
                        ContrastUtils.toHexRgb(ui.p.accent), ThemeTargetRegistry.selectedId(this),
                        moduleBlurOffDraft);
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out == null) throw new IllegalStateException("No output stream");
                    ThemeModuleBuilder.writeZip(out, cfg);
                    msg = ui.tr("Module ZIP exported! Flash in Magisk/KernelSU/APatch.", "മൊഡ്യൂൾ ZIP സേവ് ചെയ്തു!");
                } catch (Exception e) {
                    msg = "Module export failed: " + e.getMessage();
                }
                final String out = msg;
                runOnUiThread(() -> toast(out));
            }).start();
        } else if (requestCode == REQ_PICK_SOUND) {
            Uri picked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ? data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri.class)
                    : data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            int type = prefs().getInt("sound_type", RingtoneManager.TYPE_RINGTONE);
            if (picked != null) {
                try {
                    RingtoneManager.setActualDefaultRingtoneUri(this, type, picked);
                    toast(ui.tr("Sound updated", "ശബ്ദം മാറ്റി"));
                } catch (Exception e) {
                    toast("Failed: " + e.getMessage());
                }
            }
        } else if (requestCode == REQ_EXPORT_BACKUP) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("No output stream");
                out.write(BackupCodec.encode(captureCurrentSnapshot()).toString(2).getBytes(StandardCharsets.UTF_8));
                toast(ui.tr("Backup exported", "ബാക്കപ്പ് സേവ് ചെയ്തു"));
            } catch (Exception e) {
                toast("Export failed: " + e.getMessage());
            }
        } else if (requestCode == REQ_IMPORT_BACKUP) {
            try (InputStream in = getContentResolver().openInputStream(uri);
                 BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                BackupCodec.Snapshot s = BackupCodec.decode(sb.toString());
                applySnapshot(s);
            } catch (Exception e) {
                toast(ui.tr("Invalid backup file", "ശരിയായ ബാക്കപ്പ് ഫയലല്ല"));
            }
        } else if (requestCode == REQ_EXPORT_ADB) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("No output stream");
                out.write(RootEngine.buildAdbBatchScript(this, captureCurrentSnapshot())
                        .getBytes(StandardCharsets.UTF_8));
                toast(ui.tr("ADB script exported", "ADB സ്ക്രിപ്റ്റ് സേവ് ചെയ്തു"));
            } catch (Exception e) {
                toast("Export failed: " + e.getMessage());
            }
        }
    }

    private BackupCodec.Snapshot captureCurrentSnapshot() {
        BackupCodec.Snapshot s = new BackupCodec.Snapshot();
        s.accent = prefs().getInt("accent", 0);
        s.uiMode = prefs().getString("ui_mode", "dark");
        s.gradient = prefs().getInt("gradient", 0);
        s.customColorStart = prefs().getInt("custom_start", 0xFF0F4C81);
        s.customColorEnd = prefs().getInt("custom_end", 0xFF62E3A4);
        s.customStyle = prefs().getInt("custom_style", 0);
        s.easyMode = isEasy();
        s.language = prefs().getString("language", "en");
        s.themeTargetId = ThemeTargetRegistry.selectedId(this);
        s.fontScale = SystemTweaks.getFontScale(this);
        s.timeFormat = "24".equals(SystemTweaks.getTimeFormat(this)) ? "24" : "12";
        s.batteryPercent = SystemTweaks.getBatteryPercentState(this);
        s.screenTimeoutMs = SystemTweaks.getTimeoutMs(this);
        s.autoRotate = Settings.System.getInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        s.haptics = Settings.System.getInt(getContentResolver(), Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1;
        s.touchSounds = Settings.System.getInt(getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, 0) == 1;
        s.lockSounds = Settings.System.getInt(getContentResolver(), SystemTweaks.KEY_LOCKSCREEN_SOUNDS, 1) == 1;
        s.brightness = SystemTweaks.getBrightness(this);
        s.autoBrightness = SystemTweaks.isAutoBrightness(this);
        s.refreshRate = SystemTweaks.getPeakRefreshRate(this);
        s.animationScale = SystemTweaks.safeGlobalString(getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, "");
        s.disableBlurs = SystemTweaks.safeGlobalInt(getContentResolver(), "disable_window_blurs", 0) == 1;
        s.iconBlacklist = SystemTweaks.getIconBlacklist(this);
        return s;
    }

    private void applySnapshot(BackupCodec.Snapshot s) {
        prefs().edit()
                .putInt("accent", s.accent)
                .putString("ui_mode", s.uiMode)
                .putInt("gradient", s.gradient)
                .putInt("custom_start", s.customColorStart)
                .putInt("custom_end", s.customColorEnd)
                .putInt("custom_style", s.customStyle)
                .putBoolean("easy_mode", s.easyMode)
                .putString("language", s.language)
                .apply();
        ThemeTargetRegistry.select(this, s.themeTargetId);
        SystemTweaks.putSystemFloat(this, Settings.System.FONT_SCALE, s.fontScale, "Font");
        SystemTweaks.putSystemString(this, Settings.System.TIME_12_24, s.timeFormat, "Time format");
        SystemTweaks.setBatteryPercent(this, s.batteryPercent);
        SystemTweaks.putSystemInt(this, Settings.System.SCREEN_OFF_TIMEOUT, s.screenTimeoutMs, "Timeout");
        SystemTweaks.putSystemInt(this, Settings.System.ACCELEROMETER_ROTATION, s.autoRotate ? 1 : 0, "Auto-rotate");
        SystemTweaks.putSystemInt(this, Settings.System.HAPTIC_FEEDBACK_ENABLED, s.haptics ? 1 : 0, "Haptics");
        SystemTweaks.putSystemInt(this, Settings.System.SOUND_EFFECTS_ENABLED, s.touchSounds ? 1 : 0, "Touch sounds");
        SystemTweaks.putSystemInt(this, SystemTweaks.KEY_LOCKSCREEN_SOUNDS, s.lockSounds ? 1 : 0, "Lock sounds");
        SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS_MODE,
                s.autoBrightness ? Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                        : Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, "Auto brightness");
        if (!s.autoBrightness) {
            SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS, s.brightness, "Brightness");
        }
        if (s.refreshRate > 0f) SystemTweaks.setRefreshRate(this, s.refreshRate);
        if (!s.animationScale.isEmpty()) SystemTweaks.setAllAnimations(this, s.animationScale);
        SystemTweaks.putGlobalInt(this, "disable_window_blurs", s.disableBlurs ? 1 : 0, "Window blurs");
        SystemTweaks.putSecureString(this, "icon_blacklist", s.iconBlacklist, "Icon blacklist");
        toast(ui.tr("Backup restored (applied where permissions allow)", "ബാക്കപ്പ് റീസ്റ്റോർ ചെയ്തു"));
        render(true);
    }

    private String buildDiagnostics() {
        return "Rock ColorOS Customizer v" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")\n"
                + DeviceCompatibility.supportReport(this)
                + "Access Level: " + RootEngine.accessBadge(this) + "\n"
                + "WRITE_SETTINGS: " + RootEngine.canWriteSettings(this) + "\n"
                + "WRITE_SECURE_SETTINGS: " + RootEngine.hasWriteSecureSettings(this) + "\n"
                + "Root Verified: " + RootEngine.isRootGrantedCached() + "\n"
                + "Font Scale: " + String.format(Locale.US, "%.2fx", SystemTweaks.getFontScale(this)) + "\n"
                + "Time Format: " + SystemTweaks.getTimeFormat(this) + "\n"
                + "Battery %: " + SystemTweaks.getBatteryPercentState(this) + "\n"
                + "Anim Scale: " + SystemTweaks.safeGlobalString(getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, "default") + "\n"
                + "Window Blurs Off: " + (SystemTweaks.safeGlobalInt(getContentResolver(), "disable_window_blurs", 0) == 1) + "\n"
                + "Icon Blacklist: " + (SystemTweaks.getIconBlacklist(this).isEmpty() ? "none" : SystemTweaks.getIconBlacklist(this)) + "\n"
                + "Theme Target: " + ThemeTargetRegistry.status(this);
    }

    private void confirm(String title, String message, Runnable onYes) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(ui.tr("Yes, do it", "അതെ"), (d, w) -> onYes.run())
                .setNegativeButton(ui.tr("Cancel", "റദ്ദാക്കൂ"), null)
                .show();
    }

    private void copyText(String label, String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, value));
            toast(ui.tr("Copied to clipboard", "കോപ്പി ചെയ്തു"));
        }
    }

    private void shareText(String subject, String value) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT, value);
        try { startActivity(Intent.createChooser(intent, subject)); }
        catch (ActivityNotFoundException e) { copyText(subject, value); }
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (ActivityNotFoundException e) { copyText("Link", url); }
    }

    private TextWatcher simpleWatcher(java.util.function.Consumer<String> onText) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { onText.accept(s == null ? "" : s.toString()); }
        };
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
