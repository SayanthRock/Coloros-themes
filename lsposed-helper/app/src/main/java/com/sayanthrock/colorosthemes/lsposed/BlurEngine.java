package com.sayanthrock.colorosthemes.lsposed;

/**
 * Pure-Java separable multi-pass box blur (Gaussian approximation) and pixel
 * color adjustments. Zero RenderScript dependencies — runs identically on
 * Android 8 through Android 17+ and is directly unit-testable on the JVM.
 */
public final class BlurEngine {

    private BlurEngine() { }

    /**
     * Applies 3 passes of horizontal + vertical sliding-window box blur in-place
     * on an ARGB pixel buffer. Time complexity is O(width * height) regardless
     * of radius.
     */
    public static void blurInPlace(int[] pixels, int width, int height, int radius) {
        if (pixels == null || width <= 1 || height <= 1 || radius <= 0) return;
        int r = Math.min(radius, Math.min(width, height) - 1);
        if (r < 1) return;
        int[] temp = new int[pixels.length];
        for (int pass = 0; pass < 3; pass++) {
            blurHorizontal(pixels, temp, width, height, r);
            blurVertical(temp, pixels, width, height, r);
        }
    }

    private static void blurHorizontal(int[] src, int[] dst, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int rowOffset = y * w;
            int sumA = 0, sumR = 0, sumG = 0, sumB = 0;
            for (int i = -r; i <= r; i++) {
                int c = src[rowOffset + clamp(i, 0, w - 1)];
                sumA += (c >>> 24) & 0xFF;
                sumR += (c >>> 16) & 0xFF;
                sumG += (c >>> 8) & 0xFF;
                sumB += c & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                dst[rowOffset + x] = ((sumA / div) << 24)
                        | ((sumR / div) << 16)
                        | ((sumG / div) << 8)
                        | (sumB / div);
                int outC = src[rowOffset + clamp(x - r, 0, w - 1)];
                int inC = src[rowOffset + clamp(x + r + 1, 0, w - 1)];
                sumA += ((inC >>> 24) & 0xFF) - ((outC >>> 24) & 0xFF);
                sumR += ((inC >>> 16) & 0xFF) - ((outC >>> 16) & 0xFF);
                sumG += ((inC >>> 8) & 0xFF) - ((outC >>> 8) & 0xFF);
                sumB += (inC & 0xFF) - (outC & 0xFF);
            }
        }
    }

    private static void blurVertical(int[] src, int[] dst, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int x = 0; x < w; x++) {
            int sumA = 0, sumR = 0, sumG = 0, sumB = 0;
            for (int i = -r; i <= r; i++) {
                int c = src[clamp(i, 0, h - 1) * w + x];
                sumA += (c >>> 24) & 0xFF;
                sumR += (c >>> 16) & 0xFF;
                sumG += (c >>> 8) & 0xFF;
                sumB += c & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                dst[y * w + x] = ((sumA / div) << 24)
                        | ((sumR / div) << 16)
                        | ((sumG / div) << 8)
                        | (sumB / div);
                int outC = src[clamp(y - r, 0, h - 1) * w + x];
                int inC = src[clamp(y + r + 1, 0, h - 1) * w + x];
                sumA += ((inC >>> 24) & 0xFF) - ((outC >>> 24) & 0xFF);
                sumR += ((inC >>> 16) & 0xFF) - ((outC >>> 16) & 0xFF);
                sumG += ((inC >>> 8) & 0xFF) - ((outC >>> 8) & 0xFF);
                sumB += (inC & 0xFF) - (outC & 0xFF);
            }
        }
    }

    /** Maps a 0–100 UI blur slider to a proportional kernel radius for a working width. */
    public static int radiusForPercent(int blurPercent, int workingWidth) {
        int pct = ContrastUtils.clampInt(blurPercent, 0, 100);
        if (pct == 0) return 0;
        int maxRadius = Math.max(8, Math.min(28, workingWidth / 12));
        return Math.max(1, Math.round(maxRadius * (pct / 100f)));
    }

    private static int clamp(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }
}
