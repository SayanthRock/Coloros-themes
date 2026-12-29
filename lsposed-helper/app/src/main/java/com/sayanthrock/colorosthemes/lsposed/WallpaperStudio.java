package com.sayanthrock.colorosthemes.lsposed;

import android.app.WallpaperManager;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.DisplayMetrics;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Memory-safe wallpaper renderer, blurred/frosted glass processor, and photo
 * pipeline for OPPO / realme / OnePlus displays.
 */
public final class WallpaperStudio {

    public static final String[] PRESET_NAMES = {
            "Desert Sand", "Wine Velvet", "Midnight OLED", "Ocean Deep",
            "Emerald Mist", "Oxygen Blue", "Sunset Amber", "Cosmic Violet",
            "Burgundy Rose", "Slate Mist"
    };

    public static final int[][] PRESET_COLORS = {
            {0xFF2B2118, 0xFFE2B884},
            {0xFF210710, 0xFFB83358},
            {0xFF06070A, 0xFF1F2738},
            {0xFF09203F, 0xFF00B4DB},
            {0xFF0B2E26, 0xFF56D49F},
            {0xFF0A1D4D, 0xFF4287FF},
            {0xFF4A1942, 0xFFFF8C42},
            {0xFF100A2E, 0xFF8E63F5},
            {0xFF2B1320, 0xFFE8A5B8},
            {0xFF161A22, 0xFF64748B}
    };

    public static final String[] STYLE_NAMES = {"Diagonal", "Vertical", "Radial Glow"};

    private WallpaperStudio() { }

    public static Bitmap renderGradient(int width, int height, int start, int end, int style) {
        int w = Math.max(240, Math.min(1440, width));
        int h = Math.max(240, Math.min(3200, height));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);

