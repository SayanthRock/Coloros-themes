# Device Center audit — OPPO / realme / OnePlus (v3.3.0)

മലയാളം: Power → **Device** എന്ന പുതിയ ഭാഗം. ഫോണിലെ എല്ലാ കാര്യങ്ങളും ഒരിടത്ത്:
യഥാർത്ഥ device വിവരങ്ങൾ, brand app-കൾ, എല്ലാ settings page-കളും, torch/ringer,
root/ADB device tools. പറ്റാത്തത് പറ്റില്ല എന്ന് തന്നെ എഴുതിയിട്ടുണ്ട് — fake toggle ഇല്ല.

## What was already there (kept, nothing removed)
Theme Center (8 packs, My Themes, .theme import/export/share), blurred wallpaper
studio, 6-logo switcher, icon studio, display/sound tweaks, status-bar icon
manager, DPI, overlay explorer, root shell + history, ADB script, backup/restore,
diagnostics, package scanner, OEM shortcuts (Personalizations/AOD/Status Bar/Battery).

## Added in Device Center
| Area | Real behaviour | Tier |
|---|---|---|
| Device report | Market name, model, brand, codename, skin (ColorOS/realme UI/OxygenOS props), Android/API, security patch, build, product, hardware/board, bootloader, baseband, kernel, CPU ABIs, fingerprint, locale, uptime, Hz, launcher, root/LSPosed/Shizuku. Blank = `unknown`, never guessed. Copy/share. | No root |
| Brand apps | Theme Store, Personalizations, AOD, Launcher, Camera, Gallery, File Manager, Phone Manager/Security, Battery, Eye Comfort, Game Space, Software Update, Clone Phone/Backup, Wallpapers, Notification Manager — tries OPPO/realme/OnePlus package names in order, shows Installed / Not on this phone honestly. | No root |
| All settings pages | About, Software update, Apps, Default apps, Notifications, Sound, Display, Battery, Storage, Wi-Fi, Bluetooth, Mobile network, VPN, Location, Security, Fingerprint/Face, Privacy, Accessibility, Language, Date & time, Developer options, Backup, Emergency, All settings — opens the real page, falls back to Settings. | No root |
| Torch | `CameraManager.setTorchMode` on the first flash camera; honest toast if no flash. | No root |
| Ringer | Ring / Vibrate / Silent via `AudioManager`; Silent first checks DND policy access and opens that real page if not granted. | No root |
| Skin props / battery / display / SELinux | `getprop …`, `dumpsys battery`, `wm size; wm density`, `getenforce` (read only) with real output. | Root, else ADB copy |
| Overlay enable/disable | Validated package name → `cmd overlay enable/disable <pkg>`. Invalid names (incl. shell injection) rejected. | Root, else ADB copy |
| Enable/disable app | Validated package → `pm enable` / `pm disable-user --user 0`, with a system-app warning + confirm before disable. | Root, else ADB copy |
| Reboot / Recovery / Bootloader | Confirm first, then real root command. Bootloader reboot does **not** unlock anything. | Root, else ADB copy |

## Honest limits (not faked)
- IMEI/serial reading, OTA download/install, bootloader unlock, carrier unlock:
  privileged/brand-only — this app cannot do them; Software Update tile opens the
  real brand updater instead.
- System font and SystemUI restyle: need Theme Store or a tested systemless root
  overlay module for the exact ROM (existing module builder + overlay explorer).
- Silent icon-pack change: launcher/Theme Store owned (existing Icon Studio is
  the no-root shortcut path).
- Brand package names differ by ROM/region: a tile saying "Not on this phone"
  means none of the known packages exist here — it does not guess.
- Root commands show real exit code + output; denied root is reported, and the
  ADB command is offered for copy. No direct `/system`, `/vendor`, `/product`,
  `/system_ext` writes (SafetyGuard unchanged).

## Phone test (verdict)
1. Power → Device: report values match Settings → About phone; copy/share works.
2. Brand apps: installed ones open; missing ones say Not on this phone.
3. Settings tiles open the right pages (esp. Software update, Fingerprint/Face).
4. Torch ON/OFF; Ring/Vibrate/Silent (Silent asks DND access first if needed).
5. Root: skin props, battery dump, overlay ON/OFF with a real overlay package,
   disable/enable a harmless user app, reboot confirm cancel.
6. No root: same buttons offer the ADB command to copy instead of faking success.

## Icon / About-phone / theme-mix additions (v3.3.0)

- **Gallery-image icons (no root):** Icon Studio gained a Gallery Photo style —
  the user's own image is center-cropped into the chosen shape and pinned as a
  real Home-screen shortcut icon. The original app icon is untouched.
- **Own icon design styles (no copy):** 8 selectable styles — Framed, Glass,
  Tinted, Monogram, Neon Ring, Duotone, Outline, Gallery Photo — all drawn by
  this app's own renderer; no competitor design or code copied.
- **About-phone image:** pick a gallery image, preview it, check root
  (`id` + skin props), open the real About phone page, or use the image as Home
  wallpaper today. Honest limit: no-root cannot change the system About-phone
  picture, and root alone is not enough — a tested systemless overlay module
  for the exact ROM is required. The app never fakes it as applied.
- **Status / navigation / Settings icons:** status-bar icon visibility
  (ADB/root, existing manager), navigation/gestures and Settings icons via
  brand Personalizations/Theme Store, overlay explorer (root), gallery Home
  icons (no root). Replacing actual system icon artwork needs a tested root
  overlay/LSPosed module for the exact ROM.
- **Root and non-root:** both supported with tiers labelled in-app (see
  Root and non-root cards on the Device page).
- **Theme mixing (own only):** wallpaper/UI from one saved/built-in theme,
  icons/logo from another, with a Check dialog, Apply and Save. Official
  Theme Store themes stay in Theme Store; paid themes are never edited,
  copied or bypassed.
