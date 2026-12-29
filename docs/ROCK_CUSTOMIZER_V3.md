# Rock ColorOS Customizer v3.x (Current: v3.2.0)

Brand-new standalone app replacing the old v1/v2 monolithic activity and removing unused legacy screens.

## Added in v3.2.0
- **In-App Theme Center** (`Store` | `Wallpaper` | `Builder`): complete customer theming right inside the app without needing external tools.
- **8 Built-In 1-Tap Theme Packs** (`ThemeLibrary`): `Wine Velvet`, `Desert Sand Rock`, `Midnight OLED`, `Emerald Horizon`, `Oxygen Frost`, `Solar Ember`, `Paper Minimal`, and `Cosmic Violet`.
- **My Themes & Theme Builder** (`MyThemesStore` + `ThemePackCodec`): save up to 30 customer-created/imported themes locally, export valid `OplusSmartPhoneThemeInfo` `.theme` archives (`themeInfo.xml`, `rock_theme.json`, `colors.xml`, `wallpaper`, `lock_wallpaper`, `picture/preview.png`), and share directly via read-only `ThemeShareProvider`.
- **Rich `.theme` Importer & Previewer** (`ThemePackageInspector`): safe extraction (zip-slip checks, XXE-safe XML tag reading, bounded bitmap decode), Lock/Home/preview image strip, 1-tap apply & save for Rock packs, and Set Lock / Set Home / Blur Home for third-party `.theme` files.

## Added in v3.1.0
- Redesigned 2026 glassmorphic UI (`UiKit`), Wine Velvet accent (`#D94E73`, 9 total), tactile press feedback, smooth tab transitions, and dual-mode **Lock / Home** phone preview.
- **Blurred & Frosted Wallpaper Studio** (`BlurEngine` + `WallpaperStudio`): pure-Java 3-pass blur (`0–100%`), dark scrim (`0–75%`), saturation (`0–200%`), vignette, PNG gallery export, **Blur current wallpaper**, and 1-tap **Crisp Lock + Blurred Home**.
- **Wine Velvet** & **Burgundy Rose** palettes (10 curated palettes total).
- **Live 6-Logo App Icon Switcher** (`Prism Gold`, `Wine Velvet`, `Emerald Mint`, `Oxygen Blue`, `Midnight OLED`, `Minimal Mono`) via `<activity-alias>` (no root).
- **No-Root Custom Home-Screen Icon Studio** (`IconStudio` via `ShortcutManager`): any installed app, 5 shapes, 4 styles, custom colors/monogram, custom label, Pin to Home Screen.

## What Was Removed (v3.0.0)
- `RockCustomizerActivity.java` (v1)
- `CustomerCustomizationActivity.java` (legacy)
- `RootdSystemCustomizerActivity.java` (legacy)
- `PermissionCenterActivity.java` (legacy)
- `ThemeTargetSelectionActivity.java` (legacy)
- `FreeCoreFeatures.java` (stub list)
- `AppAppearanceManager.java` (superseded by `UiKit`)
- `CustomizationManager.java` (superseded by `SystemTweaks` + `BackupCodec`)
- `com/Rock/Customizer/MainHook.java` (duplicate unused hook)

## What Works Across Devices
- **Standard (No Root, No ADB)**: In-app Theme Store (8 packs + My Themes), `.theme` builder/exporter/sharer/importer, blurred/frosted photo & gradient wallpapers, Crisp Lock + Blurred Home, 6 switchable app logos, Custom Home-Screen Icon Studio, Theme Store & OPPO/realme/OnePlus settings deep links, Font size, Brightness slider, Auto-brightness, Screen timeout, Auto-rotate, Battery %, 12/24h time, live Media/Ring/Notification/Alarm volume sliders, Haptics/Touch/Lock sounds, Ringtone/Notification/Alarm pickers, interactive Magisk/KernelSU/APatch module ZIP builder, Backup/Restore JSON, Package Scanner, Diagnostics, Battery & Lag-Fix Advisor, Easy Mode, English / മലയാളം.
- **ADB / Shizuku (No Root, `WRITE_SECURE_SETTINGS`)**: Animation scales (`0×`–`1.5×`), Disable window blurs lag-fix, 15 individual non-destructive Status Bar icon toggles, Clock seconds, Stay awake while charging, exportable `.sh` ADB batch script.
- **Root (Magisk / KernelSU / KernelSU Next / APatch)**: Everything above seamlessly + DPI tuner (presets/custom/reset), dynamic Refresh Rate overrides, System Dark Mode CLI, searchable `cmd overlay list` explorer, one-tap permission auto-grant, SystemUI restart, Reboot/Recovery/Bootloader, and safety-guarded custom Root Shell with execution history.

## Platform Polish
- Android 15/16/17 edge-to-edge `WindowInsets` handling (no overlap with camera cutouts or gesture bar).
- Adaptive + monochrome themed launcher icons (Android 13+).
- Restored LSPosed module metadata (`xposedmodule`, `xposeddescription`, `xposedminversion`, `xposedscope`) pointing to safe verify-only `hook/ColorOsThemeHook`.
- `12/12` JUnit 4 unit tests passing (`RockCustomizerUnitTest`).
