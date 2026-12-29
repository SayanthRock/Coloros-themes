package com.sayanthrock.colorosthemes.lsposed;

import android.app.WallpaperManager;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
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
 * Memory-safe wallpaper renderer and photo processor.
 * Uses inSampleSize + EXIF orientation + center-crop so high-megapixel camera
 * images never OOM or appear sideways on modern OPPO/realme/OnePlus displays.
 */
public final class WallpaperStudio {

    public static final String[] PRESET_NAMES = {
            "Desert Sand", "Midnight OLED", "Ocean Deep", "Emerald Mist",
            "Oxygen Blue", "Sunset Amber", "Cosmic Violet", "Rose Dusk"
    };

    public static final int[][] PRESET_COLORS = {
            {0xFF2B2118, 0xFFE2B884},
            {0xFF06070A, 0xFF1F2738},
            {0xFF09203F, 0xFF00B4DB},
            {0xFF0B2E26, 0xFF56D49F},
            {0xFF0A1D4D, 0xFF4287FF},
            {0xFF4A1942, 0xFFFF8C42},
            {0xFF100A2E, 0xFF8E63F5},
            {0xFF2D1625, 0xFFF48FB1}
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
            // Soft flagship glow orb
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new RadialGradient(
                    w * 0.78f, h * 0.22f, w * 0.72f,
                    new int[] {ContrastUtils.withAlpha(end, 0x70), ContrastUtils.withAlpha(end, 0x00)},
                    new float[] {0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, glow);
        }

        // Subtle opposite-corner depth vignette for legible status bar & dock icons
        Paint vignette = new Paint(Paint.ANTI_ALIAS_FLAG);
        vignette.setShader(new RadialGradient(
                w * 0.18f, h * 0.88f, w * 0.85f,
                new int[] {0x44000000, 0x00000000},
                new float[] {0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, vignette);
        return bmp;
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
        float srcRatio = (float) src.getWidth() / src.getHeight();
        float dstRatio = (float) targetW / targetH;
        Rect crop;
        if (srcRatio > dstRatio) {
            int newW = Math.round(src.getHeight() * dstRatio);
            int x = (src.getWidth() - newW) / 2;
            crop = new Rect(x, 0, x + newW, src.getHeight());
        } else {
            int newH = Math.round(src.getWidth() / dstRatio);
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
        WallpaperManager wm = WallpaperManager.getInstance(context);
        wm.setBitmap(bmp, null, true, flags);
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
        throw new IOException("Use Android 10+ or share preview on older Android");
    }
}
