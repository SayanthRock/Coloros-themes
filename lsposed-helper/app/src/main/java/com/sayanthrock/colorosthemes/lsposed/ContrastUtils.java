package com.sayanthrock.colorosthemes.lsposed;

import java.util.Locale;

/**
 * Color luminance, contrast, and blending helpers so chips, buttons, and
 * previews remain readable across every accent and theme mode.
 */
public final class ContrastUtils {

    private ContrastUtils() { }

    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int blend(int from, int to, float ratio) {
        float t = Math.max(0f, Math.min(1f, ratio));
        int a = Math.round(((from >>> 24) & 0xFF) * (1f - t) + ((to >>> 24) & 0xFF) * t);
        int r = Math.round(((from >>> 16) & 0xFF) * (1f - t) + ((to >>> 16) & 0xFF) * t);
        int g = Math.round(((from >>> 8) & 0xFF) * (1f - t) + ((to >>> 8) & 0xFF) * t);
        int b = Math.round((from & 0xFF) * (1f - t) + (to & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static double relativeLuminance(int color) {
        double r = linearize(((color >>> 16) & 0xFF) / 255.0);
        double g = linearize(((color >>> 8) & 0xFF) / 255.0);
        double b = linearize((color & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearize(double channel) {
        return channel <= 0.03928
                ? channel / 12.92
                : Math.pow((channel + 0.055) / 1.055, 2.4);
    }

    /** Returns high-contrast ink (dark or light) for text rendered on bgColor. */
    public static int onColor(int bgColor) {
        return relativeLuminance(bgColor) > 0.36 ? 0xFF111318 : 0xFFF7F5F0;
    }

    public static String toHexRgb(int color) {
        return String.format(Locale.US, "#%06X", color & 0x00FFFFFF);
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
