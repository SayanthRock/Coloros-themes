# Rock ColorOS Customizer v3.0.0

Brand-new standalone customization app replacing the old v1/v2 code and unused legacy screens. Designed for **OPPO (ColorOS), realme (realme UI), OnePlus (OxygenOS)**, and every Android 8.0–17 device.

## Three Real Authorization Tiers (Zero Fake Toggles)

| Tier | How to enable | What works |
|---|---|---|
| **Standard (No Root)** | Install APK (+ optional Modify System Settings) | Photo wallpaper (EXIF-safe + center-crop), live phone-frame preview, 8 curated gradients, custom 2-color generator + Save PNG to Gallery, Theme Store & OPlus OEM deep links, Font size, Brightness slider, Auto-brightness, Screen timeout, Auto-rotate, Battery %, 12/24h clock, live Media/Ring/Notification/Alarm volume sliders, Haptics/Touch/Lock sounds, Ringtone/Notification/Alarm pickers, `.theme`/`.zip` inspector with zip-slip check, interactive Magisk/KernelSU/APatch systemless module ZIP builder, Backup/Restore JSON, Package Scanner, Battery & Lag-Fix Advisor, Diagnostics, Easy Mode, English / മലയാളം |
| **ADB / Shizuku (No Root)** | One-time `adb shell pm grant <pkg> android.permission.WRITE_SECURE_SETTINGS` | Animation scales (`0×`–`1.5×` — makes ColorOS/realme UI/OxygenOS feel much snappier), Disable window blurs lag-fix, 15 individual Status Bar icon toggles (non-destructive), Clock seconds, Stay awake while charging, full exportable `.sh` ADB batch script |
| **Root (Magisk / KernelSU / APatch)** | Grant root when prompted | Everything above seamlessly + DPI tuner (presets/custom/reset), dynamic Refresh Rate overrides, System Dark Mode CLI, searchable `cmd overlay list` explorer, one-tap permission auto-grant, SystemUI restart, Reboot / Recovery / Bootloader, guarded custom Root Shell with execution history |

## Architecture Improvements in v3.0.0

- **Android 15/16/17 Edge-to-Edge**: Proper `WindowInsets` top cutout & bottom gesture-bar handling with dynamic light/dark system bar icons.
- **Zero-Flicker Navigation**: Persistent scaffold preserves scroll position, typed root shell commands, and module drafts; switches revert accurately if permission is missing.
- **Removed Dead Code**: Deleted unreachable legacy activities (`RockCustomizerActivity`, `CustomerCustomizationActivity`, `RootdSystemCustomizerActivity`, `PermissionCenterActivity`, `ThemeTargetSelectionActivity`, `FreeCoreFeatures`, `AppAppearanceManager`, `CustomizationManager`, `com.Rock.Customizer.MainHook`).
- **Modular Core**: Separated into `UiKit`, `DeviceCompatibility`, `RootEngine`, `SystemTweaks`, `WallpaperStudio`, `ThemePackageInspector`, `ThemeModuleBuilder`, `BackupCodec`, `IconBlacklistHelper`, `SafetyGuard`, `ContrastUtils`, `ThemeTargetRegistry`, `BatteryOptimizationAdvisor`, and safe verify-only `hook/ColorOsThemeHook`.
- **Restored LSPosed Metadata**: Proper `xposedmodule`, `xposeddescription`, `xposedminversion`, and `xposedscope` in `AndroidManifest.xml`.
- **Adaptive + Monochrome Icon**: Material You themed launcher icon support (Android 13+).
- **Automated Unit Tests**: Real JUnit 4 suite covering `ContrastUtils`, `SafetyGuard`, `IconBlacklistHelper`, `ThemeTargetRegistry`, `ThemeModuleBuilder`, and `BackupCodec`.

## Build & Test

```bash
cd lsposed-helper
gradle :app:testDebugUnitTest :app:assembleDebug
```

MIT License — Sayanth Rock.
