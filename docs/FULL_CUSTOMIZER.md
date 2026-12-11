# Full Customiser — OPPO, realme, OnePlus

The Full Customiser (`FullCustomizerActivity`) is the complete phone
customisation centre for the primary brands **OPPO (ColorOS)**,
**realme (realme UI)** and **OnePlus (OxygenOS)**, with Redmi/Xiaomi
(HyperOS/MIUI) and generic Android fallbacks.

## Works without root

- Brand, skin, Android version and root detection (`BrandProfile`).
- Brand theme store shortcuts (ColorOS / realme UI / OxygenOS candidates).
- Accent colours and dark/light mode for the app.
- Wallpaper: pick an image or use generated gradients; apply to Home,
  Lock, or both; live-wallpaper and system wallpaper pickers.
- Icons: opens the real launcher settings where icon packs are applied;
  pinned home-screen shortcut.
- Font size and status-bar battery percentage / time format with the
  modify-system-settings permission.
- Lock screen and Always-On Display settings shortcuts; clock-style
  preference used by the bundled clock widget.
- Clock home-screen widget with pin support.
- Backup/restore of customiser choices via clipboard.

## Needs a grant, Shizuku/ADB, or root

Android reserves some changes for system apps. The app says so instead of
faking them:

- Status-bar icon blacklist and other secure settings need
  `WRITE_SECURE_SETTINGS`, grantable without root via one ADB command
  (copied from the app) or Shizuku, or with root.
- Display density and overlay listing run through `su` on rooted devices
  (Magisk / KernelSU / APatch) and report real output.
- System font families and full System UI themes come from the brand
  theme store on unrooted phones, or a Magisk/LSPosed module when rooted.

## Honest limits

A normal app cannot replace the system font, restyle System UI, or change
another app's icon system-wide on an unrooted phone. Those actions open
the brand surface that can do it, or explain the grant/root required.

CI note: debug APK and module ZIP workflows verify this feature.
