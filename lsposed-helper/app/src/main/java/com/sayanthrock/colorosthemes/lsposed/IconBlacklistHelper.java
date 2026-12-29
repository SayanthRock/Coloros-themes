package com.sayanthrock.colorosthemes.lsposed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure parser and mutator for Android's Settings.Secure "icon_blacklist" value.
 * Preserves unknown OEM status bar icon tokens when toggling individual entries.
 */
public final class IconBlacklistHelper {

    public static final class StatusIcon {
        public final String key;
        public final String label;
        public final String labelMl;

        public StatusIcon(String key, String label, String labelMl) {
            this.key = key;
            this.label = label;
            this.labelMl = labelMl;
        }
    }

    public static final List<StatusIcon> ICONS;
    static {
        List<StatusIcon> list = new ArrayList<>();
        list.add(new StatusIcon("alarm_clock", "Alarm", "അലാറം"));
        list.add(new StatusIcon("bluetooth", "Bluetooth", "ബ്ലൂടൂത്ത്"));
        list.add(new StatusIcon("cast", "Cast", "കാസ്റ്റ്"));
        list.add(new StatusIcon("hotspot", "Hotspot", "ഹോട്ട്‌സ്പോട്ട്"));
        list.add(new StatusIcon("nfc", "NFC", "NFC"));
        list.add(new StatusIcon("rotate", "Auto-rotate", "ഓട്ടോ-റൊട്ടേറ്റ്"));
        list.add(new StatusIcon("volume", "Volume / Vibrate", "വോളിയം / വൈബ്രേറ്റ്"));
        list.add(new StatusIcon("mute", "Mute", "മ്യൂട്ട്"));
        list.add(new StatusIcon("vpn", "VPN", "VPN"));
        list.add(new StatusIcon("wifi", "Wi-Fi", "വൈ-ഫൈ"));
        list.add(new StatusIcon("mobile", "Mobile signal", "മൊബൈൽ സിഗ്നൽ"));
        list.add(new StatusIcon("battery", "Battery icon", "ബാറ്ററി ഐക്കൺ"));
        list.add(new StatusIcon("clock", "Clock", "ക്ലോക്ക്"));
        list.add(new StatusIcon("headset", "Headset", "ഹെഡ്‌സെറ്റ്"));
        list.add(new StatusIcon("managed_profile", "Work profile", "വർക്ക് പ്രൊഫൈൽ"));
        ICONS = Collections.unmodifiableList(list);
    }

    private IconBlacklistHelper() { }

    public static Set<String> parse(String csv) {
        Set<String> set = new LinkedHashSet<>();
        if (csv == null || csv.trim().isEmpty()) return set;
        for (String part : csv.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) set.add(trimmed);
        }
        return set;
    }

    public static String serialize(Set<String> hiddenIcons) {
        if (hiddenIcons == null || hiddenIcons.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (String key : hiddenIcons) {
            if (key == null || key.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(key.trim());
        }
        return sb.toString();
    }

    public static boolean isHidden(String currentCsv, String iconKey) {
        return iconKey != null && parse(currentCsv).contains(iconKey.trim());
    }

    public static String setHidden(String currentCsv, String iconKey, boolean hide) {
        Set<String> set = parse(currentCsv);
        String key = iconKey == null ? "" : iconKey.trim();
        if (key.isEmpty()) return serialize(set);
        if (hide) set.add(key);
        else set.remove(key);
        return serialize(set);
    }
}
