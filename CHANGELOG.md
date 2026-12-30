# Changelog

## v3.3.1 (2026-12-30)

### Fixed
- Derived all generated version labels dynamically from `BuildConfig.VERSION_NAME` / `BuildConfig.VERSION_CODE` (stripping `-debug` on debug builds):
  - `ThemePackCodec.buildThemeInfoXml`: fixed stale `<VersionCode>20</VersionCode>` mismatch alongside `<VersionName>` and `<EditorVersion>`.
  - `ThemeModuleBuilder`: fixed stale `v3.0.0` / `versionCode=18` across generated `module.prop`, `config/settings.conf`, `colors.xml`, `customize.sh`, and `README.md`.
  - `RootEngine.buildAdbBatchScript`: fixed stale `v3.0.0` script header.
- Updated `MainActivity` class documentation and JUnit 4 assertions in `RockCustomizerUnitTest` to verify `BuildConfig` versions dynamically (`13/13` passing).
- Bumped app and module version to `v3.3.1` (`versionCode 22`).

## v3.3.0 (2026-12-29)

### Added & Improved
- Added **Device Center** (Power → Device) for OPPO / realme / OnePlus: full device report with copy/share, 15 brand-app tiles (Theme Store, Camera, Gallery, Files, Phone Manager, Game Space, Software Update, Clone Phone…) with honest installed state, 24 real settings pages, torch and DND-aware Ring/Vibrate/Silent, plus root/ADB device tools (getprop skin, dumpsys battery, wm size/density, getenforce, validated overlay/app enable-disable, reboot/recovery/bootloader with confirm). See `docs/DEVICE_CENTER_AUDIT.md`.
- Package scanner now also covers camera/gallery/files/phone-manager/backup packages; manifest queries + MODIFY_AUDIO_SETTINGS/VIBRATE/flash feature added.
- Unit tests expanded to 13 (`DeviceCenter` package validation, commands, uptime, honest report lines). App/module bumped to v3.3.0 (versionCode 21).

## v3.2.0 (2026-12-29)

### Added & Improved
- Added full in-app **Theme Center** with 3 sub-tabs: **Store**, **Wallpaper**, and **Builder**, letting customers do complete theming directly inside the app.
- Added `ThemeLibrary` with **8 curated 1-tap Theme Packs** (`Wine Velvet`, `Desert Sand Rock`, `Midnight OLED`, `Emerald Horizon`, `Oxygen Frost`, `Solar Ember`, `Paper Minimal`, `Cosmic Violet`) that apply mode, accent, crisp Lock + blurred Home wallpapers, matching app logo, and icon studio colors together.
- Added `MyThemesStore` (persists up to 30 customer-created or imported themes locally with apply, export, share, and delete actions).
- Added `ThemePackCodec` (`OplusSmartPhoneThemeInfo` `themeInfo.xml`, `rock_theme.json`, `colors.xml`, XXE-safe tag extraction, 240-char description preservation) and upgraded `ThemePackageInspector` for `.theme` export (`wallpaper`, `lock_wallpaper`, `picture/preview.png`) and safe in-app preview/import (zip-slip checks, bounded bitmap decoding, 1-tap Rock pack apply, and Lock/Home/Blur Home wallpaper apply for third-party `.theme` files).
- Added read-only `ThemeShareProvider` (`${applicationId}.themes`, confined strictly to `cacheDir/shared_themes`) so customers can share `.theme` packs directly via WhatsApp, Telegram, Nearby Share, or Drive.
- Expanded unit test suite to `12/12` passing (`ThemePackCodec`, `ThemeLibrary`, full description retention).

## v3.1.0 (2026-12-29)

### Added & Improved
- Redesigned UI (`UiKit`) with layered glassmorphic cards, ambient accent bloom, hairline borders, Wine Velvet accent (`#D94E73`, 9 accents total), tactile press feedback, smooth tab transitions, and dual-mode **Lock / Home** wallpaper preview.
- Added **Blurred & Frosted Wallpaper Studio** (`BlurEngine` + `WallpaperStudio`): pure-Java 3-pass blur (`0–100%`), dark scrim (`0–75%`), color vibrance/saturation (`0–200%`), vignette, PNG gallery export, **Blur current wallpaper**, and 1-tap **Crisp Lock + Blurred Home**.
- Added **Wine Velvet** and **Burgundy Rose** to curated wallpaper palettes (10 total).
- Added live **6-Logo App Icon Switcher** (`Prism Gold`, `Wine Velvet`, `Emerald Mint`, `Oxygen Blue`, `Midnight OLED`, `Minimal Mono`) via `<activity-alias>` (no root required).
- Added no-root **Custom Home-Screen Icon Studio** (`IconStudio` via `ShortcutManager`): pick any installed app, 5 shapes, 4 styles (`Framed`, `Glass`, `Tinted`, `Monogram`), custom colors, custom label, and Pin to Home Screen.
- Expanded unit test suite to `10/10` passing (`BlurEngine`, `IconStudio.monogramText`, `BackupCodec` blur fields).

## v3.0.0 (2026-12-29)

### Added & Changed
- Replaced old v1/v2 monolithic activity and removed unreachable legacy classes (`RockCustomizerActivity`, `CustomerCustomizationActivity`, `RootdSystemCustomizerActivity`, `PermissionCenterActivity`, `ThemeTargetSelectionActivity`, `FreeCoreFeatures`, `AppAppearanceManager`, `CustomizationManager`, `com.Rock.Customizer.MainHook`).
- Added modular engines: `DeviceCompatibility`, `RootEngine`, `SystemTweaks`, `WallpaperStudio`, `ThemePackageInspector`, `ThemeModuleBuilder`, `BackupCodec`, `IconBlacklistHelper`, `SafetyGuard`, `ContrastUtils`.
- Added three honest authorization tiers: Standard (no root), ADB/Shizuku (`WRITE_SECURE_SETTINGS`), and Root (Magisk/KernelSU/KernelSU Next/APatch).
- Added Android 15/16/17 edge-to-edge `WindowInsets`, restored LSPosed metadata, added adaptive + monochrome launcher icon and vector tab icons, and added bilingual English / മലയാളം support.
- Fixed `build-playstore-release.yml` and `publish-github-release.yml` to use the runner's preinstalled Android SDK instead of `android-actions/setup-android@v3`.

### Safety Rule
New updates should improve measurable issues and compatibility. Do not claim every OPPO, OnePlus, or realme device is fixed until tested device-by-device.
