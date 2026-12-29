package com.sayanthrock.colorosthemes.lsposed;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Full in-app .theme / .zip inspector, exporter, and importer.
 * - Exports valid OplusSmartPhoneThemeInfo .theme archives readable by
 *   scripts/inspect-theme-package.py and shareable between customers.
 * - Imports Rock .theme packs AND third-party ColorOS/realme/OnePlus .theme
 *   files safely (zip-slip checks, XXE-safe XML tag parsing, bounded bitmap decode)
 *   so customers can preview and apply wallpapers directly inside the app.
 */
public final class ThemePackageInspector {

    public static final class ImportedTheme {
        public final String report;
        public final ThemePackCodec.ThemePack rockPack; // non-null if exported by Rock Customizer
        public final Bitmap lockBitmap;
        public final Bitmap homeBitmap;
        public final List<NamedBitmap> previews;
        public final String title;
        public final String author;
        public final boolean safe;

        ImportedTheme(String report, ThemePackCodec.ThemePack rockPack, Bitmap lockBitmap,
                      Bitmap homeBitmap, List<NamedBitmap> previews, String title, String author,
                      boolean safe) {
            this.report = report;
            this.rockPack = rockPack;
            this.lockBitmap = lockBitmap;
            this.homeBitmap = homeBitmap;
            this.previews = previews;
            this.title = title;
            this.author = author;
            this.safe = safe;
        }
    }

    public static final class NamedBitmap {
        public final String name;
        public final Bitmap bitmap;

        NamedBitmap(String name, Bitmap bitmap) {
            this.name = name;
            this.bitmap = bitmap;
        }
    }

    private static final int MAX_IMAGE_BYTES = 12 * 1024 * 1024;
    private static final int MAX_PREVIEWS = 4;

    private ThemePackageInspector() { }

