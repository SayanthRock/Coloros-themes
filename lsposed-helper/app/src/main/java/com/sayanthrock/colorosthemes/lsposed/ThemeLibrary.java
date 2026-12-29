package com.sayanthrock.colorosthemes.lsposed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Curated flagship Theme Packs built directly into Rock ColorOS Customizer.
 * Every pack can be applied in one tap (mode + accent + crisp Lock wallpaper +
 * blurred Home wallpaper + matching app logo + icon studio colors) OR exported
 * as a complete .theme ZIP archive to share with any customer.
 */
public final class ThemeLibrary {

    private static final List<ThemePackCodec.ThemePack> BUILT_IN;
    static {
        List<ThemePackCodec.ThemePack> list = new ArrayList<>();
        list.add(new ThemePackCodec.ThemePack(
                "wine-velvet",
                "Wine Velvet",
                "Sayanth Rock",
                "Deep burgundy wine with champagne rose-gold highlights, blurred Home scrim, and Wine Velvet app logo.",
                "dark", 1, 0xFF210710, 0xFFB83358, 0,
                42, 18, 114, true,
                "MainActivityWine", 0, 1, 0xFF470F22, 0xFFF5D7BC, true));
        list.add(new ThemePackCodec.ThemePack(
                "default-rock-premium",
                "Desert Sand Rock",
                "Sayanth Rock",
                "Signature ColorOS Themes Rock look: warm obsidian surfaces with brushed gold accent and Prism Gold logo.",
                "dark", 0, 0xFF2B2118, 0xFFE2B884, 0,
                38, 14, 108, true,
                "MainActivityDefault", 0, 0, 0xFF1A1510, 0xFFEBCBA0, true));
        list.add(new ThemePackCodec.ThemePack(
                "midnight-oled",
                "Midnight OLED",
                "Sayanth Rock",
                "True #000000 AMOLED dark surfaces for battery-friendly contrast with sleek slate silver icons.",
                "amoled", 8, 0xFF040507, 0xFF232C3F, 2,
                36, 22, 95, true,
                "MainActivityOled", 1, 1, 0xFF000000, 0xFFE2E8F0, true));
        list.add(new ThemePackCodec.ThemePack(
                "emerald-horizon",
                "Emerald Horizon",
                "Sayanth Rock",
                "Deep pine obsidian paired with glowing mint accents and rounded glass icons.",
                "dark", 2, 0xFF061E19, 0xFF45C992, 0,
                40, 14, 112, true,
                "MainActivityEmerald", 2, 1, 0xFF0B3B31, 0xFF7CF2BA, true));
        list.add(new ThemePackCodec.ThemePack(
                "oxygen-frost",
                "Oxygen Frost",
                "Sayanth Rock",
                "Inspired by flagship OxygenOS blue with crisp sapphire highlights and frosted home backdrop.",
                "dark", 3, 0xFF081B45, 0xFF4F8FFF, 2,
                44, 16, 110, true,
                "MainActivityOxygen", 0, 0, 0xFF0D2C66, 0xFF8ACAFF, true));
        list.add(new ThemePackCodec.ThemePack(
                "solar-ember",
                "Solar Ember",
                "Sayanth Rock",
                "Twilight plum melted into warm sunset amber with soft darkened dock legibility.",
                "dark", 7, 0xFF3E1437, 0xFFFF8C42, 0,
                46, 18, 118, true,
                "MainActivityDefault", 3, 0, 0xFF4A1942, 0xFFFBBF24, true));
        list.add(new ThemePackCodec.ThemePack(
                "paper-minimal",
                "Paper Minimal",
                "Sayanth Rock",
                "Clean warm ivory light mode accented with deep wine burgundy and Minimal Mono logo.",
                "light", 1, 0xFFE8E2D7, 0xFFC7B8A8, 1,
                34, 6, 92, false,
                "MainActivityMono", 1, 3, 0xFFF4F1EA, 0xFF7B1E3A, true));
        list.add(new ThemePackCodec.ThemePack(
                "cosmic-violet",
                "Cosmic Violet",
                "Sayanth Rock",
                "Deep indigo nebula bloom with electric violet accents and frosted diamond icons.",
                "amoled", 5, 0xFF100A2E, 0xFF8E63F5, 2,
                45, 16, 120, true,
                "MainActivityOled", 4, 1, 0xFF1E1348, 0xFFC4B5FD, true));
        BUILT_IN = Collections.unmodifiableList(list);
    }

    private ThemeLibrary() { }

    public static List<ThemePackCodec.ThemePack> allBuiltIn() {
        return BUILT_IN;
    }

    public static ThemePackCodec.ThemePack findById(String id) {
        if (id == null) return BUILT_IN.get(0);
        for (ThemePackCodec.ThemePack pack : BUILT_IN) {
            if (pack.id.equals(id)) return pack;
        }
        return BUILT_IN.get(0);
    }
}
