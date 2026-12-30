# Rock ColorOS Customizer v3.3.1

Standalone customization app for **OPPO (ColorOS), realme (realme UI), OnePlus (OxygenOS)**, and every Android 8.0–17 device. Free, no ads, zero fake toggles.

## New in v3.3.1
- **Unified versioning from `BuildConfig`**: generated `.theme` metadata (`ThemePackCodec`), systemless module ZIPs (`ThemeModuleBuilder`), and ADB batch scripts (`RootEngine`) now always emit the exact app `versionName` and `versionCode` (fixes stale `v3.0.0` / `versionCode 18` and `VersionCode 20` labels).

## Included from v3.3.0
- **Device Center** (Power → `Device`): full honest device report (skin props, kernel, baseband, ABIs, uptime — unknown stays unknown), 15 OPPO/realme/OnePlus brand-app tiles with Installed / Not-on-this-phone state, 24 real settings pages (About, Software update, Fingerprint/Face, VPN, Emergency…), torch + Ring/Vibrate/Silent (DND-aware), and root/ADB device tools (skin getprop, battery/display dumps, SELinux read, validated overlay enable/disable, app enable/disable with system-app warning, reboot/recovery/bootloader with confirm). Audit: `docs/DEVICE_CENTER_AUDIT.md`.

## Included from v3.2.0
- **In-App Theme Center** (`Store` | `Wallpaper` | `Builder`): build, browse, save, apply, import, export, and share complete customer themes right inside the app.
- **8 Built-In 1-Tap Theme Packs** (`ThemeLibrary`): `Wine Velvet`, `Desert Sand Rock`, `Midnight OLED`, `Emerald Horizon`, `Oxygen Frost`, `Solar Ember`, `Paper Minimal`, and `Cosmic Violet` — each applies UI mode, accent, crisp Lock + blurred Home wallpapers, matching app logo, and icon studio colors in one tap.
- **My Themes & Theme Builder** (`MyThemesStore` + `ThemePackCodec`): save up to 30 custom or imported themes locally, export real `OplusSmartPhoneThemeInfo` `.theme` archives (`themeInfo.xml`, `rock_theme.json`, `colors.xml`, `wallpaper`, `lock_wallpaper`, `picture/preview.png`), and share directly via `ThemeShareProvider`.
- **Rich `.theme` Importer & Previewer** (`ThemePackageInspector`): safely inspects `.theme`/`.zip` files (zip-slip checks, XXE-safe XML tag reading, bounded bitmap decode), previews Lock/Home/preview images, applies Rock packs in 1 tap, and applies third-party wallpapers (`Set Lock` / `Set Home` / `Blur Home`).

## Included from v3.1.0
- **Redesigned 2026 Glass UI** (`UiKit`), Wine Velvet accent (`#D94E73`, 9 total), dual-mode **Lock / Home** phone-frame preview.
- **Blurred & Frosted Wallpaper Studio** (`BlurEngine` + `WallpaperStudio`): multi-pass blur (`0–100%`), dark scrim (`0–75%`), saturation (`0–200%`), vignette, **Blur current wallpaper**, and 1-tap **Crisp Lock + Blurred Home**.
- **Live 6-Logo App Icon Switcher** (`<activity-alias>`, no root): `Prism Gold`, **`Wine Velvet`**, `Emerald Mint`, `Oxygen Blue`, `Midnight OLED`, `Minimal Mono`.
- **Custom Home-Screen Icon Studio** (no root via `ShortcutManager`): any installed app, 5 shapes, 4 styles, custom colors/monogram, custom label, and **Pin to Home Screen**.

## Three Real Authorization Tiers

| Tier | How to enable | What works |
|---|---|---|
| **Standard (No Root)** | Install APK (+ optional Modify System Settings) | In-app Theme Store (8 packs + My Themes), `.theme` builder/exporter/sharer/importer, blurred/frosted photo & gradient wallpapers, Crisp Lock + Blurred Home, 6 switchable app logos, Custom Home-Screen Icon Studio, Theme Store & OEM deep links, Font size, Brightness slider, Auto-brightness, Screen timeout, Auto-rotate, Battery %, 12/24h clock, live volume sliders, Haptics/Touch/Lock sounds, Ringtone/Notification/Alarm pickers, systemless module ZIP builder, Backup/Restore JSON, Package Scanner, Diagnostics, Easy Mode, English / മലയാളം |
| **ADB / Shizuku (No Root)** | One-time `adb shell pm grant <pkg> android.permission.WRITE_SECURE_SETTINGS` | Animation scales (`0×`–`1.5×`), Disable system blurs lag-fix, 15 individual Status Bar icon toggles, Clock seconds, Stay awake while charging, exportable `.sh` ADB batch script |
| **Root (Magisk / KernelSU / APatch)** | Grant root when prompted | Everything above + DPI tuner, dynamic Refresh Rate overrides, searchable `cmd overlay list` explorer, one-tap permission auto-grant, SystemUI restart, guarded custom Root Shell with execution history |

## Build & Test

```bash
cd lsposed-helper
gradle :app:testDebugUnitTest :app:assembleDebug
```

`13/13` JUnit 4 unit tests passing (`ThemePackCodec`, `ThemeLibrary`, `BlurEngine`, `IconStudio`, `BackupCodec`, `ThemeModuleBuilder`, `SafetyGuard`, `IconBlacklistHelper`, `ThemeTargetRegistry`, `ContrastUtils`, `DeviceCenter`).

MIT License — Sayanth Rock.
