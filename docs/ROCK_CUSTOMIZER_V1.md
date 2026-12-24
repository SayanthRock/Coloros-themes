# Rock Customizer v1.0.0

New customer launcher for ColorOS Themes Rock (same package
`com.sayanthrock.colorosthemes.lsposed`, versionCode 16). Free, no root needed.
Rooted phones get extra real paths; unrooted phones keep every main option.

## Honesty rule

Every control does one of three things, and says which:

1. **Real change** — performed and, where possible, read back and verified.
2. **Opens the real surface** — Theme Store / ColorOS / realme UI / OxygenOS /
   Android settings page that owns that setting.
3. **Not supported / Needs root** — clearly labelled, with the real alternative.

No fake toggles, no placeholder "Applied" states.

## What works without root

| Option | How |
|---|---|
| Brand / skin / root-manager detection | `Build` values + package checks, shown live |
| Theme Store shortcut | Launches `com.oplus.themestore`, honest fallback |
| Theme Store target selector | Existing verified-target screen, preserved |
| Wallpaper photo Home / Lock / Both | Android `WallpaperManager` |
| Gradient wallpapers (6) Home / Lock / Both | Generated in-app, `WallpaperManager.setBitmap` |
| Remove wallpaper | `WallpaperManager.clear()` with confirmation |
| App accent (6) + Dark/Light/System | Applied to Rock Customizer instantly, saved |
| Easy mode | Bigger text across the app, saved |
| Font size Small/Normal/Large/XL | `Settings.System.FONT_SCALE` (write-settings permission) |
| Battery % show/hide | `battery_percentage` + `status_bar_show_battery_percent`, read back; ROM may ignore → brand battery settings fallback |
| Time format 12/24-hour | `Settings.System.TIME_12_24` |
| Lock screen / AOD / lock shortcuts | Opens brand lock/display settings + Theme Store |
| Icon / launcher | Detects default launcher, opens home settings / launcher / Theme Store |
| Backup / restore choices | Export/import JSON file, copy JSON |
| Diagnostics | Copy/share live device + setting values |
| Rollback | Reset choices, font/time reset, wallpaper clear, module disable steps |

## Root / Shizuku / ADB (optional, honest)

- Root: check (`su -c id`), overlay list (`cmd overlay list`), grant
  write-settings (`appops set … WRITE_SETTINGS allow`), density 360/420/reset
  (`wm density`) — each asks the root manager, output shown.
- Shizuku: detected and opened if installed; never claimed connected when not.
- ADB: copy-ready commands for density, density reset, overlay list, grant.

## Not supported without root / brand surface

- System font change → Theme Store → Fonts (font *size* works in-app).
- SystemUI restyle (status bar / QS colours) → needs a rooted systemless
  overlay tested on the exact ROM.
- Silent icon-pack / system accent changes → launcher / Theme Store / display
  settings own those.

## Preserved

Rootd System Customizer, Customization Center, Theme Target Selector,
Permission Center and the advanced dashboard remain in the app, reachable
from the Advanced tab. LSPosed module metadata and hook sources unchanged.

## Phone test (Malayalam)

1. App തുറക്കൂ — brand/model ശരിയാണോ നോക്കൂ.
2. Theme → gradient → Both; home + lock wallpaper മാറിയോ നോക്കൂ.
3. Display → permission allow ചെയ്യൂ → font Large, battery Show %, 24-hour.
4. Theme Store തുറക്കുന്നുണ്ടോ നോക്കൂ.
5. Advanced → Export choices → Import ചെയ്ത് തിരിച്ചു വരുന്നുണ്ടോ നോക്കൂ.
6. എന്തെങ്കിലും work ചെയ്തില്ലെങ്കിൽ diagnostics copy ചെയ്ത് അയക്കൂ.

CI note: the first PR run failed in the `Set up Android SDK` step
(android-actions/setup-android) before any code compiled; rerun required.
