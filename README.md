# Rock ColorOS Customizer v3.1.0

Standalone customization app for **OPPO (ColorOS), realme (realme UI), OnePlus (OxygenOS)**, and every Android 8.0–17 device. Free, no ads, zero fake toggles.

## New in v3.1.0
- **Redesigned 2026 Glass UI** (`UiKit`): layered glassmorphic cards, ambient accent glow, specular rims, grouped dividers, Wine Velvet accent (`#D94E73`), tactile press feedback, smooth tab transitions, and a dual-mode **Lock / Home** phone-frame preview.
- **Blurred & Frosted Wallpaper Studio** (`BlurEngine` + `WallpaperStudio`): real pure-Java multi-pass blur (`0–100%`), dark scrim (`0–75%`), saturation (`0–200%`), soft vignette, live Home icon preview, **Blur current wallpaper**, and 1-tap **Crisp Lock + Blurred Home**.
- **Live 6-Logo App Icon Switcher** (`<activity-alias>` via `IconStudio`, no root): `Prism Gold`, **`Wine Velvet`**, `Emerald Mint`, `Oxygen Blue`, `Midnight OLED`, and `Minimal Mono`.
- **Custom Home-Screen Icon Studio** (100% no root via `ShortcutManager`): pick any installed launchable app, pick 1 of 5 shapes (`Squircle`, `Circle`, `Rounded`, `Teardrop`, `Diamond`), 1 of 4 styles (`Framed`, `Glass`, `Tinted`, `Monogram`), custom background/foreground colors, custom label, live preview, and **Pin to Home Screen**.
- **10 Curated Wallpaper Palettes**: added `Wine Velvet` and `Burgundy Rose`.

## Three Real Authorization Tiers

| Tier | How to enable | What works |
|---|---|---|
| **Standard (No Root)** | Install APK (+ optional Modify System Settings) | Blurred/frosted photo & gradient wallpapers, Crisp Lock + Blurred Home, 6 switchable app logos, Custom Home-Screen Icon Studio, Theme Store & OEM deep links, Font size, Brightness slider, Auto-brightness, Screen timeout, Auto-rotate, Battery %, 12/24h clock, live Media/Ring/Notification/Alarm volume sliders, Haptics/Touch/Lock sounds, Ringtone/Notification/Alarm pickers, `.theme`/`.zip` inspector, systemless module ZIP builder, Backup/Restore JSON, Package Scanner, Diagnostics, Easy Mode, English / മലയാളം |
| **ADB / Shizuku (No Root)** | One-time `adb shell pm grant <pkg> android.permission.WRITE_SECURE_SETTINGS` | Animation scales (`0×`–`1.5×`), Disable system blurs lag-fix, 15 individual Status Bar icon toggles, Clock seconds, Stay awake while charging, exportable `.sh` ADB batch script |
| **Root (Magisk / KernelSU / APatch)** | Grant root when prompted | Everything above + DPI tuner, dynamic Refresh Rate overrides, searchable `cmd overlay list` explorer, one-tap permission auto-grant, SystemUI restart, guarded custom Root Shell with execution history |

## Build & Test

```bash
cd lsposed-helper
gradle :app:testDebugUnitTest :app:assembleDebug
```

`10/10` JUnit 4 unit tests passing (including `BlurEngine`, `IconStudio`, `BackupCodec`, `ThemeModuleBuilder`, `SafetyGuard`, `IconBlacklistHelper`, `ThemeTargetRegistry`, `ContrastUtils`).

MIT License — Sayanth Rock.