    public static void exportThemeArchive(OutputStream out, ThemePackCodec.ThemePack pack,
                                          Bitmap crispLock, Bitmap blurredHome, Bitmap previewThumb) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            writeText(zip, "themeInfo.xml", ThemePackCodec.buildThemeInfoXml(pack));
            writeText(zip, "rock_theme.json", ThemePackCodec.toJson(pack).toString());
            writeText(zip, "colors.xml", ThemePackCodec.buildColorsXml(pack));
            if (crispLock != null) {
                writePng(zip, "lock_wallpaper", crispLock);
            }
            if (blurredHome != null) {
                writePng(zip, "wallpaper", blurredHome);
            } else if (crispLock != null) {
                writePng(zip, "wallpaper", crispLock);
            }
            if (previewThumb != null) {
                writePng(zip, "picture/preview.png", previewThumb);
            }
            writeText(zip, "README.md",
                    "# " + pack.name + "\n\n"
                            + "Author: " + pack.author + "\n"
                            + pack.description + "\n\n"
                            + "Import directly inside Rock ColorOS Customizer (Theme → Import .theme).\n"
                            + "Systemless-friendly, zero direct system partition writes.\n");
        }
    }

    public static String inspect(Context context, Uri uri) {
        ImportedTheme imported = importTheme(context, uri);
        String rep = imported.report;
        if (imported.lockBitmap != null) imported.lockBitmap.recycle();
        if (imported.homeBitmap != null) imported.homeBitmap.recycle();
        for (NamedBitmap nb : imported.previews) {
            if (nb.bitmap != null) nb.bitmap.recycle();
        }
        return rep;
    }

    public static ImportedTheme importTheme(Context context, Uri uri) {
        StringBuilder entries = new StringBuilder();
        List<String> unsafe = new ArrayList<>();
        int count = 0;
        long totalBytes = 0;
        int wallpapers = 0, icons = 0, fonts = 0, sounds = 0, lock = 0, overlays = 0;
        String themeInfoXml = "";
        String rockJson = "";
        Bitmap lockBmp = null;
        Bitmap homeBmp = null;
        List<NamedBitmap> previews = new ArrayList<>();

        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return new ImportedTheme("Could not open selected package.", null, null, null,
                        previews, "Unknown", "", false);
            }
            try (ZipInputStream zip = new ZipInputStream(in)) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    count++;
                    String name = entry.getName();
                    if (!SafetyGuard.isSafeZipEntry(name)) {
                        unsafe.add(name);
                        zip.closeEntry();
                        continue;
                    }
                    String lower = name.toLowerCase(Locale.US);
                    if (lower.contains("wallpaper")) wallpapers++;
                    if (lower.contains("icon")) icons++;
                    if (lower.contains("font") || lower.endsWith(".ttf") || lower.endsWith(".otf")) fonts++;
                    if (lower.contains("sound") || lower.endsWith(".ogg") || lower.endsWith(".mp3")) sounds++;
                    if (lower.contains("lock")) lock++;
                    if (lower.contains("overlay") || lower.endsWith("colors.xml")) overlays++;

                    if (count <= 45) entries.append("• ").append(name).append('\n');
                    if (entry.getSize() > 0) totalBytes += entry.getSize();

                    if (themeInfoXml.isEmpty() && lower.endsWith("themeinfo.xml")) {
                        themeInfoXml = new String(readBounded(zip, 32768), StandardCharsets.UTF_8);
                    } else if (rockJson.isEmpty() && lower.endsWith("rock_theme.json")) {
                        rockJson = new String(readBounded(zip, 32768), StandardCharsets.UTF_8);
                    } else if (!entry.isDirectory() && (isImageFile(lower) || lower.equals("wallpaper") || lower.equals("lock_wallpaper"))) {
                        if (lockBmp == null && (lower.contains("lock.png") || lower.contains("lock.jpg") || lower.equals("lock_wallpaper"))) {
                            lockBmp = decodeSafe(readBounded(zip, MAX_IMAGE_BYTES), 1080);
                        } else if (homeBmp == null && (lower.equals("wallpaper") || lower.contains("home_blurred") || lower.contains("home.png") || lower.contains("home.jpg") || lower.contains("desktop"))) {
                            homeBmp = decodeSafe(readBounded(zip, MAX_IMAGE_BYTES), 1080);
                        } else if (previews.size() < MAX_PREVIEWS) {
                            Bitmap decoded = decodeSafe(readBounded(zip, MAX_IMAGE_BYTES), 960);
                            if (decoded != null) previews.add(new NamedBitmap(name, decoded));
                        }
                    }
                    zip.closeEntry();
                }
            }
        } catch (Exception e) {
            return new ImportedTheme("Inspection failed: " + e.getMessage(), null, lockBmp, homeBmp,
                    previews, "Error", "", false);
        }

        ThemePackCodec.ThemePack rockPack = null;
        if (!rockJson.isEmpty()) {
            try { rockPack = ThemePackCodec.fromJson(rockJson); } catch (Exception ignored) { }
        }

        String title = rockPack != null ? rockPack.name
                : firstNonEmpty(ThemePackCodec.extractXmlTag(themeInfoXml, "Summary"),
                ThemePackCodec.extractXmlTag(themeInfoXml, "PackageName"), "Imported Theme");
        String author = rockPack != null ? rockPack.author
                : firstNonEmpty(ThemePackCodec.extractXmlTag(themeInfoXml, "Author"), "Unknown");
        String desc = ThemePackCodec.extractXmlTag(themeInfoXml, "Description");
        String version = ThemePackCodec.extractXmlTag(themeInfoXml, "VersionName");

        StringBuilder report = new StringBuilder();
        report.append("Theme: ").append(title);
        if (!version.isEmpty()) report.append("  v").append(version);
        report.append('\n');
        report.append("Author: ").append(author).append('\n');
        if (!desc.isEmpty()) report.append("Info: ").append(desc).append('\n');
        report.append("Entries: ").append(count);
        if (totalBytes > 0) {
            report.append("  •  ").append(String.format(Locale.US, "%.2f MB", totalBytes / (1024.0 * 1024.0)));
        }
        report.append('\n');
        report.append("Components: wallpapers=").append(wallpapers)
                .append(", icons=").append(icons)
                .append(", fonts=").append(fonts)
                .append(", lock=").append(lock)
                .append(", sounds=").append(sounds)
                .append(", overlays=").append(overlays).append('\n');
        report.append("Extractable images: lock=").append(lockBmp != null)
                .append(", home=").append(homeBmp != null)
                .append(", previews=").append(previews.size()).append('\n');
        if (rockPack != null) {
            report.append("Format: Rock Customizer Pack (full 1-tap apply supported!)\n");
        }
        if (!unsafe.isEmpty()) {
            report.append("\nSAFETY WARNING: Unsafe paths skipped (").append(unsafe.size()).append(")\n");
        } else {
            report.append("Safety check: passed (no zip-slip paths)\n");
        }
        report.append("\nFiles (first ").append(Math.min(count, 45)).append("):\n").append(entries);

        return new ImportedTheme(report.toString(), rockPack, lockBmp, homeBmp, previews,
                title, author, unsafe.isEmpty());
    }

    private static boolean isImageFile(String lower) {
        return lower.endsWith(".png") || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg") || lower.endsWith(".webp");
    }

    private static Bitmap decodeSafe(byte[] bytes, int maxDim) {
        if (bytes == null || bytes.length == 0) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= maxDim && bounds.outHeight / (sample * 2) >= maxDim) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        } catch (OutOfMemoryError | RuntimeException ignored) {
            return null;
        }
    }

    private static byte[] readBounded(ZipInputStream zip, int maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int remaining = maxBytes;
        while (remaining > 0) {
            int n = zip.read(buf, 0, Math.min(buf.length, remaining));
            if (n <= 0) break;
            out.write(buf, 0, n);
            remaining -= n;
        }
        return out.toByteArray();
    }

    private static void writeText(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static void writePng(ZipOutputStream zip, String name, Bitmap bmp) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        bmp.compress(Bitmap.CompressFormat.PNG, 95, zip);
        zip.closeEntry();
    }

    private static String firstNonEmpty(String... vals) {
        for (String v : vals) if (v != null && !v.trim().isEmpty()) return v.trim();
        return "";
    }
}
