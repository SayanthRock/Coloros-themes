package com.sayanthrock.colorosthemes.lsposed;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.NotificationManager;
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
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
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
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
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
 * Rock ColorOS Customizer v3.3.1 — standalone toolkit for OPPO (ColorOS),
 * realme (realme UI), OnePlus (OxygenOS), and Android 8–17 devices.
 *
 * Tabs:
 *   0 Home   — Hero, active logo, capabilities, quick studio, live gauges, OEM shortcuts
 *   1 Theme  — Store (8 packs, My Themes, Theme Mix), Wallpaper Blur Studio, .theme Builder & Import
 *   2 Icons  — Live 6-Logo Switcher (incl. Wine Velvet) + No-Root Custom Icon Studio (8 styles incl. Gallery Photo)
 *   3 Tweaks — Dual-path display, smoothness, status bar icon blacklist, live volume sliders & haptics
 *   4 Power  — Sub-tabs: Root & Backup | Device Center | Diagnostics & Help
 */
public class MainActivity extends Activity {

    private static final int REQ_PICK_IMAGE = 3101;
    private static final int REQ_EXPORT_BACKUP = 3102;
    private static final int REQ_IMPORT_BACKUP = 3103;
    private static final int REQ_INSPECT_THEME = 3104;
    private static final int REQ_EXPORT_MODULE = 3105;
    private static final int REQ_PICK_SOUND = 3106;
    private static final int REQ_EXPORT_ADB = 3107;
    private static final int REQ_EXPORT_THEME = 3108;
    private static final int REQ_PICK_ICON_IMAGE = 3109;
    private static final int REQ_PICK_ABOUT_IMAGE = 3110;

    private static final String PREFS = "rock_customizer_v3";
    private static final String REPO_URL = "https://github.com/SayanthRock/Coloros-themes";
    private static final String RELEASES_URL = "https://github.com/SayanthRock/Coloros-themes/releases";

    private static final int[] TAB_ICON_RES = {
            R.drawable.ic_tab_home,
            R.drawable.ic_tab_theme,
            R.drawable.ic_tab_icons,
            R.drawable.ic_tab_tweaks,
            R.drawable.ic_tab_power
    };

    private static final int[] CUSTOM_SWATCHES = {
            0xFF0E1117, 0xFF210710, 0xFF5E172E, 0xFF0F4C81,
            0xFF0B2E26, 0xFF4A1942, 0xFFE2B884, 0xFFD94E73,
            0xFF62E3A4, 0xFF5C9DFF, 0xFFA78BFA, 0xFFF8FAFC
    };

    private int currentTab = 0;
    private int themeSubTab = 0; // 0 = Store, 1 = Wallpaper & Blur, 2 = Builder & Style
    private int powerSubTab = 0; // 0 = Root & Backup, 1 = Device, 2 = Diagnostics & Help
    private int insetTop = 0;
    private int insetBottom = 0;

    private LinearLayout shell;
    private LinearLayout headerWrap;
    private ScrollView scrollView;
    private LinearLayout content;
    private LinearLayout navWrap;
    private UiKit ui;

    // Transient UI state preserved across refreshes
    private boolean expandIcons = false;
    private boolean expandPackages = false;
    private boolean previewHomeMode = true;
    private String savedRootCmd = "";
    private String moduleNameDraft = "Rock ColorOS Tweaks";
    private String moduleRefreshDraft = "auto";
    private String moduleAnimDraft = "fast";
    private String moduleBatteryDraft = "balanced";
    private boolean moduleBlurOffDraft = false;
    private ThemePackCodec.ThemePack pendingExportPack = null;

    // Wallpaper studio preview cache
    private Bitmap rawPreviewBmp = null;
    private String rawPreviewKey = "";
    private Bitmap effectPreviewBmp = null;
    private String effectPreviewKey = "";
    private boolean usingLiveWallpaperBmp = false;

    // Custom Icon Studio state
    private List<IconStudio.AppEntry> installedApps = null;
    private IconStudio.AppEntry selectedApp = null;
    private String customIconLabel = "Rock App";
    private int customIconShape = 0;
    private int customIconStyle = 0;
    private int customIconBg = 0xFF5E172E; // Wine default showcase
    private int customIconFg = 0xFFF5D7BC;
    private ImageView iconPreviewView = null;
    private Bitmap customIconPhoto = null;
    private Bitmap aboutPhoto = null;
    private int mixWallpaperIndex = 0;
    private int mixIconIndex = 1;

