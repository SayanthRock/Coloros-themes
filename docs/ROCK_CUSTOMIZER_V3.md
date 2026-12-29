# Rock ColorOS Customizer v3.0.0

Brand-new standalone app replacing the old v1/v2 monolithic activity and removing unused legacy screens.

## What Was Removed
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
- **Standard (No Root, No ADB)**: Photo wallpaper with EXIF rotation & smart center-crop, live phone-frame preview, 8 curated gradients, custom 2-color generator with Gallery PNG export, Theme Store & OPPO/realme/OnePlus settings deep links, Font size, Brightness slider, Auto-brightness, Screen timeout, Auto-rotate, Battery %, 12/24h time, live Media/Ring/Notification/Alarm volume sliders, Haptics/Touch/Lock sounds, Ringtone/Notification/Alarm pickers, `.theme`/`.zip` inspector with zip-slip checks, interactive Magisk/KernelSU/APatch module ZIP builder, Backup/Restore JSON, Package Scanner, Diagnostics, Battery & Lag-Fix Advisor, Easy Mode, English / മലയാളം.
- **ADB / Shizuku (No Root, `WRITE_SECURE_SETTINGS`)**: Animation scales (`0×`–`1.5×`), Disable window blurs lag-fix, 15 individual non-destructive Status Bar icon toggles, Clock seconds, Stay awake while charging, exportable `.sh` ADB batch script.
- **Root (Magisk / KernelSU / KernelSU Next / APatch)**: Everything above seamlessly + DPI tuner (presets/custom/reset), dynamic Refresh Rate overrides, System Dark Mode CLI, searchable `cmd overlay list` explorer, one-tap permission auto-grant, SystemUI restart, Reboot/Recovery/Bootloader, and safety-guarded custom Root Shell with execution history.

## Platform Polish
- Android 15/16/17 edge-to-edge `WindowInsets` handling (no overlap with camera cutouts or gesture bar).
- Adaptive + monochrome themed launcher icon (Android 13+).
- Restored LSPosed module metadata (`xposedmodule`, `xposeddescription`, `xposedminversion`, `xposedscope`) pointing to safe verify-only `hook/ColorOsThemeHook`.
- Real JUnit 4 unit test suite (`RockCustomizerUnitTest`).