        if (style == 1) {
            paint.setShader(new LinearGradient(0, 0, 0, h, start, end, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
        } else if (style == 2) {
            canvas.drawColor(start);
            paint.setShader(new RadialGradient(
                    w * 0.5f, h * 0.34f, Math.max(w, h) * 0.65f,
                    new int[] {end, ContrastUtils.blend(start, end, 0.32f), start},
                    new float[] {0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
        } else {
            paint.setShader(new LinearGradient(0, 0, w, h, start, end, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new RadialGradient(
                    w * 0.78f, h * 0.22f, w * 0.72f,
                    new int[] {ContrastUtils.withAlpha(end, 0x78), ContrastUtils.withAlpha(end, 0x00)},
                    new float[] {0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, glow);
        }

        Paint softOrb = new Paint(Paint.ANTI_ALIAS_FLAG);
        softOrb.setShader(new RadialGradient(
                w * 0.16f, h * 0.68f, w * 0.62f,
                new int[] {ContrastUtils.withAlpha(ContrastUtils.blend(start, end, 0.45f), 0x40), 0x00000000},
                new float[] {0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, softOrb);

        Paint vignette = new Paint(Paint.ANTI_ALIAS_FLAG);
        vignette.setShader(new RadialGradient(
                w * 0.5f, h * 0.5f, Math.max(w, h) * 0.78f,
                new int[] {0x00000000, 0x40000000},
                new float[] {0.58f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, vignette);
        return bmp;
    }

    /**
     * Produces a new bitmap with real multi-pass frosted Gaussian-like blur,
     * saturation adjustment, optional dark scrim (for icon legibility), and vignette.
     */
    public static Bitmap applyEffects(Bitmap src, int blurPercent, int dimPercent,
                                      int saturationPercent, boolean vignette) {
        if (src == null) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        int blurPct = ContrastUtils.clampInt(blurPercent, 0, 100);
        int dimPct = ContrastUtils.clampInt(dimPercent, 0, 75);
        int satPct = ContrastUtils.clampInt(saturationPercent, 0, 200);

        Bitmap working = src;
        boolean recycleWorking = false;

        if (blurPct > 0) {
            // Downscale for fast silky Gaussian-like blur, then bilinear upscale back
            int smallW = Math.max(120, Math.min(280, w / (blurPct >= 40 ? 4 : 3)));
            int smallH = Math.max(120, Math.round(smallW * ((float) h / Math.max(1, w))));
            Bitmap small = Bitmap.createScaledBitmap(src, smallW, smallH, true);
            int[] pixels = new int[smallW * smallH];
            small.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH);
            int radius = BlurEngine.radiusForPercent(blurPct, smallW);
            BlurEngine.blurInPlace(pixels, smallW, smallH, radius);
            small.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH);
            working = small;
            recycleWorking = true;
        }

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        if (satPct != 100) {
            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(satPct / 100f);
            paint.setColorFilter(new ColorMatrixColorFilter(cm));
        }
        canvas.drawBitmap(working, new Rect(0, 0, working.getWidth(), working.getHeight()),
                new Rect(0, 0, w, h), paint);
        if (recycleWorking && working != src) working.recycle();

        if (dimPct > 0) {
            int alpha = Math.round(255f * (dimPct / 100f));
            canvas.drawColor(ContrastUtils.withAlpha(0xFF06070A, alpha));
        }

        if (vignette) {
            Paint vig = new Paint(Paint.ANTI_ALIAS_FLAG);
            vig.setShader(new RadialGradient(
                    w * 0.5f, h * 0.45f, Math.max(w, h) * 0.72f,
                    new int[] {0x00000000, 0x66000000},
                    new float[] {0.48f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, vig);
        }
        return out;
    }

    public static Bitmap decodeSafePhoto(Context context, Uri uri, int targetW, int targetH) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Cannot open photo stream");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Invalid image format");
        }
        int sample = 1;
        while ((bounds.outWidth / (sample * 2)) >= targetW && (bounds.outHeight / (sample * 2)) >= targetH) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Cannot reopen photo stream");
            decoded = BitmapFactory.decodeStream(in, null, opts);
        }
        if (decoded == null) throw new IOException("Could not decode image");

        int rotation = readExifRotation(context, uri);
        if (rotation != 0) {
            Matrix m = new Matrix();
            m.postRotate(rotation);
            Bitmap rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), m, true);
            if (rotated != decoded) decoded.recycle();
            decoded = rotated;
        }
        return centerCrop(decoded, targetW, targetH);
    }

    /** Attempts to read the live system wallpaper (Android 13+ may block this without storage perms). */
    public static Bitmap tryReadCurrentWallpaper(Context context, int targetW, int targetH) {
        try {
            Drawable d = WallpaperManager.getInstance(context).getDrawable();
            if (d instanceof BitmapDrawable) {
                Bitmap b = ((BitmapDrawable) d).getBitmap();
                if (b != null && !b.isRecycled()) {
                    Bitmap copy = b.copy(Bitmap.Config.ARGB_8888, false);
                    return centerCrop(copy, targetW, targetH);
                }
            }
        } catch (OutOfMemoryError | RuntimeException ignored) { }
        return null;
    }

    private static int readExifRotation(Context context, Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return 0;
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) return 90;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_180) return 180;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_270) return 270;
        } catch (Exception ignored) { }
        return 0;
    }

    private static Bitmap centerCrop(Bitmap src, int targetW, int targetH) {
        float srcRatio = (float) src.getWidth() / Math.max(1, src.getHeight());
        float dstRatio = (float) targetW / Math.max(1, targetH);
        Rect crop;
        if (srcRatio > dstRatio) {
            int newW = Math.max(1, Math.round(src.getHeight() * dstRatio));
            int x = (src.getWidth() - newW) / 2;
            crop = new Rect(x, 0, x + newW, src.getHeight());
        } else {
            int newH = Math.max(1, Math.round(src.getWidth() / dstRatio));
            int y = (src.getHeight() - newH) / 2;
            crop = new Rect(0, y, src.getWidth(), y + newH);
        }
        Bitmap out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawBitmap(src, crop, new Rect(0, 0, targetW, targetH),
                new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        if (out != src) src.recycle();
        return out;
    }

    public static void applyWallpaper(Context context, Bitmap bmp, int flags) throws IOException {
        WallpaperManager.getInstance(context).setBitmap(bmp, null, true, flags);
    }

    public static int[] screenSize(Context context) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int w = Math.min(1080, Math.max(720, dm.widthPixels));
        int h = Math.round(w * ((float) Math.max(dm.heightPixels, 1) / Math.max(dm.widthPixels, 1)));
        return new int[] {w, Math.min(2640, Math.max(1280, h))};
    }

    public static String saveToGallery(Context context, Bitmap bmp, String fileName) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName + ".png");
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/RockCustomizer");
            cv.put(MediaStore.Images.Media.IS_PENDING, 1);
            Uri uri = context.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new IOException("MediaStore refused insert");
            try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IOException("Cannot write image stream");
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            cv.clear();
            cv.put(MediaStore.Images.Media.IS_PENDING, 0);
            context.getContentResolver().update(uri, cv, null, null);
            return "Saved to Pictures/RockCustomizer/" + fileName + ".png";
        }
        throw new IOException("Gallery export needs Android 10+");
    }
}