    private SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }
    private boolean isMl() { return "ml".equals(prefs().getString("language", "en")); }
    private boolean isEasy() { return prefs().getBoolean("easy_mode", false); }

    private int blurPct() { return prefs().getInt("blur_pct", 0); }
    private int dimPct() { return prefs().getInt("dim_pct", 0); }
    private int satPct() { return prefs().getInt("sat_pct", 100); }
    private boolean blurVig() { return prefs().getBoolean("blur_vignette", false); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            currentTab = savedInstanceState.getInt("tab", 0);
            themeSubTab = savedInstanceState.getInt("theme_sub", 0);
            powerSubTab = savedInstanceState.getInt("power_sub", 0);
            savedRootCmd = savedInstanceState.getString("root_cmd", "");
        }
        SystemTweaks.saveOriginalSnapshotIfMissing(this);
        buildScaffold();
        render(false, false);

        if (RootEngine.hasRootBinaryOrManager(this) && !RootEngine.isRootChecked()) {
            if (prefs().getBoolean("auto_probe_root", false)) {
                RootEngine.probeRootAsync(res -> render(true, false));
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
        outState.putInt("theme_sub", themeSubTab);
        outState.putInt("power_sub", powerSubTab);
        outState.putString("root_cmd", savedRootCmd);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (shell != null) render(true, false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        recycleIfSafe(rawPreviewBmp);
        recycleIfSafe(effectPreviewBmp);
        rawPreviewBmp = null;
        effectPreviewBmp = null;
    }

    private void recycleIfSafe(Bitmap b) {
        if (b != null && !b.isRecycled()) b.recycle();
    }

    private void showRootPrompt() {
        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Root manager detected", "Root മാനേജർ കണ്ടെത്തി"))
                .setMessage(ui.tr(
                        "Grant root access to unlock DPI, systemless overlays, SystemUI restart, and one-tap permission setup. Everything else works without root.",
                        "DPI, systemless overlays, SystemUI restart എന്നിവയ്ക്ക് root allow ചെയ്യൂ. Root ഇല്ലെങ്കിലും ബാക്കി എല്ലാം പ്രവർത്തിക്കും."))
                .setPositiveButton(ui.tr("Allow & verify", "Allow ചെയ്യൂ"), (d, w) -> {
                    prefs().edit().putBoolean("auto_probe_root", true).apply();
                    RootEngine.runAsync("id", "Root check", res -> {
                        if (res.isOk() && res.output.contains("uid=0")) toast(ui.tr("Root active!", "Root സജീവമാണ്!"));
                        else toast(ui.tr("Root not granted — using no-root mode", "Root അനുവദിച്ചില്ല — no-root mode"));
                        render(true, false);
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
        content.setPadding(padH, ui.dp(4), padH, ui.dp(20));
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
        int accent = prefs().getInt("accent", 1); // Wine Velvet default showcase!
        return new UiKit(this, new UiKit.Palette(mode, sysDark, accent), isEasy(), isMl());
    }

    private void render(boolean keepScroll, boolean animateTab) {
        final int prevY = keepScroll ? scrollView.getScrollY() : 0;
        ui = makeUi();
        applySystemBarAppearance(ui.p);
        shell.setBackground(ui.ambientBg());
        headerWrap.setBackgroundColor(0x00000000);
        navWrap.setBackgroundColor(0x00000000);
        applyInsets();

        renderHeader();
        iconPreviewView = null;
        content.removeAllViews();
        if (currentTab == 0) pageHome();
        else if (currentTab == 1) pageTheme();
        else if (currentTab == 2) pageIcons();
        else if (currentTab == 3) pageTweaks();
        else pagePowerHub();
        renderBottomNav();

        if (animateTab) {
            content.setAlpha(0f);
            content.setTranslationY(ui.dp(12));
            content.animate().alpha(1f).translationY(0f).setDuration(200).start();
        }
        scrollView.post(() -> scrollView.scrollTo(0, keepScroll ? prevY : 0));
    }

    private void switchTab(int target) {
        if (currentTab == target) return;
        currentTab = target;
        render(false, true);
    }

    private IconStudio.AppLogo currentLogo() {
        String alias = IconStudio.activeLogoAlias(this);
        for (IconStudio.AppLogo l : IconStudio.LOGOS) {
            if (l.aliasName.equals(alias)) return l;
        }
        return IconStudio.LOGOS[0];
    }

    private void renderHeader() {
        headerWrap.removeAllViews();
        LinearLayout bar = ui.row();
        ImageView logoIv = new ImageView(this);
        logoIv.setImageResource(currentLogo().mipmapRes);
        logoIv.setClipToOutline(true);
        logoIv.setBackground(ui.rounded(0x00000000, 12, ui.p.border));
        logoIv.setOnClickListener(v -> switchTab(2));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ui.dp(38), ui.dp(38));
        ilp.setMargins(0, 0, ui.dp(11), 0);
        bar.addView(logoIv, ilp);

        LinearLayout titles = ui.col();
        TextView title = ui.tv("Rock Customizer", ui.ts(20), ui.p.text, true);
        title.setLetterSpacing(-0.02f);
        titles.addView(title);
        TextView sub = ui.tv(DeviceCompatibility.marketName() + " • " + DeviceCompatibility.skinLabel(),
                ui.ts(11), ui.p.muted, false);
        sub.setPadding(0, ui.dp(2), ui.dp(8), 0);
        titles.addView(sub);
        bar.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));

        String modeLabel = RootEngine.accessBadge(this);
        int modeTint = RootEngine.isRootGrantedCached() ? ui.p.ok
                : (RootEngine.hasWriteSecureSettings(this) ? ui.p.accent : ui.p.muted);
        TextView statusPill = ui.softChip(modeLabel, modeTint);
        statusPill.setOnClickListener(v -> switchTab(4));
        bar.addView(statusPill);
        headerWrap.addView(bar, ui.wrap());
    }

    private void renderBottomNav() {
        navWrap.removeAllViews();
        String[] labels = {
                ui.tr("Home", "ഹോം"),
                ui.tr("Theme", "തീം"),
                ui.tr("Icons", "ഐക്കൺ"),
                ui.tr("Tweaks", "ട്വീക്സ്"),
                ui.tr("Power", "പവർ")
        };
        LinearLayout dock = ui.row();
        dock.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(6));
        dock.setBackground(ui.rounded(ui.p.navBg, 999, ui.p.border));
        dock.setElevation(ui.dp(10));
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean active = currentTab == i;
            LinearLayout item = ui.col();
            item.setGravity(Gravity.CENTER);
            item.setPadding(ui.dp(4), ui.dp(7), ui.dp(4), ui.dp(7));
            if (active) {
                item.setBackground(ui.rounded(ContrastUtils.withAlpha(ui.p.accent, ui.p.dark ? 0x33 : 0x24),
                        999, ContrastUtils.withAlpha(ui.p.accent, 0x77)));
            }
            item.addView(ui.vectorIcon(TAB_ICON_RES[i], 20, active ? ui.p.accent : ui.p.muted));
            TextView lbl = ui.tv(labels[i], ui.ts(10), active ? ui.p.text : ui.p.muted, active);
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
        int g = ContrastUtils.clampInt(prefs().getInt("gradient", 1), 0, WallpaperStudio.PRESET_COLORS.length - 1);
        LinearLayout hero = ui.col();
        hero.setPadding(ui.dp(20), ui.dp(20), ui.dp(20), ui.dp(18));
        hero.setBackground(ui.gradientBox(WallpaperStudio.PRESET_COLORS[g][0],
                WallpaperStudio.PRESET_COLORS[g][1], 28, 0x33FFFFFF));
        hero.setElevation(ui.dp(6));

        LinearLayout heroTop = ui.row();
        heroTop.addView(ui.chip(DeviceCompatibility.isOplusFamilyDevice()
                ? ui.tr("ColorOS Family", "OPlus കണ്ടെത്തി") : "Android", 0x38FFFFFF, 0xFFFFFFFF));
        heroTop.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        heroTop.addView(ui.chip("v" + BuildConfig.VERSION_NAME.replace("-debug", "") + " • Free", 0x38000000, 0xFFFFFFFF));
        hero.addView(heroTop);

        TextView heroTitle = ui.tv(ui.tr("Craft your own UI.", "നിങ്ങളുടെ ഫോൺ, നിങ്ങളുടെ ശൈലി."),
                ui.ts(24), 0xFFFFFFFF, true);
        heroTitle.setLetterSpacing(-0.025f);
        heroTitle.setPadding(0, ui.dp(16), 0, ui.dp(6));
        hero.addView(heroTitle);
        hero.addView(ui.body(ui.tr(
                "Blurred frosted wallpapers, 6 switchable app logos including Wine Velvet, custom no-root home icons, and real system tweaks.",
                "ബ്ലർ ചെയ്ത വാൾപേപ്പറുകൾ, Wine Velvet ഉൾപ്പെടെ 6 ആപ്പ് ലോഗോകൾ, കസ്റ്റം ഐക്കൺ സ്റ്റുഡിയോ, യഥാർത്ഥ സിസ്റ്റം ട്വീക്കുകൾ."),
                0xECFFFFFF));

        LinearLayout heroBtns = ui.row();
        heroBtns.setPadding(0, ui.dp(14), 0, 0);
        Button bBlur = ui.button(ui.tr("Blur Wallpaper", "ബ്ലർ വാൾപേപ്പർ"), true, v -> switchTab(1));
        bBlur.setBackground(ui.rippleBg(0xFFFFFFFF, 16, 0));
        bBlur.setTextColor(0xFF14161D);
        Button bIcons = ui.button(ui.tr("Icon Studio", "ഐക്കൺ സ്റ്റുഡിയോ"), false, v -> switchTab(2));
        bIcons.setTextColor(0xFFFFFFFF);
        bIcons.setBackground(ui.rippleBg(0x3D000000, 16, 0x66FFFFFF));
        heroBtns.addView(bBlur, ui.weight(3));
        heroBtns.addView(bIcons, ui.weight(3));
        hero.addView(heroBtns);
        content.addView(hero, ui.cardLp());

        // Active tier chips
        ui.addSection(content, ui.tr("Active access tiers", "സജീവമായ മോഡുകൾ"),
                ui.tr("Every option works honestly with what you grant", "യഥാർത്ഥ പെർമിഷൻ അടിസ്ഥാനമാക്കി"));
        LinearLayout capRow = ui.row();
        capRow.addView(statusCap(ui.tr("Basic", "ബേസിക്"), true), ui.weight(2));
        capRow.addView(statusCap(ui.tr("Write", "റൈറ്റ്"), RootEngine.canWriteSettings(this)), ui.weight(2));
        capRow.addView(statusCap("ADB", RootEngine.hasWriteSecureSettings(this)), ui.weight(2));
        capRow.addView(statusCap("Root", RootEngine.isRootGrantedCached()), ui.weight(2));
        content.addView(capRow, ui.cardLp());

        // Quick studio grid
        ui.addSection(content, ui.tr("Studio shortcuts", "സ്റ്റുഡിയോ"), "");
        ui.addTileRow(content,
                ui.tr("Blur & Wallpaper", "ബ്ലർ & വാൾപേപ്പർ"),
                ui.tr("Frosted Home + Crisp Lock in 1 tap", "ബ്ലർ ഹോം + ക്രിസ്പ് ലോക്ക്"),
                v -> switchTab(1),
                ui.tr("Logos & Icons", "ലോഗോ & ഐക്കൺ"),
                ui.tr("Switch logo + pin custom icons", "6 ലോഗോ + കസ്റ്റം ഐക്കണുകൾ"),
                v -> switchTab(2));
        ui.addTileRow(content,
                ui.tr("Display & Sound", "ഡിസ്‌പ്ലേ & ശബ്ദം"),
                ui.tr("Hz, animations, status bar & volumes", "Hz, വേഗത, സ്റ്റാറ്റസ് ബാർ"),
                v -> switchTab(3),
                ui.tr("Theme Store", "തീം സ്റ്റോർ"),
                ui.tr("Official ColorOS / realme / OnePlus", "തീം, ഫോണ്ട്, AOD"),
                v -> DeviceCompatibility.openThemeStore(this));

        // Live hardware gauges
        ui.addSection(content, ui.tr("Device health", "ഫോൺ ആരോഗ്യം"),
                ui.tr("Live hardware metrics", "ലൈവ് ഹാർഡ്‌വെയർ വിവരങ്ങൾ"));
        LinearLayout healthCard = ui.card(false);
        addLiveHealthGauges(healthCard);
        content.addView(healthCard, ui.cardLp());

        // Brand settings shortcuts
        ui.addSection(content, ui.tr("OPPO / realme / OnePlus surfaces", "സിസ്റ്റം ഷോർട്ട്‌കട്ടുകൾ"), "");
        ui.addTileRow(content,
                ui.tr("Personalizations", "പേഴ്‌സണലൈസേഷൻ"),
                ui.tr("Icons, colors & quick tiles", "ഐക്കണുകൾ, നിറങ്ങൾ"),
                v -> DeviceCompatibility.openPersonalizations(this),
                ui.tr("Always-On Display", "Always-On Display"),
                ui.tr("Lock clock & AOD styles", "ലോക്ക് ക്ലോക്ക് & AOD"),
                v -> DeviceCompatibility.openAodSettings(this));
        ui.addTileRow(content,
                ui.tr("Status Bar", "സ്റ്റാറ്റസ് ബാർ"),
                ui.tr("Battery icon & network speed", "ബാറ്ററി & വേഗത"),
                v -> DeviceCompatibility.openStatusBarSettings(this),
                ui.tr("Battery & Nav", "ബാറ്ററി & ജെസ്റ്റർ"),
                ui.tr("Power & standby controls", "പവർ നിയന്ത്രണം"),
                v -> DeviceCompatibility.openBatterySettings(this));

        // Reading & language grouped card
        ui.addSection(content, ui.tr("Accessibility & language", "വായനയും ഭാഷയും"), "");
        ui.addSwitchCard(content,
                ui.tr("Easy mode", "ഈസി മോഡ്"),
                ui.tr("Larger text across the entire app", "ആപ്പിൽ വലിയ അക്ഷരങ്ങൾ"),
                isEasy(), "", ui.p.accent, checked -> {
                    prefs().edit().putBoolean("easy_mode", checked).apply();
                    render(true, false);
                });
        LinearLayout langCard = ui.card(false);
        langCard.addView(ui.tv(ui.tr("Language / ഭാഷ", "ആപ്പ് ഭാഷ"), ui.ts(14), ui.p.text, true));
        LinearLayout langRow = ui.row();
        langRow.setPadding(0, ui.dp(10), 0, 0);
        langRow.addView(ui.pillBtn("English", !isMl(), v -> {
            prefs().edit().putString("language", "en").apply();
            render(true, false);
        }), ui.weight(3));
        langRow.addView(ui.pillBtn("മലയാളം", isMl(), v -> {
            prefs().edit().putString("language", "ml").apply();
            render(true, false);
        }), ui.weight(3));
        langCard.addView(langRow);
        content.addView(langCard, ui.cardLp());
    }

    private TextView statusCap(String label, boolean active) {
        TextView chip = ui.softChip((active ? "✓ " : "○ ") + label, active ? ui.p.ok : ui.p.muted);
        chip.setOnClickListener(v -> switchTab(4));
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
        parent.addView(ui.tv(
                getResources().getDisplayMetrics().widthPixels + "×"
                        + getResources().getDisplayMetrics().heightPixels
                        + " • " + getResources().getDisplayMetrics().densityDpi + " dpi"
                        + (activeHz > 0 ? " • " + activeHz + " Hz" : "")
                        + (hzList.isEmpty() ? "" : " " + hzList),
                ui.ts(11), ui.p.muted, false));
    }

    // =========================================================================
    // TAB 1 — COMPLETE IN-APP THEME CENTER (Store | Wallpaper | Builder)
    // =========================================================================

    private void pageTheme() {
        LinearLayout subTabs = ui.row();
        subTabs.addView(ui.pillBtn(ui.tr("Store", "സ്റ്റോർ"), themeSubTab == 0, v -> {
            themeSubTab = 0;
            render(false, true);
        }), ui.weight(2));
        subTabs.addView(ui.pillBtn(ui.tr("Wallpaper", "വാൾപേപ്പർ"), themeSubTab == 1, v -> {
            themeSubTab = 1;
            render(false, true);
        }), ui.weight(2));
        subTabs.addView(ui.pillBtn(ui.tr("Builder", "ബിൽഡർ"), themeSubTab == 2, v -> {
            themeSubTab = 2;
            render(false, true);
        }), ui.weight(2));
        content.addView(subTabs, ui.cardLp());

        if (themeSubTab == 0) pageThemeStore();
        else if (themeSubTab == 1) pageWallpaperStudio();
        else pageThemeBuilder();
    }

    private void pageThemeStore() {
        // Quick Store Actions (Save Current + Import any .theme)
        LinearLayout topActs = ui.row();
        topActs.addView(ui.button(ui.tr("Save my theme", "എന്റെ തീം സേവ്"), true,
                v -> showSaveThemeDialog()), ui.weight(3));
        topActs.addView(ui.button(ui.tr("Import .theme", ".theme ഇംപോർട്ട്"), false,
                v -> pickForResult(REQ_INSPECT_THEME, "*/*")), ui.weight(3));
        content.addView(topActs, ui.cardLp());

        // Customer's Saved Themes
        List<ThemePackCodec.ThemePack> saved = MyThemesStore.list(this);
        if (!saved.isEmpty()) {
            ui.addSection(content, ui.tr("My saved themes (" + saved.size() + ")",
                    "സേവ് ചെയ്ത തീമുകൾ (" + saved.size() + ")"),
                    ui.tr("Apply, export .theme, or share with any customer", "ഒറ്റ ടാപ്പിൽ പ്രയോഗിക്കാം / ഷെയർ ചെയ്യാം"));
            for (ThemePackCodec.ThemePack pack : saved) {
                content.addView(themePackCard(pack, false), ui.cardLp());
            }
        }

        // Mix my own themes: wallpaper/UI from one, icons/logo from another.
        // Own/saved/built-in packs only — paid Theme Store themes are never edited or bypassed.
        ui.addSection(content, ui.tr("Mix my themes", "എന്റെ themes mix ചെയ്യുക"),
                ui.tr("Wallpaper & UI from one theme, icons & logo from another — your own themes only",
                        "ഒരു theme-ന്റെ wallpaper, മറ്റൊന്നിന്റെ icons — സ്വന്തം themes മാത്രം"));
        LinearLayout mix = ui.card(true);
        java.util.List<ThemePackCodec.ThemePack> mixPacks = mixablePacks();
        ThemePackCodec.ThemePack mixWall = mixPacks.get(Math.floorMod(mixWallpaperIndex, mixPacks.size()));
        ThemePackCodec.ThemePack mixIcon = mixPacks.get(Math.floorMod(mixIconIndex, mixPacks.size()));
        mix.addView(ui.button(ui.tr("Wallpaper & UI: ", "Wallpaper & UI: ") + mixWall.name, false, v -> {
            mixWallpaperIndex++;
            render(true, false);
        }));
        mix.addView(ui.spacer(8));
        mix.addView(ui.button(ui.tr("Icons & logo: ", "Icons & logo: ") + mixIcon.name, false, v -> {
            mixIconIndex++;
            render(true, false);
        }));
        mix.addView(ui.spacer(8));
        LinearLayout mixActs = ui.row();
        mixActs.addView(ui.pillBtn(ui.tr("Check mix", "പരിശോധിക്കുക"), false,
                v -> showMixCheck(mixWall, mixIcon)), ui.weight(2));
        mixActs.addView(ui.pillBtn(ui.tr("Apply mix", "Mix പ്രയോഗിക്കുക"), true,
                v -> applyThemePack(mixedPack(mixWall, mixIcon))), ui.weight(2));
        mixActs.addView(ui.pillBtn(ui.tr("Save mix", "Mix സേവ്"), false, v -> {
            MyThemesStore.save(this, mixedPack(mixWall, mixIcon));
            toast(ui.tr("Mixed theme saved in My themes", "Mixed theme സേവ് ചെയ്തു"));
            render(true, false);
        }), ui.weight(2));
        mix.addView(mixActs);
        mix.addView(ui.tv(ui.tr("Tap a name to change it. Official Theme Store themes stay in Theme Store; paid themes are not edited, copied or bypassed here.",
                "പേര് തൊട്ടാൽ മാറും. Paid Theme Store themes ഇവിടെ edit/bypass ചെയ്യില്ല."),
                ui.ts(11), ui.p.muted, false));
        content.addView(mix, ui.cardLp());

        // Built-in Complete Theme Store (8 Flagship Packs)
        ui.addSection(content, ui.tr("Theme Store — All inside this app", "തീം സ്റ്റോർ — എല്ലാം ഈ ആപ്പിൽ"),
                ui.tr("One tap applies Lock wallpaper, blurred Home wallpaper, UI colors, accent & matching app logo (no root needed)",
                        "ലോക്ക്, ബ്ലർ ഹോം വാൾപേപ്പർ, നിറം, ആപ്പ് ലോഗോ എല്ലാം ഒറ്റ ടാപ്പിൽ മാറും"));
        for (ThemePackCodec.ThemePack pack : ThemeLibrary.allBuiltIn()) {
            content.addView(themePackCard(pack, true), ui.cardLp());
        }

        ui.addInfoCard(content, ui.tr("Honest OEM note", "കുറിപ്പ്"),
                ui.tr("Everything inside Rock Customizer, wallpapers, blurred Home pairs, app logos, pinned custom home icons, and exported .theme packs works 100% inside this app without root. System-wide fonts & Theme Store icon packages can still be opened from the Icons / Tweaks tabs or exported as a systemless module in Builder.",
                        "വാൾപേപ്പർ, ബ്ലർ ഹോം, ആപ്പ് ലോഗോ, കസ്റ്റം ഐക്കൺ, .theme എക്സ്പോർട്ട്/ഇംപോർട്ട് എല്ലാം root ഇല്ലാതെ ഈ ആപ്പിൽ തന്നെ ചെയ്യാം."),
                ui.tr("All-in-app", "ആപ്പിൽ"), ui.p.ok);
    }

    private LinearLayout themePackCard(ThemePackCodec.ThemePack pack, boolean builtIn) {
        LinearLayout c = ui.card(false);

        LinearLayout head = ui.row();
        // Dual Crisp/Blurred mini swatch
        LinearLayout dual = ui.row();
        dual.setPadding(0, 0, 0, 0);
        View leftSw = new View(this);
        leftSw.setBackground(ui.gradientBox(pack.gradientStart, pack.gradientEnd, 12, 0x33FFFFFF));
        dual.addView(leftSw, new LinearLayout.LayoutParams(ui.dp(34), ui.dp(54)));
        View rightSw = new View(this);
        int softA = ContrastUtils.blend(pack.gradientStart, pack.gradientEnd, 0.45f);
        int softB = ContrastUtils.blend(pack.gradientEnd, 0xFF0A0B0F, pack.dimPct / 100f);
        rightSw.setBackground(ui.gradientBox(softA, softB, 12, 0x33FFFFFF));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ui.dp(24), ui.dp(54));
        rlp.setMargins(ui.dp(4), 0, ui.dp(12), 0);
        dual.addView(rightSw, rlp);
        head.addView(dual);

        LinearLayout meta = ui.col();
        LinearLayout titleRow = ui.row();
        titleRow.addView(ui.tv(pack.name, ui.ts(15.5f), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        titleRow.addView(ui.softChip(builtIn ? pack.uiMode.toUpperCase(Locale.US) : ui.tr("Saved", "സേവ്"),
                builtIn ? UiKit.ACCENT_COLORS[ContrastUtils.clampInt(pack.accentIndex, 0, UiKit.ACCENT_COLORS.length - 1)] : ui.p.ok));
        meta.addView(titleRow);

        TextView desc = ui.tv(pack.description, ui.ts(11.5f), ui.p.muted, false);
        desc.setPadding(0, ui.dp(4), 0, ui.dp(6));
        desc.setLineSpacing(ui.dp(1), 1.15f);
        meta.addView(desc);

        // Mini palette dots + metadata
        LinearLayout dots = ui.row();
        int[] swatches = {
                pack.gradientStart,
                pack.gradientEnd,
                UiKit.ACCENT_COLORS[ContrastUtils.clampInt(pack.accentIndex, 0, UiKit.ACCENT_COLORS.length - 1)],
                pack.iconBg
        };
        for (int sw : swatches) {
            View dot = new View(this);
            dot.setBackground(ui.rounded(sw, 999, 0x44FFFFFF));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ui.dp(13), ui.dp(13));
            dlp.setMargins(0, 0, ui.dp(5), 0);
            dots.addView(dot, dlp);
        }
        TextView info = ui.tv("Blur " + pack.blurPct + "% • by " + pack.author,
                ui.ts(10.5f), ui.p.muted, false);
        info.setPadding(ui.dp(4), 0, 0, 0);
        dots.addView(info);
        meta.addView(dots);

        head.addView(meta, new LinearLayout.LayoutParams(0, -2, 1f));
        c.addView(head);

        LinearLayout acts = ui.row();
        acts.setPadding(0, ui.dp(10), 0, 0);
        acts.addView(ui.pillBtn(ui.tr("Apply Theme", "പ്രയോഗിക്കുക"), true,
                v -> applyThemePack(pack)), ui.weight(3));
        acts.addView(ui.pillBtn(".theme", false,
                v -> exportThemePack(pack)), ui.weight(2));
        acts.addView(ui.pillBtn(ui.tr("Share", "ഷെയർ"), false,
                v -> shareThemePack(pack)), ui.weight(2));
        if (!builtIn) {
            acts.addView(ui.pillBtn("✕", false, v -> confirm(
                    ui.tr("Delete theme?", "തീം നീക്കം ചെയ്യണോ?"),
                    pack.name,
                    () -> {
                        MyThemesStore.delete(this, pack.id);
                        render(true, false);
                    })), ui.weight(1));
        }
        c.addView(acts);
        return c;
    }

    private ThemePackCodec.ThemePack buildPackFromCurrentState(String name, String author, String desc) {
        int g = ContrastUtils.clampInt(prefs().getInt("gradient", 1), 0, WallpaperStudio.PRESET_COLORS.length - 1);
        String mode = prefs().getString("preview_mode", "preset");
        int start = "custom".equals(mode) ? prefs().getInt("custom_start", 0xFF210710) : WallpaperStudio.PRESET_COLORS[g][0];
        int end = "custom".equals(mode) ? prefs().getInt("custom_end", 0xFFD94E73) : WallpaperStudio.PRESET_COLORS[g][1];
        int style = "custom".equals(mode) ? prefs().getInt("custom_style", 0) : 0;
        String id = ThemePackCodec.safeId(name) + "-" + (System.currentTimeMillis() % 10000);
        return new ThemePackCodec.ThemePack(
                id, name, author, desc,
                prefs().getString("ui_mode", "dark"),
                prefs().getInt("accent", 1),
                start, end, style,
                blurPct(), dimPct(), satPct(), blurVig(),
                currentLogo().aliasName,
                customIconShape, customIconStyle, customIconBg, customIconFg,
                false
        );
    }

    private void showSaveThemeDialog() {
        LinearLayout box = ui.col();
        int pad = ui.dp(16);
        box.setPadding(pad, ui.dp(8), pad, 0);
        EditText nameEt = new EditText(this);
        nameEt.setHint(ui.tr("Theme name (e.g. My Night Wine)", "തീമിന്റെ പേര്"));
        nameEt.setText("My Rock Theme");
        box.addView(nameEt, ui.wrap());
        EditText authorEt = new EditText(this);
        authorEt.setHint(ui.tr("Author name", "നിർമ്മാതാവിന്റെ പേര്"));
        authorEt.setText(prefs().getString("last_author", "Rock Customer"));
        box.addView(authorEt, ui.wrap());
        EditText descEt = new EditText(this);
        descEt.setHint(ui.tr("Short description", "വിവരണം"));
        descEt.setText("Custom wallpaper, blur, accent, logo & icon theme.");
        box.addView(descEt, ui.wrap());

        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Save current setup as theme", "ഇപ്പോഴത്തെ ശൈലി തീമായി സേവ് ചെയ്യൂ"))
                .setView(box)
                .setPositiveButton(ui.tr("Save", "സേവ്"), (d, w) -> {
                    String name = nameEt.getText().toString().trim();
                    String author = authorEt.getText().toString().trim();
                    String desc = descEt.getText().toString().trim();
                    prefs().edit().putString("last_author", author.isEmpty() ? "Rock Customer" : author).apply();
                    ThemePackCodec.ThemePack pack = buildPackFromCurrentState(name, author, desc);
                    MyThemesStore.save(this, pack);
                    toast(pack.name + ui.tr(" saved to My Themes!", " സേവ് ചെയ്തു!"));
                    render(true, false);
                })
                .setNegativeButton(ui.tr("Cancel", "റദ്ദാക്കൂ"), null)
                .show();
    }

    private java.util.List<ThemePackCodec.ThemePack> mixablePacks() {
        java.util.List<ThemePackCodec.ThemePack> all = new java.util.ArrayList<>(MyThemesStore.list(this));
        all.addAll(ThemeLibrary.allBuiltIn());
        return all;
    }

    private ThemePackCodec.ThemePack mixedPack(ThemePackCodec.ThemePack wall,
                                               ThemePackCodec.ThemePack icon) {
        return new ThemePackCodec.ThemePack(
                "mix-" + System.currentTimeMillis(),
                "Mix: " + wall.name + " + " + icon.name,
                "Rock Customer",
                "Mixed in Rock Customizer: wallpaper/UI from " + wall.name
                        + ", icons/logo from " + icon.name + ".",
                wall.uiMode, wall.accentIndex, wall.gradientStart, wall.gradientEnd,
                wall.gradientStyle, wall.blurPct, wall.dimPct, wall.satPct, wall.vignette,
                icon.logoAlias, icon.iconShape, icon.iconStyle, icon.iconBg, icon.iconFg,
                false);
    }

    private void showMixCheck(ThemePackCodec.ThemePack wall, ThemePackCodec.ThemePack icon) {
        String msg = ui.tr("Wallpaper & UI: ", "Wallpaper & UI: ") + wall.name + "\n"
                + ui.tr("Icons & logo: ", "Icons & logo: ") + icon.name + "\n"
                + ui.tr("Icon style: ", "Icon style: ")
                + IconStudio.SHAPE_NAMES[ContrastUtils.clampInt(icon.iconShape, 0, IconStudio.SHAPE_NAMES.length - 1)]
                + " / " + IconStudio.STYLE_NAMES[ContrastUtils.clampInt(icon.iconStyle, 0, IconStudio.STYLE_NAMES.length - 1)] + "\n"
                + ui.tr("Root needed: No\nPaid Theme Store content: not used",
                        "Root വേണ്ട\nPaid Theme Store content ഉപയോഗിക്കുന്നില്ല");
        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Mix check", "Mix പരിശോധന"))
                .setMessage(msg)
                .setPositiveButton(ui.tr("Apply mix", "Mix പ്രയോഗിക്കുക"),
                        (d, w) -> applyThemePack(mixedPack(wall, icon)))
                .setNegativeButton(ui.tr("Close", "അടയ്ക്കുക"), null)
                .show();
    }

    private void applyThemePack(ThemePackCodec.ThemePack pack) {
        usingLiveWallpaperBmp = false;
        rawPreviewKey = "";
        effectPreviewKey = "";
        prefs().edit()
                .putString("ui_mode", pack.uiMode)
                .putInt("accent", pack.accentIndex)
                .putString("preview_mode", "custom")
                .putInt("custom_start", pack.gradientStart)
                .putInt("custom_end", pack.gradientEnd)
                .putInt("custom_style", pack.gradientStyle)
                .putInt("blur_pct", pack.blurPct)
                .putInt("dim_pct", pack.dimPct)
                .putInt("sat_pct", pack.satPct)
                .putBoolean("blur_vignette", pack.vignette)
                .apply();
        customIconShape = pack.iconShape;
        customIconStyle = pack.iconStyle;
        customIconBg = pack.iconBg;
        customIconFg = pack.iconFg;
        IconStudio.switchAppLogo(this, pack.logoAlias);
        render(true, false);

        toast(ui.tr("Applying ", "പ്രയോഗിക്കുന്നു: ") + pack.name + "…");
        new Thread(() -> {
            String msg;
            try {
                int[] sz = WallpaperStudio.screenSize(this);
                Bitmap crisp = WallpaperStudio.renderGradient(sz[0], sz[1],
                        pack.gradientStart, pack.gradientEnd, pack.gradientStyle);
                Bitmap blurred = WallpaperStudio.applyEffects(crisp,
                        pack.blurPct, pack.dimPct, pack.satPct, pack.vignette);
                WallpaperStudio.applyWallpaper(this, crisp, WallpaperManager.FLAG_LOCK);
                WallpaperStudio.applyWallpaper(this, blurred, WallpaperManager.FLAG_SYSTEM);
                blurred.recycle();
                crisp.recycle();
                msg = pack.name + " applied — Lock, Blurred Home, Logo & UI updated!";
            } catch (Exception e) {
                msg = "UI & logo applied (wallpaper error: " + e.getMessage() + ")";
            }
            final String out = msg;
            runOnUiThread(() -> toast(out));
        }).start();
    }

    private void exportThemePack(ThemePackCodec.ThemePack pack) {
        pendingExportPack = pack;
        createDoc(REQ_EXPORT_THEME, "application/zip", ThemePackCodec.safeId(pack.name) + ".theme");
    }

    private void shareThemePack(ThemePackCodec.ThemePack pack) {
        toast(ui.tr("Packaging .theme file…", ".theme ഫയൽ തയ്യാറാക്കുന്നു…"));
        new Thread(() -> {
            try {
                int[] sz = WallpaperStudio.screenSize(this);
                Bitmap crisp = WallpaperStudio.renderGradient(sz[0], sz[1],
                        pack.gradientStart, pack.gradientEnd, pack.gradientStyle);
                Bitmap blurred = WallpaperStudio.applyEffects(crisp,
                        pack.blurPct, pack.dimPct, pack.satPct, pack.vignette);
                Bitmap preview = WallpaperStudio.renderGradient(360, 640,
                        pack.gradientStart, pack.gradientEnd, pack.gradientStyle);
                java.io.File outFile = new java.io.File(ThemeShareProvider.sharedDir(this),
                        ThemePackCodec.safeId(pack.name) + ".theme");
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile)) {
                    ThemePackageInspector.exportThemeArchive(fos, pack, crisp, blurred, preview);
                }
                crisp.recycle();
                blurred.recycle();
                preview.recycle();
                Uri shareUri = ThemeShareProvider.uriForFile(this, outFile);
                runOnUiThread(() -> {
                    Intent send = new Intent(Intent.ACTION_SEND)
                            .setType("application/zip")
                            .putExtra(Intent.EXTRA_STREAM, shareUri)
                            .putExtra(Intent.EXTRA_SUBJECT, pack.name + " (.theme)")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivity(Intent.createChooser(send, ui.tr("Share .theme pack", ".theme ഷെയർ ചെയ്യൂ")));
                    } catch (ActivityNotFoundException e) {
                        toast(ui.tr("No share app found — use .theme export", "ഷെയർ ആപ്പ് കണ്ടില്ല"));
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Share failed: " + e.getMessage()));
            }
        }).start();
    }

    private void pageWallpaperStudio() {
        int activeGrad = ContrastUtils.clampInt(prefs().getInt("gradient", 1), 0, WallpaperStudio.PRESET_COLORS.length - 1);
        int customStart = prefs().getInt("custom_start", 0xFF210710);
        int customEnd = prefs().getInt("custom_end", 0xFFD94E73);
        int customStyle = ContrastUtils.clampInt(prefs().getInt("custom_style", 0), 0, 2);
        String previewMode = prefs().getString("preview_mode", "preset");
        String photoUri = prefs().getString("photo_uri", null);
        int blur = blurPct(), dim = dimPct(), sat = satPct();
        boolean vig = blurVig();

        String rawKey = usingLiveWallpaperBmp ? "live"
                : (previewMode + "|" + activeGrad + "|" + customStart + "|" + customEnd + "|" + customStyle + "|" + photoUri);
        ensureRawPreview(rawKey, previewMode, activeGrad, customStart, customEnd, customStyle, photoUri);
        String effKey = rawKey + "|b" + blur + "|d" + dim + "|s" + sat + "|v" + vig;
        ensureEffectPreview(effKey, blur, dim, sat, vig);

        String cap = (blur > 0 ? "Blur " + blur + "% • " : "")
                + (usingLiveWallpaperBmp ? ui.tr("Current wallpaper", "ഇപ്പോഴത്തെ വാൾപേപ്പർ")
                : ("photo".equals(previewMode) ? ui.tr("Photo", "ഫോട്ടോ")
                : ("custom".equals(previewMode) ? ui.tr("Custom", "കസ്റ്റം")
                : WallpaperStudio.PRESET_NAMES[activeGrad])));

        LinearLayout prevCard = ui.card(true);
        prevCard.setGravity(Gravity.CENTER_HORIZONTAL);
        prevCard.addView(ui.phonePreview(effectPreviewBmp != null ? effectPreviewBmp : rawPreviewBmp, cap, previewHomeMode));

        LinearLayout pvSwitch = ui.row();
        pvSwitch.setPadding(0, ui.dp(12), 0, 0);
        pvSwitch.addView(ui.pillBtn(ui.tr("Lock view", "ലോക്ക്"), !previewHomeMode, v -> {
            previewHomeMode = false;
            render(true, false);
        }), ui.weight(2));
        pvSwitch.addView(ui.pillBtn(ui.tr("Home view", "ഹോം"), previewHomeMode, v -> {
            previewHomeMode = true;
            render(true, false);
        }), ui.weight(2));
        prevCard.addView(pvSwitch, ui.wrap());

        LinearLayout applyRow = ui.row();
        applyRow.setPadding(0, ui.dp(6), 0, 0);
        applyRow.addView(ui.pillBtn(ui.tr("Home", "ഹോം"), false, v -> applyEditedWallpaper(WallpaperManager.FLAG_SYSTEM)), ui.weight(2));
        applyRow.addView(ui.pillBtn(ui.tr("Lock", "ലോക്ക്"), false, v -> applyEditedWallpaper(WallpaperManager.FLAG_LOCK)), ui.weight(2));
        applyRow.addView(ui.pillBtn(ui.tr("Both", "രണ്ടും"), true, v -> applyEditedWallpaper(WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK)), ui.weight(2));
        applyRow.addView(ui.pillBtn(ui.tr("Save", "സേവ്"), false, v -> saveEditedWallpaper()), ui.weight(2));
        prevCard.addView(applyRow, ui.wrap());

        Button pairBtn = ui.button(ui.tr("Crisp Lock + Blurred Home (1 tap)", "ക്രിസ്പ് ലോക്ക് + ബ്ലർ ഹോം"),
                true, v -> applyCrispLockBlurredHome());
        LinearLayout.LayoutParams plp = ui.wrap();
        plp.setMargins(0, ui.dp(8), 0, 0);
        prevCard.addView(pairBtn, plp);
        content.addView(prevCard, ui.cardLp());

        ui.addSection(content, ui.tr("Wallpaper blur & glass studio", "വാൾപേപ്പർ ബ്ലർ സ്റ്റുഡിയോ"),
                ui.tr("Real multi-pass blur — zero root needed", "Root വേണ്ട — ഏത് ഫോട്ടോയും ബ്ലർ ചെയ്യാം"));
        LinearLayout fxCard = ui.card(false);
        ui.addSliderInline(fxCard, ui.tr("Blur strength", "ബ്ലർ അളവ്"), blur + "%", 100, blur,
                v -> v + "%", v -> {
                    prefs().edit().putInt("blur_pct", v).apply();
                    render(true, false);
                });
        fxCard.addView(ui.divider());
        ui.addSliderInline(fxCard, ui.tr("Dark scrim (icon clarity)", "ഇരുണ്ട തണൽ (Dim)"), dim + "%", 75, dim,
                v -> v + "%", v -> {
                    prefs().edit().putInt("dim_pct", v).apply();
                    render(true, false);
                });
        fxCard.addView(ui.divider());
        ui.addSliderInline(fxCard, ui.tr("Color vibrance", "നിറതീവ്രത"), sat + "%", 200, sat,
                v -> v + "%", v -> {
                    prefs().edit().putInt("sat_pct", v).apply();
                    render(true, false);
                });
        fxCard.addView(ui.divider());
        LinearLayout fxBtns = ui.row();
        fxBtns.addView(ui.pillBtn((vig ? "✓ " : "") + ui.tr("Vignette", "വിഗ്നെറ്റ്"), vig, v -> {
            prefs().edit().putBoolean("blur_vignette", !vig).apply();
            render(true, false);
        }), ui.weight(2));
        fxBtns.addView(ui.pillBtn(ui.tr("Reset effects", "റീസെറ്റ്"), false, v -> {
            prefs().edit().putInt("blur_pct", 0).putInt("dim_pct", 0).putInt("sat_pct", 100)
                    .putBoolean("blur_vignette", false).apply();
            render(true, false);
        }), ui.weight(2));
        fxCard.addView(fxBtns);
        content.addView(fxCard, ui.cardLp());

        ui.addSection(content, ui.tr("Image source", "വാൾപേപ്പർ ഉറവിടം"), "");
        LinearLayout srcRow = ui.row();
        srcRow.addView(ui.button(ui.tr("Pick photo", "ഫോട്ടോ"), true, v -> pickImage()), ui.weight(2));
        srcRow.addView(ui.button(ui.tr("Blur current", "ഇപ്പോഴത്തേത്"), false, v -> loadCurrentWallpaperForBlur()), ui.weight(2));
        srcRow.addView(ui.button(ui.tr("Clear", "നീക്കുക"), false, v -> confirm(
                ui.tr("Reset wallpaper?", "വാൾപേപ്പർ നീക്കണോ?"),
                ui.tr("Restores the system default wallpaper.", "സിസ്റ്റം ഡിഫോൾട്ട് തിരിച്ചു വരും."),
                () -> {
                    try { WallpaperManager.getInstance(this).clear(); toast(ui.tr("Cleared", "നീക്കി")); }
                    catch (Exception e) { toast("Failed: " + e.getMessage()); }
                })), ui.weight(2));
        content.addView(srcRow, ui.cardLp());

        ui.addSection(content, ui.tr("Curated palettes (10)", "ഗ്രേഡിയന്റ് വാൾപേപ്പറുകൾ (10)"), "");
        for (int i = 0; i < WallpaperStudio.PRESET_NAMES.length; i += 2) {
            LinearLayout r = ui.row();
            r.addView(gradientTile(i, previewMode, activeGrad), ui.weight(4));
            if (i + 1 < WallpaperStudio.PRESET_NAMES.length) {
                r.addView(gradientTile(i + 1, previewMode, activeGrad), ui.weight(4));
            } else {
                r.addView(new View(this), ui.weight(4));
            }
            LinearLayout.LayoutParams rlp = ui.wrap();
            rlp.setMargins(-ui.dp(4), 0, -ui.dp(4), ui.dp(6));
            content.addView(r, rlp);
        }

        ui.addSection(content, ui.tr("Custom 2-color studio", "കസ്റ്റം വാൾപേപ്പർ"), "");
        LinearLayout customCard = ui.card(false);
        customCard.addView(ui.tv(ui.tr("Color 1", "നിറം 1"), ui.ts(12), ui.p.muted, true));
        customCard.addView(colorSwatchRow(customStart, CUSTOM_SWATCHES, col -> {
            usingLiveWallpaperBmp = false;
            prefs().edit().putInt("custom_start", col).putString("preview_mode", "custom").apply();
            render(true, false);
        }));
        customCard.addView(ui.spacer(8));
        customCard.addView(ui.tv(ui.tr("Color 2", "നിറം 2"), ui.ts(12), ui.p.muted, true));
        customCard.addView(colorSwatchRow(customEnd, CUSTOM_SWATCHES, col -> {
            usingLiveWallpaperBmp = false;
            prefs().edit().putInt("custom_end", col).putString("preview_mode", "custom").apply();
            render(true, false);
        }));
        customCard.addView(ui.spacer(8));
        LinearLayout styleRow = ui.row();
        for (int i = 0; i < WallpaperStudio.STYLE_NAMES.length; i++) {
            final int st = i;
            styleRow.addView(ui.pillBtn(WallpaperStudio.STYLE_NAMES[i], customStyle == st, v -> {
                usingLiveWallpaperBmp = false;
                prefs().edit().putInt("custom_style", st).putString("preview_mode", "custom").apply();
                render(true, false);
            }), ui.weight(2));
        }
        customCard.addView(styleRow);
        content.addView(customCard, ui.cardLp());
    }

    private void pageThemeBuilder() {
        ui.addSection(content, ui.tr("App style & accent", "ആപ്പ് ശൈലിയും നിറവും"),
                ui.tr("Live glass UI repaint", "ഉടൻ മാറും"));
        LinearLayout appCard = ui.card(false);
        String curMode = prefs().getString("ui_mode", "dark");
        LinearLayout modeRow = ui.row();
        for (String[] m : new String[][]{{"dark", "Dark"}, {"amoled", "AMOLED"}, {"light", "Light"}, {"system", "System"}}) {
            modeRow.addView(ui.pillBtn(m[1], m[0].equals(curMode), v -> {
                prefs().edit().putString("ui_mode", m[0]).apply();
                render(true, false);
            }), ui.weight(2));
        }
        appCard.addView(modeRow);
        appCard.addView(ui.spacer(10));
        int curAccent = prefs().getInt("accent", 1);
        HorizontalScrollView accScroll = new HorizontalScrollView(this);
        accScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout accRow = ui.row();
        for (int i = 0; i < UiKit.ACCENT_COLORS.length; i++) {
            final int a = i;
            TextView dot = ui.tv(curAccent == a ? "✓" : "", 13, ContrastUtils.onColor(UiKit.ACCENT_COLORS[a]), true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(ui.rounded(UiKit.ACCENT_COLORS[a], 999, curAccent == a ? ui.p.text : ui.p.border));
            dot.setContentDescription(UiKit.ACCENT_NAMES[a]);
            dot.setOnClickListener(v -> {
                prefs().edit().putInt("accent", a).apply();
                toast(UiKit.ACCENT_NAMES[a]);
                render(true, false);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ui.dp(36), ui.dp(36));
            lp.setMargins(0, 0, ui.dp(8), 0);
            accRow.addView(dot, lp);
        }
        accScroll.addView(accRow);
        appCard.addView(accScroll);
        content.addView(appCard, ui.cardLp());

        ui.addSection(content, ui.tr("Import & preview .theme file", ".theme പരിശോധിക്കൂ & പ്രയോഗിക്കൂ"),
                ui.tr("Works with Rock packs and ColorOS/realme/OnePlus .theme archives",
                        "ഏത് .theme ഫയലും ആപ്പിൽ തുറന്ന് വാൾപേപ്പറുകൾ പ്രയോഗിക്കാം"));
        ui.addAction(content, ui.tr("Open / import .theme or .zip", ".theme / .zip തുറക്കൂ"), true,
                v -> pickForResult(REQ_INSPECT_THEME, "*/*"));

        ui.addSection(content, ui.tr("Systemless module ZIP builder", "Systemless മൊഡ്യൂൾ ZIP"),
                ui.tr("For rooted Magisk / KernelSU / APatch phones", "റൂട്ട് ചെയ്ത ഫോണുകൾക്ക്"));
        LinearLayout modCard = ui.card(false);
        EditText nameEt = new EditText(this);
        nameEt.setText(moduleNameDraft);
        nameEt.setTextColor(ui.p.text);
        nameEt.setHintTextColor(ui.p.muted);
        nameEt.setBackground(ui.rounded(ui.p.cardSoft, 14, ui.p.border));
        nameEt.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10));
        nameEt.addTextChangedListener(simpleWatcher(s -> moduleNameDraft = s));
        modCard.addView(nameEt, ui.wrap());
        modCard.addView(ui.spacer(8));
        LinearLayout mHz = ui.row();
        for (String hz : new String[]{"auto", "60", "90", "120", "144"}) {
            mHz.addView(ui.pillBtn(hz.equals("auto") ? "Auto" : hz, moduleRefreshDraft.equals(hz), v -> {
                moduleRefreshDraft = hz;
                render(true, false);
            }), ui.weight(2));
        }
        modCard.addView(mHz);
        LinearLayout mAnim = ui.row();
        for (String a : new String[]{"default", "fast", "off"}) {
            mAnim.addView(ui.pillBtn(a.equals("fast") ? "Anim 0.5×" : (a.equals("off") ? "Anim OFF" : "Anim 1×"),
                    moduleAnimDraft.equals(a), v -> {
                        moduleAnimDraft = a;
                        render(true, false);
                    }), ui.weight(2));
        }
        modCard.addView(mAnim);
        modCard.addView(ui.spacer(6));
        modCard.addView(ui.button(ui.tr("Export module ZIP", "മൊഡ്യൂൾ ZIP സേവ്"), true,
                v -> createDoc(REQ_EXPORT_MODULE, "application/zip", "Rock-ColorOS-Customizer-v3.2.zip")));
        content.addView(modCard, ui.cardLp());
    }

    private LinearLayout gradientTile(int idx, String previewMode, int activeGrad) {
        boolean sel = !usingLiveWallpaperBmp && "preset".equals(previewMode) && activeGrad == idx;
        LinearLayout t = ui.col();
        t.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
        t.setBackground(ui.rounded(ui.p.cardTop, 18, sel ? ui.p.accent : ui.p.border));
        View swatch = new View(this);
        swatch.setBackground(ui.gradientBox(WallpaperStudio.PRESET_COLORS[idx][0],
                WallpaperStudio.PRESET_COLORS[idx][1], 12, 0x22FFFFFF));
        t.addView(swatch, new LinearLayout.LayoutParams(-1, ui.dp(56)));
        TextView lbl = ui.tv((sel ? "✓ " : "") + WallpaperStudio.PRESET_NAMES[idx], ui.ts(12.5f), ui.p.text, true);
        lbl.setPadding(ui.dp(2), ui.dp(8), 0, 0);
        t.addView(lbl);
        t.setOnClickListener(v -> {
            usingLiveWallpaperBmp = false;
            prefs().edit().putInt("gradient", idx).putString("preview_mode", "preset").apply();
            render(true, false);
        });
        return t;
    }

    private void ensureRawPreview(String key, String mode, int g, int start, int end, int style, String photoUri) {
        if (usingLiveWallpaperBmp && rawPreviewBmp != null && !rawPreviewBmp.isRecycled()) return;
        if (key.equals(rawPreviewKey) && rawPreviewBmp != null && !rawPreviewBmp.isRecycled()) return;
        rawPreviewKey = key;
        effectPreviewKey = "";
        if ("photo".equals(mode) && photoUri != null) {
            new Thread(() -> {
                try {
                    Bitmap b = WallpaperStudio.decodeSafePhoto(this, Uri.parse(photoUri), 360, 640);
                    runOnUiThread(() -> {
                        if (key.equals(rawPreviewKey) && !usingLiveWallpaperBmp) {
                            recycleIfSafe(rawPreviewBmp);
                            rawPreviewBmp = b;
                            effectPreviewKey = "";
                            if (currentTab == 1) render(true, false);
                        } else b.recycle();
                    });
                } catch (Exception ignored) { }
            }).start();
            return;
        }
        int s = "custom".equals(mode) ? start : WallpaperStudio.PRESET_COLORS[g][0];
        int e = "custom".equals(mode) ? end : WallpaperStudio.PRESET_COLORS[g][1];
        int st = "custom".equals(mode) ? style : 0;
        recycleIfSafe(rawPreviewBmp);
        rawPreviewBmp = WallpaperStudio.renderGradient(360, 640, s, e, st);
    }

    private void ensureEffectPreview(String key, int blur, int dim, int sat, boolean vig) {
        if (rawPreviewBmp == null || rawPreviewBmp.isRecycled()) return;
        if (key.equals(effectPreviewKey) && effectPreviewBmp != null && !effectPreviewBmp.isRecycled()) return;
        effectPreviewKey = key;
        recycleIfSafe(effectPreviewBmp);
        if (blur == 0 && dim == 0 && sat == 100 && !vig) {
            effectPreviewBmp = null;
            return;
        }
        effectPreviewBmp = WallpaperStudio.applyEffects(rawPreviewBmp, blur, dim, sat, vig);
    }

    private void loadCurrentWallpaperForBlur() {
        int[] sz = WallpaperStudio.screenSize(this);
        Bitmap cur = WallpaperStudio.tryReadCurrentWallpaper(this, 360, Math.round(360f * sz[1] / sz[0]));
        if (cur == null) {
            new AlertDialog.Builder(this)
                    .setTitle(ui.tr("Pick a photo to blur", "ബ്ലർ ചെയ്യാൻ ഫോട്ടോ തിരഞ്ഞെടുക്കൂ"))
                    .setMessage(ui.tr(
                            "Android 13+ blocks apps from reading your active wallpaper without special permissions. Pick the image from your Gallery and adjust Blur, Dim & Saturation right here.",
                            "Android 13+ സുരക്ഷാ കാരണം നിലവിലെ വാൾപേപ്പർ വായിക്കാൻ അനുവദിക്കുന്നില്ല. ഗാലറിയിൽ നിന്ന് ഫോട്ടോ തിരഞ്ഞെടുത്ത് ബ്ലർ ചെയ്യൂ."))
                    .setPositiveButton(ui.tr("Pick photo", "ഫോട്ടോ തിരഞ്ഞെടുക്കൂ"), (d, w) -> pickImage())
                    .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null)
                    .show();
            return;
        }
        usingLiveWallpaperBmp = true;
        rawPreviewKey = "live";
        effectPreviewKey = "";
        recycleIfSafe(rawPreviewBmp);
        rawPreviewBmp = cur;
        if (blurPct() == 0) prefs().edit().putInt("blur_pct", 38).apply();
        toast(ui.tr("Current wallpaper loaded into blur studio!", "നിലവിലെ വാൾപേപ്പർ ലോഡ് ചെയ്തു!"));
        render(true, false);
    }

    private Bitmap buildFullResSource() throws Exception {
        int[] sz = WallpaperStudio.screenSize(this);
        if (usingLiveWallpaperBmp) {
            Bitmap live = WallpaperStudio.tryReadCurrentWallpaper(this, sz[0], sz[1]);
            if (live != null) return live;
        }
        String mode = prefs().getString("preview_mode", "preset");
        if ("photo".equals(mode) && prefs().getString("photo_uri", null) != null) {
            return WallpaperStudio.decodeSafePhoto(this, Uri.parse(prefs().getString("photo_uri", "")), sz[0], sz[1]);
        }
        if ("custom".equals(mode)) {
            return WallpaperStudio.renderGradient(sz[0], sz[1],
                    prefs().getInt("custom_start", 0xFF210710),
                    prefs().getInt("custom_end", 0xFFD94E73),
                    prefs().getInt("custom_style", 0));
        }
        int g = ContrastUtils.clampInt(prefs().getInt("gradient", 1), 0, WallpaperStudio.PRESET_COLORS.length - 1);
        return WallpaperStudio.renderGradient(sz[0], sz[1],
                WallpaperStudio.PRESET_COLORS[g][0], WallpaperStudio.PRESET_COLORS[g][1], 0);
    }

    private void applyEditedWallpaper(int flags) {
        final int b = blurPct(), d = dimPct(), s = satPct();
        final boolean v = blurVig();
        toast(ui.tr("Rendering & applying wallpaper…", "വാൾപേപ്പർ സെറ്റ് ചെയ്യുന്നു…"));
        new Thread(() -> {
            String msg;
            try {
                Bitmap src = buildFullResSource();
                Bitmap finalBmp = (b == 0 && d == 0 && s == 100 && !v)
                        ? src
                        : WallpaperStudio.applyEffects(src, b, d, s, v);
                WallpaperStudio.applyWallpaper(this, finalBmp, flags);
                if (finalBmp != src) finalBmp.recycle();
                src.recycle();
                msg = b > 0 ? "Blurred wallpaper applied (" + b + "%)!" : "Wallpaper applied!";
            } catch (Exception e) {
                msg = "Failed: " + e.getMessage();
            }
            final String out = msg;
            runOnUiThread(() -> toast(out));
        }).start();
    }

    private void applyCrispLockBlurredHome() {
        final int b = blurPct() > 0 ? blurPct() : 42;
        final int d = dimPct() > 0 ? dimPct() : 16;
        final int s = satPct();
        final boolean v = blurVig();
        toast(ui.tr("Applying crisp Lock + blurred Home…", "ക്രിസ്പ് ലോക്ക് + ബ്ലർ ഹോം സെറ്റ് ചെയ്യുന്നു…"));
        new Thread(() -> {
            String msg;
            try {
                Bitmap crisp = buildFullResSource();
                Bitmap blurred = WallpaperStudio.applyEffects(crisp, b, d, s, v);
                WallpaperStudio.applyWallpaper(this, crisp, WallpaperManager.FLAG_LOCK);
                WallpaperStudio.applyWallpaper(this, blurred, WallpaperManager.FLAG_SYSTEM);
                blurred.recycle();
                crisp.recycle();
                msg = "Crisp Lock + " + b + "% Blurred Home applied!";
            } catch (Exception e) {
                msg = "Failed: " + e.getMessage();
            }
            final String out = msg;
            runOnUiThread(() -> toast(out));
        }).start();
    }

    private void saveEditedWallpaper() {
        final int b = blurPct(), d = dimPct(), s = satPct();
        final boolean v = blurVig();
        new Thread(() -> {
            String msg;
            try {
                Bitmap src = buildFullResSource();
                Bitmap finalBmp = (b == 0 && d == 0 && s == 100 && !v)
                        ? src
                        : WallpaperStudio.applyEffects(src, b, d, s, v);
                msg = WallpaperStudio.saveToGallery(this, finalBmp, "rock_wp_" + System.currentTimeMillis() / 1000);
                if (finalBmp != src) finalBmp.recycle();
                src.recycle();
            } catch (Exception e) {
                msg = "Save failed: " + e.getMessage();
            }
            final String out = msg;
            runOnUiThread(() -> toast(out));
        }).start();
    }

    // =========================================================================
    // TAB 2 — ICON CUSTOMIZATION & APP LOGO SWITCHER (100% No Root)
    // =========================================================================

    private void pageIcons() {
        // 1) App Logo Switcher (6 real adaptive logos incl. Wine Velvet!)
        String activeAlias = IconStudio.activeLogoAlias(this);
        ui.addSection(content, ui.tr("Change app logo", "ആപ്പ് ലോഗോ മാറ്റുക"),
                ui.tr("6 bespoke adaptive logos including Wine Velvet — 100% no root", "Wine Velvet ഉൾപ്പെടെ 6 പുതിയ ലോഗോകൾ"));
        for (int i = 0; i < IconStudio.LOGOS.length; i += 2) {
            LinearLayout r = ui.row();
            r.addView(logoCard(IconStudio.LOGOS[i], activeAlias), ui.weight(4));
            if (i + 1 < IconStudio.LOGOS.length) {
                r.addView(logoCard(IconStudio.LOGOS[i + 1], activeAlias), ui.weight(4));
            } else {
                r.addView(new View(this), ui.weight(4));
            }
            LinearLayout.LayoutParams rlp = ui.wrap();
            rlp.setMargins(-ui.dp(4), 0, -ui.dp(4), ui.dp(6));
            content.addView(r, rlp);
        }

        // 2) Custom Home-Screen Icon Studio (ShortcutManager, 100% no root!)
        ui.addSection(content, ui.tr("Custom home-screen icons", "കസ്റ്റം ഹോം ഐക്കൺ സ്റ്റുഡിയോ"),
                ui.tr("Design custom shapes, styles, colors & labels for any app — no root needed",
                        "ഏത് ആപ്പിനും ഇഷ്ടപ്പെട്ട ആകൃതിയിലും നിറത്തിലും ഐക്കൺ ഉണ്ടാക്കാം"));
        LinearLayout studio = ui.card(true);

        boolean pinOk = IconStudio.supportsPinnedShortcuts(this);
        if (!pinOk) {
            studio.addView(ui.softChip(ui.tr("Launcher may block pinned icons — try ColorOS/OnePlus/Nova", "ലോഞ്ചർ പരിശോധിക്കുക"), ui.p.warn));
            studio.addView(ui.spacer(8));
        }

        // Live preview box
        LinearLayout prevRow = ui.row();
        FrameLayout tileFrame = new FrameLayout(this);
        tileFrame.setBackground(ui.rounded(0x33000000, 22, ui.p.border));
        tileFrame.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14));
        iconPreviewView = new ImageView(this);
        iconPreviewView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        tileFrame.addView(iconPreviewView, new FrameLayout.LayoutParams(ui.dp(72), ui.dp(72), Gravity.CENTER));
        prevRow.addView(tileFrame);

        LinearLayout metaCol = ui.col();
        metaCol.setPadding(ui.dp(14), 0, 0, 0);
        metaCol.addView(ui.tv(selectedApp == null ? ui.tr("No app picked yet", "ആപ്പ് തിരഞ്ഞെടുക്കൂ") : selectedApp.label,
                ui.ts(15), ui.p.text, true));
        TextView metaSub = ui.tv(IconStudio.SHAPE_NAMES[customIconShape] + " • "
                + IconStudio.STYLE_NAMES[customIconStyle] + "\n"
                + (selectedApp == null ? ui.tr("Tap Choose App below", "താഴെ ആപ്പ് തിരഞ്ഞെടുക്കൂ") : selectedApp.packageName),
                ui.ts(11.5f), ui.p.muted, false);
        metaSub.setPadding(0, ui.dp(4), 0, 0);
        metaCol.addView(metaSub);
        prevRow.addView(metaCol, new LinearLayout.LayoutParams(0, -2, 1f));
        studio.addView(prevRow);
        updateIconPreview();

        studio.addView(ui.spacer(12));
        studio.addView(ui.button(
                selectedApp == null ? ui.tr("Choose any installed app", "ആപ്പ് തിരഞ്ഞെടുക്കൂ")
                        : ui.tr("Change app: ", "മാറ്റുക: ") + selectedApp.label,
                false, v -> openAppPickerDialog()));

        studio.addView(ui.spacer(10));
        studio.addView(ui.tv(ui.tr("Custom shortcut name", "ഇഷ്ടപ്പെട്ട പേര്"), ui.ts(12), ui.p.muted, true));
        EditText lblEt = new EditText(this);
        lblEt.setText(customIconLabel);
        lblEt.setHint(ui.tr("Icon label", "പേര്"));
        lblEt.setTextColor(ui.p.text);
        lblEt.setHintTextColor(ui.p.muted);
        lblEt.setBackground(ui.rounded(ui.p.cardSoft, 14, ui.p.border));
        lblEt.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10));
        lblEt.addTextChangedListener(simpleWatcher(s -> {
            customIconLabel = s;
            if (customIconStyle == 3 || selectedApp == null) updateIconPreview();
        }));
        studio.addView(lblEt, ui.wrap());

        studio.addView(ui.spacer(10));
        studio.addView(ui.tv(ui.tr("Icon shape", "ആകൃതി"), ui.ts(12), ui.p.muted, true));
        HorizontalScrollView shScroll = new HorizontalScrollView(this);
        shScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout shRow = ui.row();
        for (int i = 0; i < IconStudio.SHAPE_NAMES.length; i++) {
            final int sh = i;
            Button b = ui.pillBtn(IconStudio.SHAPE_NAMES[i], customIconShape == sh, v -> {
                customIconShape = sh;
                render(true, false);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, ui.dp(4), ui.dp(6), 0);
            shRow.addView(b, lp);
        }
        shScroll.addView(shRow);
        studio.addView(shScroll);

        studio.addView(ui.spacer(10));
        studio.addView(ui.tv(ui.tr("Icon style", "ശൈലി"), ui.ts(12), ui.p.muted, true));
        for (int rowStart = 0; rowStart < IconStudio.STYLE_NAMES.length; rowStart += 4) {
            LinearLayout stRow = ui.row();
            for (int i = rowStart; i < Math.min(rowStart + 4, IconStudio.STYLE_NAMES.length); i++) {
                final int st = i;
                stRow.addView(ui.pillBtn(IconStudio.STYLE_NAMES[i], customIconStyle == st, v -> {
                    customIconStyle = st;
                    render(true, false);
                }), ui.weight(2));
            }
            studio.addView(stRow);
        }
        studio.addView(ui.spacer(8));
        studio.addView(ui.button(customIconPhoto == null
                        ? ui.tr("Use a gallery image as icon", "Gallery image icon ആക്കുക")
                        : ui.tr("Change gallery image", "Gallery image മാറ്റുക"),
                false, v -> pickForResult(REQ_PICK_ICON_IMAGE, "image/*")));
        studio.addView(ui.tv(ui.tr("Gallery Photo style uses your own image. No root. The original app icon stays; this adds your custom Home-screen icon.",
                "നിങ്ങളുടെ image ഉപയോഗിച്ച് Home-screen icon ഉണ്ടാക്കാം. Root വേണ്ട."),
                ui.ts(11), ui.p.muted, false));

        studio.addView(ui.spacer(10));
        studio.addView(ui.tv(ui.tr("Background color", "പശ്ചാത്തല നിറം"), ui.ts(12), ui.p.muted, true));
        studio.addView(colorSwatchRow(customIconBg, IconStudio.ICON_PALETTE, col -> {
            customIconBg = col;
            render(true, false);
        }));

        studio.addView(ui.spacer(8));
        studio.addView(ui.tv(ui.tr("Tint / monogram color", "നിറം / അക്ഷരം"), ui.ts(12), ui.p.muted, true));
        studio.addView(colorSwatchRow(customIconFg, IconStudio.ICON_PALETTE, col -> {
            customIconFg = col;
            render(true, false);
        }));

        studio.addView(ui.spacer(12));
        studio.addView(ui.button(ui.tr("Pin custom icon to Home screen", "ഹോം സ്ക്രീനിൽ ചേർക്കൂ"), true, v -> {
            if (selectedApp == null) {
                toast(ui.tr("First choose an app above", "ആദ്യം ഒരു ആപ്പ് തിരഞ്ഞെടുക്കൂ"));
                openAppPickerDialog();
                return;
            }
            if (customIconStyle == 7 && customIconPhoto == null) {
                toast(ui.tr("Choose a gallery image first", "ആദ്യം gallery image തിരഞ്ഞെടുക്കൂ"));
                pickForResult(REQ_PICK_ICON_IMAGE, "image/*");
                return;
            }
            Bitmap bmp = customIconStyle == 7
                    ? IconStudio.renderPhotoIcon(256, customIconPhoto, customIconShape)
                    : IconStudio.renderCustomIcon(256, selectedApp.icon, customIconLabel,
                            customIconShape, customIconStyle, customIconBg, customIconFg);
            boolean sent = IconStudio.pinShortcut(this, selectedApp, customIconLabel, bmp);
            bmp.recycle();
            toast(sent
                    ? ui.tr("Confirm on your Home screen popup!", "ഹോം സ്ക്രീനിൽ Add അമർത്തൂ!")
                    : ui.tr("Launcher doesn't support pinned shortcuts", "ഈ ലോഞ്ചറിൽ സപ്പോർട്ട് ഇല്ല"));
        }));
        content.addView(studio, ui.cardLp());

        // 3) Launcher & Icon Pack Hub
        ui.addSection(content, ui.tr("System icons & launchers", "സിസ്റ്റം ഐക്കണുകൾ & ലോഞ്ചർ"),
                ui.tr("Default launcher: ", "ഡിഫോൾട്ട് ലോഞ്ചർ: ") + DeviceCompatibility.defaultLauncherPackage(this));
        ui.addTileRow(content,
                ui.tr("Theme Store Icons", "തീം സ്റ്റോർ"),
                ui.tr("Official ColorOS / realme / OnePlus", "ഒഫീഷ്യൽ ഐക്കൺ പാക്ക്"),
                v -> DeviceCompatibility.openThemeStore(this),
                ui.tr("Personalizations", "പേഴ്‌സണലൈസേഷൻ"),
                ui.tr("Icon size, shape & Art+ styles", "വലിപ്പവും ആകൃതിയും"),
                v -> DeviceCompatibility.openPersonalizations(this));
        ui.addInfoCard(content, ui.tr("Icon pack tip (no root)", "ടിപ്പ് (Root വേണ്ട)"),
                ui.tr("ColorOS, realme UI & OxygenOS let you change icon shape, Art+ icons, and label visibility right inside Personalizations → Icons. Third-party launchers detected: ",
                        "Personalizations → Icons വഴി എല്ലാ ഐക്കണുകളും മാറ്റാം. കണ്ട ലോഞ്ചറുകൾ: ") + detectThirdPartyLaunchers(),
                ui.tr("No root", "Root വേണ്ട"), ui.p.ok);
    }

    private LinearLayout logoCard(IconStudio.AppLogo logo, String activeAlias) {
        boolean active = logo.aliasName.equals(activeAlias);
        LinearLayout c = ui.col();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(ui.dp(12), ui.dp(14), ui.dp(12), ui.dp(12));
        c.setBackground(ui.rounded(ui.p.cardTop, 20, active ? ui.p.accent : ui.p.border));

        ImageView iv = new ImageView(this);
        iv.setImageResource(logo.mipmapRes);
        iv.setClipToOutline(true);
        iv.setBackground(ui.rounded(logo.swatchBg, 14, 0x33FFFFFF));
        c.addView(iv, new LinearLayout.LayoutParams(ui.dp(56), ui.dp(56)));

        TextView name = ui.tv(ui.tr(logo.label, logo.labelMl), ui.ts(13), ui.p.text, true);
        name.setPadding(0, ui.dp(8), 0, ui.dp(4));
        c.addView(name);
        c.addView(ui.softChip(active ? ui.tr("Active", "സജീവം") : ui.tr("Tap to use", "മാറ്റുക"),
                active ? ui.p.ok : ui.p.muted));

        c.setOnClickListener(v -> {
            if (active) return;
            boolean ok = IconStudio.switchAppLogo(this, logo.aliasName);
            toast(ok
                    ? logo.label + ui.tr(" logo set! Launcher updates in 1–2s.", " ലോഗോ സെറ്റ് ചെയ്തു!")
                    : ui.tr("Could not switch logo on this ROM", "ലോഗോ മാറ്റാൻ കഴിഞ്ഞില്ല"));
            render(true, false);
        });
        return c;
    }

    private void updateIconPreview() {
        if (iconPreviewView == null) return;
        Bitmap bmp = customIconStyle == 7
                ? IconStudio.renderPhotoIcon(220, customIconPhoto, customIconShape)
                : IconStudio.renderCustomIcon(220,
                        selectedApp == null ? null : selectedApp.icon,
                        customIconLabel, customIconShape, customIconStyle,
                        customIconBg, customIconFg);
        iconPreviewView.setImageBitmap(bmp);
    }

    private void openAppPickerDialog() {
        toast(ui.tr("Loading installed apps…", "ആപ്പുകൾ ലോഡ് ചെയ്യുന്നു…"));
        new Thread(() -> {
            if (installedApps == null) {
                installedApps = IconStudio.listLaunchableApps(this);
            }
            final List<IconStudio.AppEntry> all = installedApps;
            runOnUiThread(() -> showAppPickerList(all));
        }).start();
    }

    private void showAppPickerList(List<IconStudio.AppEntry> all) {
        if (all == null || all.isEmpty()) {
            toast(ui.tr("No launchable apps found", "ആപ്പുകൾ കണ്ടെത്തിയില്ല"));
            return;
        }
        LinearLayout box = ui.col();
        box.setPadding(ui.dp(14), ui.dp(8), ui.dp(14), 0);
        EditText filter = new EditText(this);
        filter.setHint(ui.tr("Search apps…", "ആപ്പ് തിരയുക…"));
        box.addView(filter, ui.wrap());
        ScrollView sv = new ScrollView(this);
        LinearLayout listWrap = ui.col();
        sv.addView(listWrap);
        box.addView(sv, new LinearLayout.LayoutParams(-1, ui.dp(360)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(ui.tr("Choose app", "ആപ്പ് തിരഞ്ഞെടുക്കൂ"))
                .setView(box)
                .setNegativeButton(ui.tr("Cancel", "റദ്ദാക്കൂ"), null)
                .create();

        Runnable[] populate = new Runnable[1];
        String[] query = {""};
        populate[0] = () -> {
            listWrap.removeAllViews();
            String q = query[0].trim().toLowerCase(Locale.US);
            int shown = 0;
            for (IconStudio.AppEntry app : all) {
                if (!q.isEmpty() && !app.label.toLowerCase(Locale.US).contains(q)
                        && !app.packageName.toLowerCase(Locale.US).contains(q)) continue;
                LinearLayout row = ui.row();
                row.setPadding(ui.dp(6), ui.dp(8), ui.dp(6), ui.dp(8));
                ImageView iv = new ImageView(this);
                if (app.icon != null) iv.setImageDrawable(app.icon);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ui.dp(34), ui.dp(34));
                ilp.setMargins(0, 0, ui.dp(10), 0);
                row.addView(iv, ilp);
                LinearLayout tx = ui.col();
                tx.addView(ui.tv(app.label, 14, ui.p.text, true));
                tx.addView(ui.tv(app.packageName, 10.5f, ui.p.muted, false));
                row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
                row.setOnClickListener(v -> {
                    selectedApp = app;
                    customIconLabel = app.label;
                    dialog.dismiss();
                    render(true, false);
                });
                listWrap.addView(row);
                shown++;
                if (shown >= 80) break;
            }
        };
        filter.addTextChangedListener(simpleWatcher(s -> { query[0] = s; populate[0].run(); }));
        populate[0].run();
        dialog.show();
    }

    private String detectThirdPartyLaunchers() {
        String[][] known = {
                {"com.teslacoilsw.launcher", "Nova"},
                {"bitpit.launcher", "Niagara"},
                {"app.lawnchair", "Lawnchair"},
                {"ch.deletescape.lawnchair.plah", "Lawnchair"},
                {"ginlemon.flowerfree", "Smart Launcher"},
                {"com.actionlauncher.playstore", "Action"}
        };
        StringBuilder sb = new StringBuilder();
        for (String[] k : known) {
            if (DeviceCompatibility.isPackageInstalled(this, k[0])) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(k[1]);
            }
        }
        return sb.length() == 0 ? "none" : sb.toString();
    }

    private View colorSwatchRow(int selectedColor, int[] palette, java.util.function.IntConsumer onPick) {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = ui.row();
        row.setPadding(0, ui.dp(6), 0, ui.dp(2));
        for (int col : palette) {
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

    // =========================================================================
    // TAB 3 — TWEAKS (OPPO / realme / OnePlus UI Improvements)
    // =========================================================================

    private void pageTweaks() {
        boolean hasWrite = RootEngine.canWriteSettings(this);
        boolean hasSecure = RootEngine.hasWriteSecureSettings(this);
        boolean hasRoot = RootEngine.isRootGrantedCached();

        if (!hasWrite || (!hasSecure && !hasRoot)) {
            LinearLayout banner = ui.card(true);
            banner.addView(ui.tv(ui.tr("Unlock more controls", "കൂടുതൽ നിയന്ത്രണങ്ങൾ"), ui.ts(14.5f), ui.p.text, true));
            banner.addView(ui.body(
                    !hasWrite
                            ? ui.tr("Allow Modify System Settings for font size, brightness, battery %, timeout, rotate & haptics (no root).",
                            "ഫോണ്ട് സൈസ്, ബ്രൈറ്റ്‌നസ്, ബാറ്ററി % എന്നിവയ്ക്ക് Write permission അനുവദിക്കൂ.")
                            : ui.tr("Standard unlocked! Grant WRITE_SECURE_SETTINGS once via ADB/Shizuku (no root) or Root for animations, blur lag-fix & status bar icons.",
                            "ആനിമേഷൻ, ബ്ലർ ഓഫ്, സ്റ്റാറ്റസ് ബാർ ഐക്കണുകൾക്ക് ADB/Shizuku അല്ലെങ്കിൽ Root നൽകൂ."),
                    ui.p.muted));
            LinearLayout bRow = ui.row();
            bRow.setPadding(0, ui.dp(8), 0, 0);
            if (!hasWrite) bRow.addView(ui.pillBtn(ui.tr("Allow Write", "Allow ചെയ്യൂ"), true, v -> requestWriteSettings()), ui.weight(2));
            if (!hasSecure && !hasRoot) bRow.addView(ui.pillBtn(ui.tr("Copy ADB Unlock", "ADB കോപ്പി"), hasWrite,
                    v -> copyText("ADB unlock", RootEngine.grantSecureSettingsCmd(this))), ui.weight(2));
            if (RootEngine.hasRootBinaryOrManager(this) && !hasRoot)
                bRow.addView(ui.pillBtn("Root", false, v -> showRootPrompt()), ui.weight(2));
            banner.addView(bRow);
            content.addView(banner, ui.cardLp());
        }

        ui.addSection(content, ui.tr("Display & smoothness", "ഡിസ്‌പ്ലേ & വേഗത"), "");
        float curFont = SystemTweaks.getFontScale(this);
        LinearLayout fontCard = ui.card(false);
        LinearLayout fontHead = ui.row();
        fontHead.addView(ui.tv(ui.tr("Font size", "ഫോണ്ട് വലിപ്പം"), ui.ts(14), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        fontHead.addView(ui.softChip(String.format(Locale.US, "%.2f×", curFont), ui.p.accent));
        fontCard.addView(fontHead);
        LinearLayout fontRow = ui.row();
        fontRow.setPadding(0, ui.dp(10), 0, 0);
        for (float sc : new float[]{0.85f, 1.0f, 1.15f, 1.30f}) {
            fontRow.addView(ui.pillBtn(String.format(Locale.US, "%.2g×", sc), Math.abs(curFont - sc) < 0.04f, v -> {
                handleOutcome(SystemTweaks.putSystemFloat(this, Settings.System.FONT_SCALE, sc, "Font scale"));
                render(true, false);
            }), ui.weight(2));
        }
        fontCard.addView(fontRow);
        content.addView(fontCard, ui.cardLp());

        int curBri = ContrastUtils.clampInt(SystemTweaks.getBrightness(this), 10, 255);
        ui.addSliderCard(content, ui.tr("Brightness", "ബ്രൈറ്റ്‌നസ്"),
                Math.round(curBri * 100f / 255f) + "%", 245, curBri - 10,
                val -> Math.round((val + 10) * 100f / 255f) + "%",
                val -> {
                    SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, "Manual brightness");
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS, val + 10, "Brightness"));
                });

        ui.addSwitchCard(content, ui.tr("Auto brightness", "ഓട്ടോ ബ്രൈറ്റ്‌നസ്"), "",
                SystemTweaks.isAutoBrightness(this), "No root", ui.p.ok, checked -> {
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS_MODE,
                            checked ? Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                                    : Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, "Auto brightness"));
                    render(true, false);
                });

        int curTo = SystemTweaks.getTimeoutMs(this);
        LinearLayout toCard = ui.card(false);
        LinearLayout toHead = ui.row();
        toHead.addView(ui.tv(ui.tr("Screen timeout", "ടൈംഔട്ട്"), ui.ts(14), ui.p.text, true),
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
                render(true, false);
            }), ui.weight(1));
        }
        toCard.addView(toRow);
        content.addView(toCard, ui.cardLp());

        boolean autoRot = Settings.System.getInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        ui.addSwitchCard(content, ui.tr("Auto-rotate screen", "ഓട്ടോ റൊട്ടേറ്റ്"), "",
                autoRot, "No root", ui.p.ok, checked -> {
                    handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.ACCELEROMETER_ROTATION, checked ? 1 : 0, "Auto-rotate"));
                    render(true, false);
                });

        List<Integer> hzList = DeviceCompatibility.supportedRefreshRates(this);
        float peakHz = SystemTweaks.getPeakRefreshRate(this);
        LinearLayout hzCard = ui.card(false);
        LinearLayout hzHead = ui.row();
        hzHead.addView(ui.tv(ui.tr("Refresh rate", "റിഫ്രഷ് റേറ്റ്"), ui.ts(14), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        hzHead.addView(ui.softChip(peakHz > 0 ? Math.round(peakHz) + " Hz" : "Auto", ui.p.accent));
        hzCard.addView(hzHead);
        LinearLayout hzRow = ui.row();
        hzRow.setPadding(0, ui.dp(10), 0, 0);
        hzRow.addView(ui.pillBtn("Auto", peakHz <= 0, v -> {
            handleOutcome(SystemTweaks.setRefreshRate(this, 0f));
            render(true, false);
        }), ui.weight(2));
        List<Integer> btnHz = new ArrayList<>();
        if (hzList.isEmpty()) { btnHz.add(60); btnHz.add(90); btnHz.add(120); }
        else { for (Integer hz : hzList) if (btnHz.size() < 4) btnHz.add(hz); }
        for (int hz : btnHz) {
            hzRow.addView(ui.pillBtn(String.valueOf(hz), Math.abs(peakHz - hz) < 2f, v -> {
                handleOutcome(SystemTweaks.setRefreshRate(this, (float) hz));
                render(true, false);
            }), ui.weight(2));
        }
        hzCard.addView(hzRow);
        content.addView(hzCard, ui.cardLp());

        String curAnim = SystemTweaks.safeGlobalString(getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, "1.0");
        LinearLayout animCard = ui.card(false);
        LinearLayout animHead = ui.row();
        animHead.addView(ui.tv(ui.tr("Animation speed", "ആനിമേഷൻ വേഗത"), ui.ts(14), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        animHead.addView(ui.softChip(curAnim + "× • ADB/Root", ui.p.warn));
        animCard.addView(animHead);
        LinearLayout animRow = ui.row();
        animRow.setPadding(0, ui.dp(10), 0, 0);
        for (String sc : new String[]{"0", "0.25", "0.5", "0.75", "1.0", "1.5"}) {
            boolean active = sc.equals(curAnim) || (sc.equals("1.0") && "1".equals(curAnim));
            animRow.addView(ui.pillBtn(sc.equals("0") ? "OFF" : sc + "×", active, v -> {
                handleOutcome(SystemTweaks.setAllAnimations(this, sc));
                render(true, false);
            }), ui.weight(1));
        }
        animCard.addView(animRow);
        content.addView(animCard, ui.cardLp());

        boolean blursOff = SystemTweaks.safeGlobalInt(getContentResolver(), "disable_window_blurs", 0) == 1;
        ui.addSwitchCard(content, ui.tr("Disable system blurs (Lag fix)", "സിസ്റ്റം ബ്ലർ ഓഫ്"),
                ui.tr("Reduces blur lag on budget/midrange phones", "ലാഗ് കുറയ്ക്കും"),
                blursOff, "ADB/Root", ui.p.warn, checked -> {
                    handleOutcome(SystemTweaks.putGlobalInt(this, "disable_window_blurs", checked ? 1 : 0, "Window blurs"));
                    render(true, false);
                });

        // Status Bar & Clock
        ui.addSection(content, ui.tr("Status bar & clock", "സ്റ്റാറ്റസ് ബാർ & ക്ലോക്ക്"), "");
        LinearLayout sbCard = ui.card(false);
        boolean batPctOn = SystemTweaks.getBatteryPercentState(this);
        LinearLayout bpRow = ui.row();
        bpRow.addView(ui.tv(ui.tr("Battery %", "ബാറ്ററി %"), ui.ts(14), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        bpRow.addView(ui.pillBtn(ui.tr("Show", "കാണിക്കൂ"), batPctOn, v -> {
            handleOutcome(SystemTweaks.setBatteryPercent(this, true));
            render(true, false);
        }), ui.weight(2));
        bpRow.addView(ui.pillBtn(ui.tr("Hide", "മറയ്ക്കൂ"), !batPctOn, v -> {
            handleOutcome(SystemTweaks.setBatteryPercent(this, false));
            render(true, false);
        }), ui.weight(2));
        sbCard.addView(bpRow);
        sbCard.addView(ui.divider());
        String tf = SystemTweaks.getTimeFormat(this);
        LinearLayout tfRow = ui.row();
        tfRow.addView(ui.tv(ui.tr("Clock format", "സമയം"), ui.ts(14), ui.p.text, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        tfRow.addView(ui.pillBtn("12h", "12".equals(tf), v -> {
            handleOutcome(SystemTweaks.putSystemString(this, Settings.System.TIME_12_24, "12", "Time format"));
            render(true, false);
        }), ui.weight(2));
        tfRow.addView(ui.pillBtn("24h", "24".equals(tf), v -> {
            handleOutcome(SystemTweaks.putSystemString(this, Settings.System.TIME_12_24, "24", "Time format"));
            render(true, false);
        }), ui.weight(2));
        sbCard.addView(tfRow);
        content.addView(sbCard, ui.cardLp());

        boolean netSpeed = Settings.System.getInt(getContentResolver(), "show_network_speed", 0) == 1;
        ui.addSwitchCard(content, ui.tr("Network speed indicator", "നെറ്റ്‌വർക്ക് വേഗത"), "", netSpeed, "No root", ui.p.ok, c -> {
            handleOutcome(SystemTweaks.setNetworkSpeed(this, c));
            render(true, false);
        });
        boolean clockSec = SystemTweaks.safeSecureInt(getContentResolver(), "clock_seconds", 0) == 1;
        ui.addSwitchCard(content, ui.tr("Clock seconds", "സെക്കൻഡ്"), "", clockSec, "ADB/Root", ui.p.warn, c -> {
            handleOutcome(SystemTweaks.putSecureInt(this, "clock_seconds", c ? 1 : 0, "Clock seconds"));
            render(true, false);
        });

        String bl = SystemTweaks.getIconBlacklist(this);
        ui.addAction(content, (expandIcons ? "▾ " : "▸ ") + ui.tr("Status bar icon manager", "ഐക്കൺ മാനേജർ")
                + " (" + IconBlacklistHelper.parse(bl).size() + " " + ui.tr("hidden", "മറച്ചവ") + ")",
                false, v -> { expandIcons = !expandIcons; render(true, false); });
        if (expandIcons) {
            LinearLayout icCard = ui.card(false);
            for (IconBlacklistHelper.StatusIcon icon : IconBlacklistHelper.ICONS) {
                boolean hidden = IconBlacklistHelper.isHidden(bl, icon.key);
                ui.addSwitchCard(icCard, ui.tr(icon.label, icon.labelMl), icon.key, hidden, "", ui.p.warn, hide -> {
                    handleOutcome(SystemTweaks.toggleStatusIcon(this, icon.key, hide));
                    render(true, false);
                });
            }
            icCard.addView(ui.button(ui.tr("Restore all status icons", "എല്ലാം തിരിച്ചു കൊണ്ടുവരൂ"), false, v -> {
                handleOutcome(SystemTweaks.putSecureString(this, "icon_blacklist", "", "Restore icons"));
                render(true, false);
            }));
            content.addView(icCard, ui.cardLp());
        }

        // Sound & Haptics (100% No Root)
        ui.addSection(content, ui.tr("Sound & haptics", "ശബ്ദവും വൈബ്രേഷനും"), ui.tr("100% no root", "Root വേണ്ട"));
        LinearLayout volCard = ui.card(false);
        addVolumeInline(volCard, AudioManager.STREAM_MUSIC, ui.tr("Media", "മീഡിയ"));
        volCard.addView(ui.divider());
        addVolumeInline(volCard, AudioManager.STREAM_RING, ui.tr("Ring", "റിംഗ്"));
        volCard.addView(ui.divider());
        addVolumeInline(volCard, AudioManager.STREAM_NOTIFICATION, ui.tr("Notification", "നോട്ടിഫിക്കേഷൻ"));
        volCard.addView(ui.divider());
        addVolumeInline(volCard, AudioManager.STREAM_ALARM, ui.tr("Alarm", "അലാറം"));
        content.addView(volCard, ui.cardLp());

        boolean haptics = Settings.System.getInt(getContentResolver(), Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1;
        ui.addSwitchCard(content, ui.tr("Touch vibration", "ടച്ച് വൈബ്രേഷൻ"), "", haptics, "No root", ui.p.ok, c -> {
            handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.HAPTIC_FEEDBACK_ENABLED, c ? 1 : 0, "Touch vibration"));
            render(true, false);
        });
        boolean touchSnd = Settings.System.getInt(getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, 0) == 1;
        ui.addSwitchCard(content, ui.tr("Touch sounds", "ടച്ച് ശബ്ദം"), "", touchSnd, "No root", ui.p.ok, c -> {
            handleOutcome(SystemTweaks.putSystemInt(this, Settings.System.SOUND_EFFECTS_ENABLED, c ? 1 : 0, "Touch sounds"));
            render(true, false);
        });
        boolean lockSnd = Settings.System.getInt(getContentResolver(), SystemTweaks.KEY_LOCKSCREEN_SOUNDS, 1) == 1;
        ui.addSwitchCard(content, ui.tr("Screen lock sounds", "ലോക്ക് ശബ്ദം"), "", lockSnd, "No root", ui.p.ok, c -> {
            handleOutcome(SystemTweaks.putSystemInt(this, SystemTweaks.KEY_LOCKSCREEN_SOUNDS, c ? 1 : 0, "Lock sounds"));
            render(true, false);
        });
        LinearLayout soundBtns = ui.row();
        soundBtns.addView(ui.pillBtn(ui.tr("Ringtone", "റിംഗ്‌ടോൺ"), false, v -> pickSound(RingtoneManager.TYPE_RINGTONE)), ui.weight(2));
        soundBtns.addView(ui.pillBtn(ui.tr("Notif.", "നോട്ടിഫ്"), false, v -> pickSound(RingtoneManager.TYPE_NOTIFICATION)), ui.weight(2));
        soundBtns.addView(ui.pillBtn(ui.tr("Alarm", "അലാറം"), false, v -> pickSound(RingtoneManager.TYPE_ALARM)), ui.weight(2));
        content.addView(soundBtns, ui.cardLp());
    }

    private void addVolumeInline(LinearLayout parent, int stream, String label) {
        int max = SystemTweaks.getMaxVolume(this, stream);
        int cur = SystemTweaks.getVolume(this, stream);
        ui.addSliderInline(parent, label, Math.round(cur * 100f / max) + "%", max, cur,
                v -> Math.round(v * 100f / max) + "%",
                v -> {
                    if (!SystemTweaks.setVolume(this, stream, v))
                        toast(ui.tr("Blocked by DND or system policy", "Do Not Disturb കാരണം മാറ്റാനായില്ല"));
                });
    }

    // =========================================================================
    // TAB 4 — POWER HUB (Sub-tabs: Root & Backup | Diagnostics & Help)
    // =========================================================================

    private void pagePowerHub() {
        LinearLayout subTabs = ui.row();
        subTabs.addView(ui.pillBtn(ui.tr("Root & Backup", "Root & ബാക്കപ്പ്"), powerSubTab == 0, v -> {
            powerSubTab = 0;
            render(false, true);
        }), ui.weight(2));
        subTabs.addView(ui.pillBtn(ui.tr("Device", "ഡിവൈസ്"), powerSubTab == 1, v -> {
            powerSubTab = 1;
            render(false, true);
        }), ui.weight(2));
        subTabs.addView(ui.pillBtn(ui.tr("Help", "സഹായം"), powerSubTab == 2, v -> {
            powerSubTab = 2;
            render(false, true);
        }), ui.weight(2));
        content.addView(subTabs, ui.cardLp());

        if (powerSubTab == 0) pagePower();
        else if (powerSubTab == 1) pageDevice();
        else pageHelp();
    }

    private void pagePower() {
        ui.addSection(content, ui.tr("Access matrix", "അനുമതികൾ"), "");
        LinearLayout mat = ui.card(false);
        addMatrixLine(mat, ui.tr("Modify system settings", "സിസ്റ്റം സെറ്റിംഗ്സ്"), RootEngine.canWriteSettings(this));
        addMatrixLine(mat, "WRITE_SECURE_SETTINGS", RootEngine.hasWriteSecureSettings(this));
        String rmLabel = DeviceCompatibility.rootManagerLabel(this);
        addMatrixLine(mat, ui.tr("Root manager", "Root മാനേജർ") + (rmLabel.isEmpty() ? "" : " (" + rmLabel + ")"), !rmLabel.isEmpty());
        addMatrixLine(mat, ui.tr("Root shell (uid=0)", "Root സ്ഥിരീകരിച്ചു"), RootEngine.isRootGrantedCached());
        addMatrixLine(mat, "Shizuku", DeviceCompatibility.hasShizuku(this));
        addMatrixLine(mat, "LSPosed Manager", DeviceCompatibility.hasLsposedManager(this));
        LinearLayout mBtns = ui.row();
        mBtns.setPadding(0, ui.dp(10), 0, 0);
        mBtns.addView(ui.pillBtn(ui.tr("Verify Root", "Root ചെക്ക്"), true, v ->
                RootEngine.runAsync("id", "Root check", res -> { showResultDialog("Root check", res); render(true, false); })), ui.weight(2));
        mBtns.addView(ui.pillBtn(ui.tr("Grant All (Root)", "Root പെർമിഷൻ"), false, v -> {
            String pkg = getPackageName();
            String cmd = "appops set " + pkg + " WRITE_SETTINGS allow; pm grant " + pkg
                    + " android.permission.WRITE_SECURE_SETTINGS; pm grant " + pkg
                    + " android.permission.POST_NOTIFICATIONS; echo Done";
            RootEngine.runAsync(cmd, "Grant permissions", res -> { showResultDialog("Permissions", res); render(true, false); });
        }), ui.weight(2));
        mat.addView(mBtns);
        LinearLayout mBtns2 = ui.row();
        mBtns2.setPadding(0, ui.dp(6), 0, 0);
        mBtns2.addView(ui.pillBtn(ui.tr("Allow Write", "Write അനുവദിക്കൂ"), false, v -> requestWriteSettings()), ui.weight(2));
        mBtns2.addView(ui.pillBtn(ui.tr("Copy ADB Unlock", "ADB കോപ്പി"), false,
                v -> copyText("ADB unlock", RootEngine.grantAllAdbScript(this))), ui.weight(2));
        mat.addView(mBtns2);
        content.addView(mat, ui.cardLp());

        // DPI
        ui.addSection(content, ui.tr("Display density (DPI)", "DPI"),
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
        dpiRow2.addView(ui.pillBtn(ui.tr("Reset DPI", "റീസെറ്റ്"), true, v ->
                runRootOrCopy("wm density reset", "DPI reset")), ui.weight(2));
        dpiCard.addView(dpiRow2);
        content.addView(dpiCard, ui.cardLp());

        // Overlays & System Controls
        ui.addTileRow(content,
                ui.tr("Explore Overlays", "ഓവർലേകൾ കാണുക"),
                ui.tr("Search cmd overlay list", "തിരയാൻ കഴിയുന്ന ലിസ്റ്റ്"),
                v -> openOverlayExplorer(),
                ui.tr("Restart SystemUI", "SystemUI റീസ്റ്റാർട്ട്"),
                ui.tr("Reloads status bar & QS", "സ്റ്റാറ്റസ് ബാർ റീലോഡ്"),
                v -> confirm(ui.tr("Restart SystemUI?", "SystemUI റീസ്റ്റാർട്ട്?"),
                        ui.tr("Screen blinks briefly.", "സ്ക്രീൻ കുറച്ച് സെക്കൻഡ് ബ്ലിങ്ക് ആകും."),
                        () -> runRootOrCopy("killall com.android.systemui", "SystemUI restart")));

        boolean stayAwake = SystemTweaks.safeGlobalInt(getContentResolver(), Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0) != 0;
        ui.addSwitchCard(content, ui.tr("Stay awake while charging", "ചാർജ് ചെയ്യുമ്പോൾ ഓൺ"), "",
                stayAwake, "ADB/Root", ui.p.warn, checked -> {
                    handleOutcome(SystemTweaks.putGlobalInt(this, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, checked ? 7 : 0, "Stay awake"));
                    render(true, false);
                });

        // Root Shell
        ui.addSection(content, ui.tr("Custom root shell", "കസ്റ്റം Root ഷെൽ"),
                ui.tr("Systemless guard blocks direct /system writes", "സുരക്ഷാ കവചം സജീവം"));
        LinearLayout shellCard = ui.card(false);
        EditText cmdInput = new EditText(this);
        cmdInput.setHint("e.g. getprop ro.build.version.oplusrom");
        cmdInput.setText(savedRootCmd);
        cmdInput.setTextColor(ui.p.text);
        cmdInput.setHintTextColor(ui.p.muted);
        cmdInput.setTypeface(Typeface.MONOSPACE);
        cmdInput.setBackground(ui.rounded(ui.p.cardSoft, 14, ui.p.border));
        cmdInput.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        cmdInput.addTextChangedListener(simpleWatcher(s -> savedRootCmd = s));
        shellCard.addView(cmdInput, ui.wrap());
        LinearLayout shBtns = ui.row();
        shBtns.setPadding(0, ui.dp(10), 0, 0);
        shBtns.addView(ui.button(ui.tr("Run as root", "റൺ ചെയ്യൂ"), true, v -> {
            String cmd = savedRootCmd.trim();
            if (cmd.isEmpty()) { toast(ui.tr("Enter a command", "കമാൻഡ് നൽകൂ")); return; }
            String danger = SafetyGuard.dangerousCommandReason(cmd);
            if (danger != null) {
                new AlertDialog.Builder(this).setTitle("Safety guard blocked").setMessage(danger)
                        .setPositiveButton("OK", null).show();
                return;
            }
            confirm("Execute as root?", cmd, () -> RootEngine.runAsync(cmd, "Shell", res -> {
                showResultDialog("Output", res); render(true, false);
            }));
        }), ui.weight(3));
        shBtns.addView(ui.button("History (" + RootEngine.getHistory().size() + ")", false, v -> showShellHistory()), ui.weight(2));
        shellCard.addView(shBtns);
        content.addView(shellCard, ui.cardLp());

        // ADB Batch Script + Backup & Rollback
        ui.addSection(content, ui.tr("ADB script & backup", "ADB സ്ക്രിപ്റ്റും ബാക്കപ്പും"), "");
        ui.addTileRow(content,
                ui.tr("Copy ADB Script", "ADB കോപ്പി"),
                ui.tr("Full setup without root", "Root ഇല്ലാതെ സെറ്റ് ചെയ്യാം"),
                v -> copyText("ADB script", RootEngine.buildAdbBatchScript(this, captureCurrentSnapshot())),
                ui.tr("Export .sh", ".sh സേവ്"),
                ui.tr("Save runnable batch file", "ഫയലായി സേവ് ചെയ്യാം"),
                v -> createDoc(REQ_EXPORT_ADB, "text/plain", "rock-customizer-adb.sh"));
        ui.addTileRow(content,
                ui.tr("Restore Snapshot", "പഴയപടി ആക്കുക"),
                ui.tr("Undo tweaks cleanly", "മാറ്റങ്ങൾ തിരിച്ചുവിടുക"),
                v -> confirm(ui.tr("Restore original snapshot?", "പഴയ സെറ്റിംഗ്സ് തിരിച്ചു കൊണ്ടുവരണോ?"),
                        SystemTweaks.snapshotSummary(this),
                        () -> SystemTweaks.restoreSnapshot(this, () -> { toast("Restored"); render(true, false); })),
                ui.tr("Export / Import JSON", "JSON ബാക്കപ്പ്"),
                ui.tr("Tap to export backup", "ബാക്കപ്പ് സേവ് ചെയ്യാം"),
                v -> createDoc(REQ_EXPORT_BACKUP, "application/json", "rock-customizer-v3.1-backup.json"));
        LinearLayout bkRow = ui.row();
        bkRow.addView(ui.pillBtn(ui.tr("Import JSON", "JSON ലോഡ്"), false, v -> pickForResult(REQ_IMPORT_BACKUP, "*/*")), ui.weight(2));
        bkRow.addView(ui.pillBtn(ui.tr("Capture Snapshot", "സ്നാപ്ഷോട്ട്"), false, v -> {
            SystemTweaks.captureOriginalSnapshot(this);
            toast(ui.tr("Snapshot saved", "സ്നാപ്ഷോട്ട് സേവ് ചെയ്തു"));
        }), ui.weight(2));
        bkRow.addView(ui.pillBtn(ui.tr("Reset App", "റീസെറ്റ്"), false, v -> confirm(
                ui.tr("Reset app choices?", "ആപ്പ് റീസെറ്റ് ചെയ്യണോ?"),
                ui.tr("Resets accent, mode, blur & language only.", "നിറവും തീമും മാത്രമേ റീസെറ്റ് ആകൂ."),
                () -> { prefs().edit().clear().apply(); render(true, false); })), ui.weight(2));
        content.addView(bkRow, ui.cardLp());
    }

    // =========================================================================
    // POWER → DEVICE CENTER (OPPO / realme / OnePlus — every device surface)
    // =========================================================================

    private void pageDevice() {
        ui.addSection(content, ui.tr("This device", "ഈ ഫോൺ"),
                ui.tr("Real values — unknown stays unknown", "യഥാർത്ഥ വിവരങ്ങൾ"));
        ui.addInfoCard(content, DeviceCompatibility.marketName() + " • " + DeviceCompatibility.skinLabel(),
                DeviceCompatibility.fullDeviceReport(this), ui.tr("Live", "ലൈവ്"), ui.p.accent);
        LinearLayout repRow = ui.row();
        repRow.addView(ui.button(ui.tr("Copy device report", "റിപ്പോർട്ട് കോപ്പി"), true,
                v -> copyText("Device report", DeviceCompatibility.fullDeviceReport(this))), ui.weight(2));
        repRow.addView(ui.button(ui.tr("Share", "ഷെയർ"), false,
                v -> shareText("Device report", DeviceCompatibility.fullDeviceReport(this))), ui.weight(2));
        content.addView(repRow, ui.cardLp());

        ui.addSection(content, ui.tr("Brand apps", "ബ്രാൻഡ് ആപ്പുകൾ"),
                ui.tr("Opens the real app if this phone has it", "ഉള്ള ആപ്പ് തുറക്കും"));
        for (int i = 0; i < DeviceCenter.BRAND_APPS.length; i += 2) {
            final String[] a = DeviceCenter.BRAND_APPS[i];
            final String[] b = i + 1 < DeviceCenter.BRAND_APPS.length ? DeviceCenter.BRAND_APPS[i + 1] : null;
            ui.addTileRow(content, a[0], brandAppSub(a), v -> openBrandApp(a),
                    b == null ? "" : b[0], b == null ? "" : brandAppSub(b),
                    b == null ? null : v -> openBrandApp(b));
        }

        ui.addSection(content, ui.tr("All settings pages", "എല്ലാ സെറ്റിംഗ്സും"),
                ui.tr("Real Android / ColorOS pages — nothing faked", "യഥാർത്ഥ പേജുകൾ"));
        settingsTiles(new String[][]{
                {"About phone", Settings.ACTION_DEVICE_INFO_SETTINGS},
                {"Software update", "android.settings.SYSTEM_UPDATE_SETTINGS"},
                {"Apps", Settings.ACTION_APPLICATION_SETTINGS},
                {"Default apps", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS},
                {"Notifications", Settings.ACTION_APP_NOTIFICATION_SETTINGS},
                {"Sound", Settings.ACTION_SOUND_SETTINGS},
                {"Display", Settings.ACTION_DISPLAY_SETTINGS},
                {"Battery", Settings.ACTION_BATTERY_SAVER_SETTINGS},
                {"Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS},
                {"Wi-Fi", Settings.ACTION_WIFI_SETTINGS},
                {"Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS},
                {"Mobile network", Settings.ACTION_DATA_ROAMING_SETTINGS},
                {"VPN", Settings.ACTION_VPN_SETTINGS},
                {"Location", Settings.ACTION_LOCATION_SOURCE_SETTINGS},
                {"Security", Settings.ACTION_SECURITY_SETTINGS},
                {"Fingerprint / Face", Settings.ACTION_BIOMETRIC_ENROLL},
                {"Privacy", Settings.ACTION_PRIVACY_SETTINGS},
                {"Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS},
                {"Language & input", Settings.ACTION_INPUT_METHOD_SETTINGS},
                {"Date & time", Settings.ACTION_DATE_SETTINGS},
                {"Developer options", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS},
                {"Backup", "android.settings.BACKUP_AND_RESET_SETTINGS"},
                {"Emergency", "android.settings.EMERGENCY_SETTINGS"},
                {"All settings", Settings.ACTION_SETTINGS},
        });

        ui.addSection(content, ui.tr("Quick controls", "വേഗ നിയന്ത്രണം"),
                ui.tr("No root", "Root വേണ്ട"));
        LinearLayout torchRow = ui.row();
        torchRow.addView(ui.pillBtn(ui.tr("Torch ON", "ടോർച്ച് ഓൺ"), false, v -> setTorch(true)), ui.weight(2));
        torchRow.addView(ui.pillBtn(ui.tr("Torch OFF", "ടോർച്ച് ഓഫ്"), false, v -> setTorch(false)), ui.weight(2));
        content.addView(torchRow, ui.cardLp());
        LinearLayout ringRow = ui.row();
        ringRow.addView(ui.pillBtn(ui.tr("Ring", "റിംഗ്"), false, v -> setRinger(AudioManager.RINGER_MODE_NORMAL)), ui.weight(2));
        ringRow.addView(ui.pillBtn(ui.tr("Vibrate", "വൈബ്രേറ്റ്"), false, v -> setRinger(AudioManager.RINGER_MODE_VIBRATE)), ui.weight(2));
        ringRow.addView(ui.pillBtn(ui.tr("Silent", "സൈലന്റ്"), false, v -> setRinger(AudioManager.RINGER_MODE_SILENT)), ui.weight(2));
        content.addView(ringRow, ui.cardLp());

        ui.addSection(content, ui.tr("Root and non-root", "Root ഉള്ളതും ഇല്ലാത്തതും"),
                ui.tr("Both supported — limits said plainly", "രണ്ടും സപ്പോർട്ട് — പരിധി വ്യക്തമായി"));
        ui.addInfoCard(content, ui.tr("Without root", "Root ഇല്ലാതെ"),
                ui.tr("Themes, wallpapers, gallery-image Home icons, app logo, brand apps, settings pages, torch, ringer and theme mixing work. System About-phone picture, status/navigation/Settings icons and system font belong to brand SystemUI/Settings and cannot be replaced by a normal app.",
                        "Themes, wallpaper, gallery icon, app logo, brand apps, settings, torch, theme mix — root ഇല്ലാതെ പ്രവർത്തിക്കും. About phone picture, status/nav/settings icons system-ന്റേതാണ്; സാധാരണ ആപ്പിന് മാറ്റാനാവില്ല."),
                ui.tr("No root", "Root വേണ്ട"), ui.p.ok);
        ui.addInfoCard(content, ui.tr("With root / ADB", "Root / ADB ഉണ്ടെങ്കിൽ"),
                ui.tr("Status-bar icon visibility, DPI, overlay enable/disable, app enable/disable and reboot tools work with real output. Replacing system icon artwork or the About-phone picture still needs a tested systemless overlay/LSPosed module for your exact ROM — this app does not write /system and does not fake it.",
                        "Status icons, DPI, overlay, app on/off, reboot — root/ADB വഴി യഥാർത്ഥത്തിൽ പ്രവർത്തിക്കും. System icon artwork / About picture മാറ്റാൻ നിങ്ങളുടെ ROM-ന് tested overlay module വേണം; /system-ൽ എഴുതില്ല, fake ചെയ്യില്ല."),
                "Root/ADB", ui.p.warn);

        ui.addSection(content, ui.tr("About-phone image", "About phone image"),
                ui.tr("Pick your image, check root, open the real page", "Image തിരഞ്ഞെടുക്കൂ, root പരിശോധിക്കൂ"));
        LinearLayout aboutCard = ui.card(true);
        if (aboutPhoto != null) {
            ImageView aboutIv = new ImageView(this);
            aboutIv.setImageBitmap(aboutPhoto);
            aboutIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            aboutIv.setClipToOutline(true);
            aboutIv.setBackground(ui.rounded(ui.p.cardSoft, 18, ui.p.border));
            aboutCard.addView(aboutIv, new LinearLayout.LayoutParams(-1, ui.dp(150)));
            aboutCard.addView(ui.spacer(10));
        }
        aboutCard.addView(ui.button(aboutPhoto == null
                        ? ui.tr("Choose gallery image", "Gallery image തിരഞ്ഞെടുക്കൂ")
                        : ui.tr("Change gallery image", "Gallery image മാറ്റുക"),
                false, v -> pickForResult(REQ_PICK_ABOUT_IMAGE, "image/*")));
        aboutCard.addView(ui.spacer(8));
        LinearLayout aboutRow = ui.row();
        aboutRow.addView(ui.pillBtn(ui.tr("Check root", "Root പരിശോധിക്കുക"), false,
                v -> runRootOrCopy("id; getprop ro.build.version.oplusrom; getprop ro.product.model", "Root check")), ui.weight(2));
        aboutRow.addView(ui.pillBtn(ui.tr("Open About phone", "About phone തുറക്കുക"), false,
                v -> openSettingsPage(Settings.ACTION_DEVICE_INFO_SETTINGS)), ui.weight(2));
        aboutCard.addView(aboutRow);
        if (aboutPhoto != null) {
            aboutCard.addView(ui.spacer(8));
            aboutCard.addView(ui.button(ui.tr("Use this image as Home wallpaper", "ഈ image Home wallpaper ആക്കുക"),
                    true, v -> new Thread(() -> {
                        try {
                            WallpaperStudio.applyWallpaper(this, aboutPhoto, WallpaperManager.FLAG_SYSTEM);
                            runOnUiThread(() -> toast(ui.tr("Home wallpaper set", "Home wallpaper സെറ്റ് ചെയ്തു")));
                        } catch (Exception e) {
                            runOnUiThread(() -> toast(ui.tr("Wallpaper failed: ", "Wallpaper ആയില്ല: ") + e.getMessage()));
                        }
                    }).start()));
        }
        aboutCard.addView(ui.tv(ui.tr("Honest: no-root cannot change the system About-phone picture. Root alone is not enough either — it needs a tested overlay module for your exact ROM. Your chosen image is previewed here and can be used as wallpaper today; nothing is faked as applied.",
                "സത്യം: root ഇല്ലാതെ About phone picture മാറ്റാനാവില്ല. Root മാത്രം പോരാ — ROM-ന് tested overlay module വേണം. Image ഇവിടെ preview ചെയ്യാം, wallpaper ആക്കാം."),
                ui.ts(11), ui.p.muted, false));
        content.addView(aboutCard, ui.cardLp());

        ui.addSection(content, ui.tr("Status / navigation / Settings icons", "Status / navigation / Settings icons"),
                ui.tr("Real routes, root tier said plainly", "യഥാർത്ഥ വഴികൾ"));
        ui.addTileRow(content,
                ui.tr("Status-bar icons", "Status-bar icons"), ui.tr("Show/hide — ADB/root", "കാണിക്കുക/മറയ്ക്കുക — ADB/root"),
                v -> { expandIcons = true; switchTab(3); },
                ui.tr("Gallery icon", "Gallery icon"), ui.tr("Your image, no root", "നിങ്ങളുടെ image, root വേണ്ട"),
                v -> { customIconStyle = 7; switchTab(2); });
        ui.addTileRow(content,
                ui.tr("Navigation & gestures", "Navigation & gestures"), ui.tr("Brand Personalizations", "Brand Personalizations"),
                v -> DeviceCompatibility.openPersonalizations(this),
                ui.tr("Settings icons", "Settings icons"), ui.tr("Theme Store / Personalizations", "Theme Store / Personalizations"),
                v -> DeviceCompatibility.openThemeStore(this));
        ui.addTileRow(content,
                ui.tr("Overlay explorer", "Overlay explorer"), ui.tr("Root — list/enable overlays", "Root — overlays"),
                v -> openOverlayExplorer(),
                ui.tr("Icon styles", "Icon styles"), ui.tr("8 own designs, no copy", "8 സ്വന്തം designs"),
                v -> switchTab(2));
        ui.addInfoCard(content, ui.tr("Custom system icon artwork", "System icon artwork"),
                ui.tr("A gallery image can become your Home-screen icon today (no root). Replacing the actual status-bar, navigation-bar or Settings icon artwork needs a tested root overlay/LSPosed module for your exact ROM; visibility and brand styles are the real routes above.",
                        "Gallery image Home-screen icon ആക്കാം (root വേണ്ട). യഥാർത്ഥ status/nav/settings icon artwork മാറ്റാൻ ROM-ന് tested root overlay module വേണം."),
                ui.tr("Honest", "സത്യം"), ui.p.warn);

        ui.addSection(content, ui.tr("Root / ADB device tools", "Root / ADB ടൂളുകൾ"),
                ui.tr("Real output shown; ADB copy if no root", "യഥാർത്ഥ output കാണിക്കും"));
        ui.addTileRow(content,
                "getprop (skin)", "oplus / realme / oxygen", v -> runRootOrCopy(
                        "getprop ro.build.version.oplusrom; getprop ro.build.version.realmeui; getprop ro.oxygen.version; getprop ro.build.fingerprint",
                        "Skin props"),
                ui.tr("Battery dump", "ബാറ്ററി വിവരം"), "dumpsys battery",
                v -> runRootOrCopy("dumpsys battery", "Battery"));
        ui.addTileRow(content,
                ui.tr("Display size", "ഡിസ്‌പ്ലേ വലിപ്പം"), "wm size / density",
                v -> runRootOrCopy("wm size; wm density", "Display"),
                "SELinux", "getenforce (read only)",
                v -> runRootOrCopy("getenforce", "SELinux"));

        LinearLayout pkgCard = ui.card(false);
        pkgCard.addView(ui.tv(ui.tr("Overlay / app package", "പാക്കേജ് പേര്"), ui.ts(14), ui.p.text, true));
        EditText pkgInput = new EditText(this);
        pkgInput.setHint("com.example.overlay");
        pkgInput.setTextColor(ui.p.text);
        pkgInput.setHintTextColor(ui.p.muted);
        pkgInput.setTypeface(Typeface.MONOSPACE);
        pkgInput.setBackground(ui.rounded(ui.p.cardSoft, 14, ui.p.border));
        pkgInput.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        LinearLayout.LayoutParams pkgLp = ui.wrap();
        pkgLp.setMargins(0, ui.dp(10), 0, 0);
        pkgCard.addView(pkgInput, pkgLp);
        LinearLayout ovRow = ui.row();
        ovRow.setPadding(0, ui.dp(10), 0, 0);
        ovRow.addView(ui.pillBtn(ui.tr("Overlay ON", "ഓവർലേ ഓൺ"), false,
                v -> runPackageCmd(DeviceCenter.overlayCommand(pkgInput.getText().toString(), true), "Overlay enable")), ui.weight(2));
        ovRow.addView(ui.pillBtn(ui.tr("Overlay OFF", "ഓവർലേ ഓഫ്"), false,
                v -> runPackageCmd(DeviceCenter.overlayCommand(pkgInput.getText().toString(), false), "Overlay disable")), ui.weight(2));
        pkgCard.addView(ovRow);
        LinearLayout appRow = ui.row();
        appRow.setPadding(0, ui.dp(6), 0, 0);
        appRow.addView(ui.pillBtn(ui.tr("Enable app", "ആപ്പ് ഓൺ"), false,
                v -> runPackageCmd(DeviceCenter.appStateCommand(pkgInput.getText().toString(), true), "Enable app")), ui.weight(2));
        appRow.addView(ui.pillBtn(ui.tr("Disable app", "ആപ്പ് ഓഫ്"), false, v -> {
            String cmd = DeviceCenter.appStateCommand(pkgInput.getText().toString(), false);
            if (cmd.isEmpty()) { toast(ui.tr("Enter a valid package name", "ശരിയായ പാക്കേജ് പേര് നൽകൂ")); return; }
            confirm(ui.tr("Disable this app?", "ആപ്പ് ഓഫ് ചെയ്യണോ?"),
                    ui.tr("System apps can break the phone. Enable brings it back.",
                            "System app ഓഫ് ചെയ്താൽ ഫോൺ പ്രശ്നമാകാം. Enable ചെയ്താൽ തിരിച്ചു വരും."),
                    () -> runRootOrCopy(cmd, "Disable app"));
        }), ui.weight(2));
        pkgCard.addView(appRow);
        content.addView(pkgCard, ui.cardLp());

        LinearLayout bootRow = ui.row();
        bootRow.addView(ui.pillBtn(ui.tr("Reboot", "റീബൂട്ട്"), false, v -> confirm(
                ui.tr("Reboot now?", "ഇപ്പോൾ റീബൂട്ട്?"), "", () -> runRootOrCopy("reboot", "Reboot"))), ui.weight(2));
        bootRow.addView(ui.pillBtn("Recovery", false, v -> confirm(
                ui.tr("Reboot to recovery?", "Recovery-യിലേക്ക്?"),
                ui.tr("Root only. Phone restarts into recovery.", "Root വേണം."),
                () -> runRootOrCopy("reboot recovery", "Recovery"))), ui.weight(2));
        bootRow.addView(ui.pillBtn("Bootloader", false, v -> confirm(
                ui.tr("Reboot to bootloader?", "Bootloader-ലേക്ക്?"),
                ui.tr("Root only. This does not unlock anything.", "Root വേണം. Unlock ആകില്ല."),
                () -> runRootOrCopy("reboot bootloader", "Bootloader"))), ui.weight(2));
        content.addView(bootRow, ui.cardLp());

        ui.addInfoCard(content, ui.tr("Honest limits", "സത്യസന്ധമായ പരിധി"),
                ui.tr("IMEI/serial reading, OTA install, bootloader unlock, carrier unlock, system font and SystemUI restyle cannot be done by this app — they need brand/privileged surfaces or a tested root overlay module. Buttons above open the real page or say the tier needed; nothing is faked.",
                        "IMEI, OTA install, bootloader unlock, system font, SystemUI മാറ്റം — ഇവ ഈ ആപ്പിന് ചെയ്യാനാവില്ല. മുകളിലെ ബട്ടണുകൾ യഥാർത്ഥ പേജ് തുറക്കും അല്ലെങ്കിൽ വേണ്ട tier പറയും."),
                ui.tr("Honest", "സത്യം"), ui.p.warn);
    }

    private String brandAppSub(String[] group) {
        return DeviceCompatibility.brandAppInstalled(this, group)
                ? ui.tr("Installed — tap to open", "ഉണ്ട് — തുറക്കാൻ അമർത്തൂ")
                : ui.tr("Not on this phone", "ഈ ഫോണിൽ ഇല്ല");
    }

    private void openBrandApp(String[] group) {
        if (!DeviceCompatibility.openBrandApp(this, group))
            toast(group[0] + ui.tr(" not found on this phone", " ഈ ഫോണിൽ കണ്ടില്ല"));
    }

    private void settingsTiles(String[][] pages) {
        for (int i = 0; i < pages.length; i += 2) {
            final String[] a = pages[i];
            final String[] b = i + 1 < pages.length ? pages[i + 1] : null;
            ui.addTileRow(content, a[0], ui.tr("Open real page", "യഥാർത്ഥ പേജ്"),
                    v -> openSettingsPage(a[1]),
                    b == null ? "" : b[0], b == null ? "" : ui.tr("Open real page", "യഥാർത്ഥ പേജ്"),
                    b == null ? null : v -> openSettingsPage(b[1]));
        }
    }

    private void openSettingsPage(String action) {
        Intent intent = new Intent(action);
        if (Settings.ACTION_APP_NOTIFICATION_SETTINGS.equals(action))
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        if (!DeviceCompatibility.openFirstAvailable(this, intent, new Intent(Settings.ACTION_SETTINGS)))
            toast(ui.tr("Settings page not available", "പേജ് കണ്ടില്ല"));
    }

    private void setTorch(boolean on) {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) { toast(ui.tr("No camera service", "ക്യാമറ ഇല്ല")); return; }
            for (String id : cm.getCameraIdList()) {
                Boolean flash = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (flash != null && flash) {
                    cm.setTorchMode(id, on);
                    toast(on ? ui.tr("Torch ON", "ടോർച്ച് ഓൺ") : ui.tr("Torch OFF", "ടോർച്ച് ഓഫ്"));
                    return;
                }
            }
            toast(ui.tr("No flashlight on this phone", "ടോർച്ച് ഇല്ല"));
        } catch (Exception e) {
            toast(ui.tr("Torch failed: ", "ടോർച്ച് പറ്റിയില്ല: ") + e.getMessage());
        }
    }

    private void setRinger(int mode) {
        try {
            if (mode == AudioManager.RINGER_MODE_SILENT) {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null && !nm.isNotificationPolicyAccessGranted()) {
                    toast(ui.tr("Allow Do Not Disturb access for Silent", "Silent-ന് DND അനുമതി നൽകൂ"));
                    DeviceCompatibility.openFirstAvailable(this,
                            new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                            new Intent(Settings.ACTION_SOUND_SETTINGS));
                    return;
                }
            }
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            am.setRingerMode(mode);
            toast(mode == AudioManager.RINGER_MODE_SILENT ? ui.tr("Silent", "സൈലന്റ്")
                    : mode == AudioManager.RINGER_MODE_VIBRATE ? ui.tr("Vibrate", "വൈബ്രേറ്റ്")
                    : ui.tr("Ring", "റിംഗ്"));
        } catch (Exception e) {
            toast(ui.tr("Ringer change blocked by system", "സിസ്റ്റം തടഞ്ഞു"));
        }
    }

    private void runPackageCmd(String cmd, String title) {
        if (cmd == null || cmd.isEmpty()) {
            toast(ui.tr("Enter a valid package name", "ശരിയായ പാക്കേജ് പേര് നൽകൂ"));
            return;
        }
        runRootOrCopy(cmd, title);
    }

    private void pageHelp() {
        ui.addInfoCard(content, ui.tr("What works without root", "Root ഇല്ലാതെ പ്രവർത്തിക്കുന്നവ"),
                ui.tr("Blurred & frosted wallpapers (Blur/Dim/Saturation/Vignette + Crisp Lock/Blurred Home), 6 live App Logos (incl. Wine Velvet), Custom Home-Screen Icon Studio, 10 Gradients, Custom 2-color studio, Font size, Brightness, Timeout, Auto-rotate, Battery %, 12/24h, Live volume sliders, Haptics/Sounds, Theme inspector, Systemless module builder, Backup/Restore, Diagnostics & Package scanner.",
                        "ബ്ലർ വാൾപേപ്പറുകൾ, Wine Velvet ഉൾപ്പെടെ 6 ആപ്പ് ലോഗോകൾ, കസ്റ്റം ഐക്കൺ സ്റ്റുഡിയോ, ഫോണ്ട്, ബ്രൈറ്റ്‌നസ്, വോളിയം, തീം ഇൻസ്പെക്ടർ, മൊഡ്യൂൾ ബിൽഡർ, ബാക്കപ്പ്."),
                ui.tr("No root", "Root വേണ്ട"), ui.p.ok);
        ui.addInfoCard(content, "ADB / Shizuku (no root)",
                ui.tr("One-time WRITE_SECURE_SETTINGS unlock gives animation speed (0×–1.5×), system blur lag-fix, 15 status bar icon toggles, clock seconds, and stay awake.",
                        "ഒറ്റത്തവണ ADB/Shizuku പെർമിഷൻ നൽകിയാൽ ആനിമേഷൻ വേഗത, ബ്ലർ ഓഫ്, സ്റ്റാറ്റസ് ബാർ ഐക്കൺ മാനേജർ എന്നിവ ലഭിക്കും."),
                "1-time", ui.p.accent);
        ui.addInfoCard(content, ui.tr("Live diagnostics", "ഡയഗ്നോസ്റ്റിക്സ്"), buildDiagnostics(), ui.tr("Live", "ലൈവ്"), ui.p.accent);
        LinearLayout dRow = ui.row();
        dRow.addView(ui.button(ui.tr("Copy report", "കോപ്പി"), true, v -> copyText("Diagnostics", buildDiagnostics())), ui.weight(2));
        dRow.addView(ui.button(ui.tr("Share", "ഷെയർ"), false, v -> shareText("Diagnostics", buildDiagnostics())), ui.weight(2));
        content.addView(dRow, ui.cardLp());

        ui.addAction(content, (expandPackages ? "▾ " : "▸ ") + ui.tr("OPPO / realme / OnePlus package scanner", "പാക്കേജ് സ്കാനർ"),
                false, v -> { expandPackages = !expandPackages; render(true, false); });
        if (expandPackages) {
            LinearLayout pkgCard = ui.card(false);
            for (DeviceCompatibility.PackageEntry e : DeviceCompatibility.scanKnownPackages(this)) {
                LinearLayout row = ui.row();
                row.setPadding(0, ui.dp(5), 0, ui.dp(5));
                LinearLayout tx = ui.col();
                tx.addView(ui.tv(e.label, ui.ts(12.5f), ui.p.text, true));
                tx.addView(ui.tv(e.packageName + (e.installed && !e.versionName.isEmpty() ? " • v" + e.versionName : ""),
                        ui.ts(10.5f), ui.p.muted, false));
                row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
                row.addView(ui.softChip(e.installed ? "OK" : "—", e.installed ? ui.p.ok : ui.p.muted));
                pkgCard.addView(row);
            }
            content.addView(pkgCard, ui.cardLp());
        }

        ui.addTileRow(content, "GitHub Repo", "SayanthRock/Coloros-themes", v -> openUrl(REPO_URL),
                ui.tr("Releases", "റിലീസുകൾ"), ui.tr("APK & module ZIP downloads", "പുതിയ APK & ZIP"), v -> openUrl(RELEASES_URL));
    }

    // =========================================================================
    // HELPERS, PICKERS & DIALOGS
    // =========================================================================

    private void addMatrixLine(LinearLayout parent, String label, boolean ok) {
        LinearLayout r = ui.row();
        r.setPadding(0, ui.dp(4), 0, ui.dp(4));
        r.addView(ui.tv(label, ui.ts(12.5f), ui.p.text, false), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(ui.softChip(ok ? "Active" : "Off", ok ? ui.p.ok : ui.p.muted));
        parent.addView(r);
    }

    private void applyDensity(int dpi) {
        confirm("Set DPI to " + dpi + "?", "Undo anytime with Reset DPI.", () -> runRootOrCopy("wm density " + dpi, "DPI " + dpi));
    }

    private void showCustomDpiDialog() {
        EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf(getResources().getDisplayMetrics().densityDpi));
        new AlertDialog.Builder(this).setTitle("Custom DPI (240–640)").setView(et)
                .setPositiveButton("Apply", (d, w) -> {
                    try {
                        int val = Integer.parseInt(et.getText().toString().trim());
                        if (val >= 240 && val <= 640) applyDensity(val);
                        else toast("Use 240–640");
                    } catch (NumberFormatException ignored) { toast("Invalid number"); }
                }).setNegativeButton("Cancel", null).show();
    }

    private void openOverlayExplorer() {
        if (!RootEngine.isRootGrantedCached()) {
            showNeedsPowerDialog("adb shell cmd overlay list");
            return;
        }
        RootEngine.runAsync("cmd overlay list", "Overlays", res -> {
            if (!res.isOk()) { showResultDialog("Overlays", res); return; }
            LinearLayout box = ui.col();
            box.setPadding(ui.dp(14), ui.dp(8), ui.dp(14), 0);
            EditText filter = new EditText(this);
            filter.setHint("Filter (oplus, systemui, settings)");
            box.addView(filter, ui.wrap());
            ScrollView sv = new ScrollView(this);
            TextView out = new TextView(this);
            out.setTextSize(11.5f);
            out.setTypeface(Typeface.MONOSPACE);
            out.setTextIsSelectable(true);
            out.setText(res.output);
            sv.addView(out);
            box.addView(sv, new LinearLayout.LayoutParams(-1, ui.dp(340)));
            final String[] lines = res.output.split("\n");
            filter.addTextChangedListener(simpleWatcher(q -> {
                String n = q.trim().toLowerCase(Locale.US);
                if (n.isEmpty()) { out.setText(res.output); return; }
                StringBuilder sb = new StringBuilder();
                for (String ln : lines) if (ln.toLowerCase(Locale.US).contains(n)) sb.append(ln).append('\n');
                out.setText(sb.length() == 0 ? "(no matches)" : sb.toString().trim());
            }));
            new AlertDialog.Builder(this).setTitle("Overlay Explorer").setView(box)
                    .setPositiveButton("Copy", (d, w) -> copyText("Overlays", res.output))
                    .setNegativeButton("Close", null).show();
        });
    }

    private void showShellHistory() {
        List<RootEngine.LogEntry> logs = RootEngine.getHistory();
        if (logs.isEmpty()) { toast("No commands yet"); return; }
        StringBuilder sb = new StringBuilder();
        for (RootEngine.LogEntry e : logs) {
            sb.append('[').append(e.time).append("] ").append(e.title)
                    .append(" (exit=").append(e.exitCode).append(")\n$ ").append(e.command)
                    .append('\n').append(e.output).append("\n\n");
        }
        String full = sb.toString().trim();
        new AlertDialog.Builder(this).setTitle("Shell history").setMessage(full)
                .setPositiveButton("Copy", (d, w) -> copyText("History", full))
                .setNeutralButton("Clear", (d, w) -> { RootEngine.clearHistory(); render(true, false); })
                .setNegativeButton("Close", null).show();
    }

    private void handleOutcome(SystemTweaks.Outcome outcome) {
        if (outcome.isOk()) toast(outcome.message);
        else if (outcome.status == SystemTweaks.Status.NEED_WRITE_SETTINGS) {
            new AlertDialog.Builder(this).setTitle(ui.tr("Permission required", "പെർമിഷൻ വേണം"))
                    .setMessage(outcome.message)
                    .setPositiveButton(ui.tr("Open Settings", "തുറക്കൂ"), (d, w) -> requestWriteSettings())
                    .setNeutralButton("Copy ADB", (d, w) -> copyText("ADB grant", RootEngine.grantWriteSettingsCmd(this)))
                    .setNegativeButton("Close", null).show();
        } else if (outcome.status == SystemTweaks.Status.NEED_SECURE_OR_ROOT) {
            showNeedsPowerDialog(outcome.adbCommand);
        } else toast(outcome.message);
    }

    private void showNeedsPowerDialog(String adbCmd) {
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(ui.tr("Needs ADB/Shizuku or Root", "ADB/Shizuku അല്ലെങ്കിൽ Root വേണം"))
                .setMessage(adbCmd)
                .setPositiveButton("Copy ADB", (d, w) -> copyText("ADB", adbCmd))
                .setNegativeButton("Close", null);
        if (RootEngine.hasRootBinaryOrManager(this)) b.setNeutralButton("Grant Root", (d, w) -> showRootPrompt());
        else if (DeviceCompatibility.hasShizuku(this)) b.setNeutralButton("Open Shizuku", (d, w) ->
                DeviceCompatibility.launchPackage(this, DeviceCompatibility.SHIZUKU_PACKAGE));
        b.show();
    }

    private void runRootOrCopy(String rootCmd, String title) {
        if (RootEngine.isRootGrantedCached()) RootEngine.runAsync(rootCmd, title, res -> showResultDialog(title, res));
        else showNeedsPowerDialog("adb shell " + rootCmd);
    }

    private void showResultDialog(String title, RootEngine.Result res) {
        String text = "exit=" + res.exitCode + "\n\n" + res.output;
        new AlertDialog.Builder(this).setTitle(title).setMessage(text)
                .setPositiveButton("Copy", (d, w) -> copyText(title, text))
                .setNegativeButton("Close", null).show();
    }

    private void requestWriteSettings() {
        try { startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        catch (ActivityNotFoundException e) { DeviceCompatibility.openAppInfo(this, getPackageName()); }
    }

    private void pickImage() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(pick, REQ_PICK_IMAGE); } catch (ActivityNotFoundException e) { toast("No picker"); }
    }

    private void pickSound(int type) {
        if (!RootEngine.canWriteSettings(this) && !RootEngine.isRootGrantedCached()) {
            handleOutcome(new SystemTweaks.Outcome(SystemTweaks.Status.NEED_WRITE_SETTINGS,
                    "Allow Modify system settings first", RootEngine.grantWriteSettingsCmd(this)));
            return;
        }
        prefs().edit().putInt("sound_type", type).apply();
        Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, RingtoneManager.getActualDefaultRingtoneUri(this, type));
        try { startActivityForResult(i, REQ_PICK_SOUND); } catch (ActivityNotFoundException e) { toast("No sound picker"); }
    }

    private void pickForResult(int req, String mime) {
        try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime), req); }
        catch (ActivityNotFoundException e) { toast("No file picker"); }
    }

    private void createDoc(int req, String mime, String title) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(mime).putExtra(Intent.EXTRA_TITLE, title);
        try { startActivityForResult(i, req); } catch (ActivityNotFoundException e) { toast("No file manager"); }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_PICK_IMAGE) {
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (SecurityException ignored) { }
            usingLiveWallpaperBmp = false;
            rawPreviewKey = "";
            effectPreviewKey = "";
            prefs().edit().putString("photo_uri", uri.toString()).putString("preview_mode", "photo").apply();
            toast(ui.tr("Photo loaded — adjust Blur/Dim and apply!", "ഫോട്ടോ ലോഡ് ചെയ്തു!"));
            render(true, false);
        } else if (requestCode == REQ_PICK_ICON_IMAGE) {
            new Thread(() -> {
                try {
                    Bitmap bmp = WallpaperStudio.decodeSafePhoto(this, uri, 512, 512);
                    runOnUiThread(() -> {
                        customIconPhoto = bmp;
                        customIconStyle = 7;
                        toast(ui.tr("Gallery image set as icon style", "Gallery image icon ആയി"));
                        render(true, false);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> toast(ui.tr("Could not read that image", "Image വായിക്കാൻ കഴിഞ്ഞില്ല")));
                }
            }).start();
        } else if (requestCode == REQ_PICK_ABOUT_IMAGE) {
            new Thread(() -> {
                try {
                    Bitmap bmp = WallpaperStudio.decodeSafePhoto(this, uri, 720, 720);
                    runOnUiThread(() -> {
                        aboutPhoto = bmp;
                        toast(ui.tr("About-phone image preview ready", "About phone image preview തയ്യാറായി"));
                        render(true, false);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> toast(ui.tr("Could not read that image", "Image വായിക്കാൻ കഴിഞ്ഞില്ല")));
                }
            }).start();
        } else if (requestCode == REQ_INSPECT_THEME) {
            toast(ui.tr("Reading .theme package…", ".theme പാക്കേജ് വായിക്കുന്നു…"));
            new Thread(() -> {
                ThemePackageInspector.ImportedTheme imported = ThemePackageInspector.importTheme(this, uri);
                runOnUiThread(() -> showImportedThemeDialog(imported));
            }).start();
        } else if (requestCode == REQ_EXPORT_THEME) {
            final ThemePackCodec.ThemePack pack = pendingExportPack;
            pendingExportPack = null;
            if (pack == null) return;
            toast(ui.tr("Building .theme package…", ".theme നിർമ്മിക്കുന്നു…"));
            new Thread(() -> {
                String msg;
                try {
                    int[] sz = WallpaperStudio.screenSize(this);
                    Bitmap crisp = WallpaperStudio.renderGradient(sz[0], sz[1],
                            pack.gradientStart, pack.gradientEnd, pack.gradientStyle);
                    Bitmap blurred = WallpaperStudio.applyEffects(crisp,
                            pack.blurPct, pack.dimPct, pack.satPct, pack.vignette);
                    Bitmap preview = WallpaperStudio.renderGradient(360, 640,
                            pack.gradientStart, pack.gradientEnd, pack.gradientStyle);
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        ThemePackageInspector.exportThemeArchive(out, pack, crisp, blurred, preview);
                    }
                    crisp.recycle();
                    blurred.recycle();
                    preview.recycle();
                    msg = pack.name + ".theme exported!";
                } catch (Exception e) {
                    msg = "Export failed: " + e.getMessage();
                }
                final String outMsg = msg;
                runOnUiThread(() -> toast(outMsg));
            }).start();
        } else if (requestCode == REQ_EXPORT_MODULE) {
            new Thread(() -> {
                ThemeModuleBuilder.ModuleConfig cfg = new ThemeModuleBuilder.ModuleConfig(
                        moduleNameDraft, moduleRefreshDraft, moduleAnimDraft, moduleBatteryDraft,
                        ContrastUtils.toHexRgb(ui.p.accent), ThemeTargetRegistry.selectedId(this), moduleBlurOffDraft);
                String msg;
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    ThemeModuleBuilder.writeZip(out, cfg);
                    msg = "Module ZIP exported!";
                } catch (Exception e) { msg = "Export failed: " + e.getMessage(); }
                final String outMsg = msg;
                runOnUiThread(() -> toast(outMsg));
            }).start();
        } else if (requestCode == REQ_PICK_SOUND) {
            Uri picked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ? data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri.class)
                    : data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (picked != null) {
                try {
                    RingtoneManager.setActualDefaultRingtoneUri(this, prefs().getInt("sound_type", RingtoneManager.TYPE_RINGTONE), picked);
                    toast("Sound updated");
                } catch (Exception e) { toast("Failed: " + e.getMessage()); }
            }
        } else if (requestCode == REQ_EXPORT_BACKUP) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(BackupCodec.encode(captureCurrentSnapshot()).toString(2).getBytes(StandardCharsets.UTF_8));
                toast("Backup exported");
            } catch (Exception e) { toast("Export failed: " + e.getMessage()); }
        } else if (requestCode == REQ_IMPORT_BACKUP) {
            try (InputStream in = getContentResolver().openInputStream(uri);
                 BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                applySnapshot(BackupCodec.decode(sb.toString()));
            } catch (Exception e) { toast("Invalid backup file"); }
        } else if (requestCode == REQ_EXPORT_ADB) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(RootEngine.buildAdbBatchScript(this, captureCurrentSnapshot()).getBytes(StandardCharsets.UTF_8));
                toast("ADB script exported");
            } catch (Exception e) { toast("Export failed: " + e.getMessage()); }
        }
    }

    private BackupCodec.Snapshot captureCurrentSnapshot() {
        BackupCodec.Snapshot s = new BackupCodec.Snapshot();
        s.accent = prefs().getInt("accent", 1);
        s.uiMode = prefs().getString("ui_mode", "dark");
        s.gradient = prefs().getInt("gradient", 1);
        s.customColorStart = prefs().getInt("custom_start", 0xFF210710);
        s.customColorEnd = prefs().getInt("custom_end", 0xFFD94E73);
        s.customStyle = prefs().getInt("custom_style", 0);
        s.blurPct = blurPct();
        s.dimPct = dimPct();
        s.satPct = satPct();
        s.blurVignette = blurVig();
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
                .putInt("blur_pct", s.blurPct)
                .putInt("dim_pct", s.dimPct)
                .putInt("sat_pct", s.satPct)
                .putBoolean("blur_vignette", s.blurVignette)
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
                s.autoBrightness ? Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC : Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, "Auto brightness");
        if (!s.autoBrightness) SystemTweaks.putSystemInt(this, Settings.System.SCREEN_BRIGHTNESS, s.brightness, "Brightness");
        if (s.refreshRate > 0f) SystemTweaks.setRefreshRate(this, s.refreshRate);
        if (!s.animationScale.isEmpty()) SystemTweaks.setAllAnimations(this, s.animationScale);
        SystemTweaks.putGlobalInt(this, "disable_window_blurs", s.disableBlurs ? 1 : 0, "Window blurs");
        SystemTweaks.putSecureString(this, "icon_blacklist", s.iconBlacklist, "Icon blacklist");
        toast("Backup restored");
        render(true, false);
    }

    private String buildDiagnostics() {
        return "Rock ColorOS Customizer v" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")\n"
                + DeviceCompatibility.supportReport(this)
                + "Active Logo: " + currentLogo().label + "\n"
                + "Pinned Shortcuts Supported: " + IconStudio.supportsPinnedShortcuts(this) + "\n"
                + "3P Launchers: " + detectThirdPartyLaunchers() + "\n"
                + "Access Level: " + RootEngine.accessBadge(this) + "\n"
                + "WRITE_SETTINGS: " + RootEngine.canWriteSettings(this) + "\n"
                + "WRITE_SECURE_SETTINGS: " + RootEngine.hasWriteSecureSettings(this) + "\n"
                + "Root Verified: " + RootEngine.isRootGrantedCached() + "\n"
                + "Blur Preset: blur=" + blurPct() + "% dim=" + dimPct() + "% sat=" + satPct() + "% vig=" + blurVig() + "\n"
                + "Theme Target: " + ThemeTargetRegistry.status(this);
    }

    private void confirm(String title, String message, Runnable onYes) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setPositiveButton(ui.tr("Yes, do it", "അതെ"), (d, w) -> onYes.run())
                .setNegativeButton(ui.tr("Cancel", "റദ്ദാക്കൂ"), null).show();
    }

    private void copyText(String label, String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) { cm.setPrimaryClip(ClipData.newPlainText(label, value)); toast(ui.tr("Copied", "കോപ്പി ചെയ്തു")); }
    }

    private void shareText(String subject, String value) {
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, value);
        try { startActivity(Intent.createChooser(i, subject)); } catch (ActivityNotFoundException e) { copyText(subject, value); }
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (ActivityNotFoundException e) { copyText("Link", url); }
    }

    private TextWatcher simpleWatcher(java.util.function.Consumer<String> onText) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { onText.accept(s == null ? "" : s.toString()); }
        };
    }

    private void showImportedThemeDialog(ThemePackageInspector.ImportedTheme imported) {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = ui.col();
        int pad = ui.dp(14);
        box.setPadding(pad, ui.dp(8), pad, ui.dp(8));

        box.addView(ui.tv(imported.title, ui.ts(16), ui.p.text, true));
        box.addView(ui.tv(ui.tr("Author: ", "നിർമ്മാതാവ്: ") + imported.author, ui.ts(12), ui.p.muted, false));
        box.addView(ui.spacer(8));

        // Preview strip of any extracted images
        Bitmap hero = imported.lockBitmap != null ? imported.lockBitmap
                : (imported.homeBitmap != null ? imported.homeBitmap
                : (!imported.previews.isEmpty() ? imported.previews.get(0).bitmap : null));
        if (imported.lockBitmap != null || imported.homeBitmap != null || !imported.previews.isEmpty()) {
            HorizontalScrollView strip = new HorizontalScrollView(this);
            strip.setHorizontalScrollBarEnabled(false);
            LinearLayout row = ui.row();
            if (imported.lockBitmap != null) addThumb(row, imported.lockBitmap, "Lock");
            if (imported.homeBitmap != null) addThumb(row, imported.homeBitmap, "Home");
            for (ThemePackageInspector.NamedBitmap nb : imported.previews) {
                addThumb(row, nb.bitmap, "Preview");
            }
            strip.addView(row);
            box.addView(strip);
            box.addView(ui.spacer(10));
        }

        if (imported.rockPack != null) {
            box.addView(ui.button(ui.tr("Apply & save Rock theme (1 tap)", "തീം പ്രയോഗിച്ച് സേവ് ചെയ്യൂ"), true, v -> {
                MyThemesStore.save(this, imported.rockPack);
                applyThemePack(imported.rockPack);
            }));
            box.addView(ui.spacer(6));
        }

        if (hero != null) {
            final Bitmap lockSrc = imported.lockBitmap != null ? imported.lockBitmap : hero;
            final Bitmap homeSrc = imported.homeBitmap != null ? imported.homeBitmap : hero;
            LinearLayout wRow = ui.row();
            wRow.addView(ui.pillBtn(ui.tr("Set Lock", "ലോക്ക്"), false, v -> applyExtractedBitmap(lockSrc, WallpaperManager.FLAG_LOCK, false)), ui.weight(2));
            wRow.addView(ui.pillBtn(ui.tr("Set Home", "ഹോം"), false, v -> applyExtractedBitmap(homeSrc, WallpaperManager.FLAG_SYSTEM, false)), ui.weight(2));
            wRow.addView(ui.pillBtn(ui.tr("Blur Home", "ബ്ലർ ഹോം"), true, v -> applyExtractedBitmap(homeSrc, WallpaperManager.FLAG_SYSTEM, true)), ui.weight(2));
            box.addView(wRow);
            box.addView(ui.spacer(8));
        }

        TextView rep = ui.tv(imported.report, 11.5f, ui.p.muted, false);
        rep.setTypeface(Typeface.MONOSPACE);
        rep.setTextIsSelectable(true);
        box.addView(rep);
        sv.addView(box);

        new AlertDialog.Builder(this)
                .setTitle(ui.tr("Imported .theme package", ".theme പാക്കേജ്"))
                .setView(sv)
                .setPositiveButton(ui.tr("Copy report", "കോപ്പി"), (d, w) -> copyText("Theme report", imported.report))
                .setNegativeButton(ui.tr("Close", "അടയ്ക്കൂ"), null)
                .show();
    }

    private void addThumb(LinearLayout row, Bitmap bmp, String caption) {
        LinearLayout col = ui.col();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageBitmap(bmp);
        iv.setClipToOutline(true);
        iv.setBackground(ui.rounded(0xFF000000, 12, ui.p.border));
        col.addView(iv, new LinearLayout.LayoutParams(ui.dp(74), ui.dp(120)));
        TextView t = ui.tv(caption, 10, ui.p.muted, true);
        t.setPadding(0, ui.dp(3), 0, 0);
        col.addView(t);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.setMargins(0, 0, ui.dp(8), 0);
        row.addView(col, clp);
    }

    private void applyExtractedBitmap(Bitmap src, int flags, boolean blur) {
        if (src == null || src.isRecycled()) return;
        final Bitmap copy = src.copy(Bitmap.Config.ARGB_8888, false);
        toast(blur ? ui.tr("Blurring & applying…", "ബ്ലർ ചെയ്ത് സെറ്റ് ചെയ്യുന്നു…")
                : ui.tr("Applying wallpaper…", "വാൾപേപ്പർ സെറ്റ് ചെയ്യുന്നു…"));
        new Thread(() -> {
            String msg;
            try {
                Bitmap target = blur ? WallpaperStudio.applyEffects(copy, 40, 16, 108, true) : copy;
                WallpaperStudio.applyWallpaper(this, target, flags);
                if (target != copy) target.recycle();
                copy.recycle();
                msg = blur ? "Blurred wallpaper applied from .theme!" : "Wallpaper applied from .theme!";
            } catch (Exception e) {
                copy.recycle();
                msg = "Failed: " + e.getMessage();
            }
            final String out = msg;
            runOnUiThread(() -> toast(out));
        }).start();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
