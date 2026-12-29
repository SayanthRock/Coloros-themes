package com.sayanthrock.colorosthemes.lsposed;

import android.content.Context;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Real .theme / .zip package inspector with zip-slip detection, asset category
 * counts, size summary, and themeInfo.xml / theme.json extraction.
 */
public final class ThemePackageInspector {

    private ThemePackageInspector() { }

    public static String inspect(Context context, Uri uri) {
        StringBuilder entries = new StringBuilder();
        List<String> unsafe = new ArrayList<>();
        int count = 0;
        long totalBytes = 0;
        int wallpapers = 0, icons = 0, fonts = 0, sounds = 0, lock = 0, overlays = 0;
        String metaName = "";
        String metaContent = "";

        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return "Could not open selected package.";
            try (ZipInputStream zip = new ZipInputStream(in)) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    count++;
                    String name = entry.getName();
                    if (!SafetyGuard.isSafeZipEntry(name)) {
                        unsafe.add(name);
                    }
                    String lower = name.toLowerCase(Locale.US);
                    if (lower.contains("wallpaper")) wallpapers++;
                    if (lower.contains("icon")) icons++;
                    if (lower.contains("font") || lower.endsWith(".ttf") || lower.endsWith(".otf")) fonts++;
                    if (lower.contains("sound") || lower.endsWith(".ogg") || lower.endsWith(".mp3")) sounds++;
                    if (lower.contains("lock")) lock++;
                    if (lower.contains("overlay") || lower.endsWith("colors.xml")) overlays++;

                    if (count <= 45) entries.append("• ").append(name).append('\n');

                    long size = entry.getSize();
                    if (size > 0) totalBytes += size;

                    if (metaContent.isEmpty()
                            && (lower.endsWith("themeinfo.xml") || lower.endsWith("theme.json") || lower.endsWith("module.prop"))) {
                        metaName = name;
                        metaContent = readSnippet(zip, 4096);
                    }
                    zip.closeEntry();
                }
            }
        } catch (Exception e) {
            return "Inspection failed: " + e.getMessage();
        }

        StringBuilder report = new StringBuilder();
        report.append("Entries: ").append(count);
        if (totalBytes > 0) {
            report.append("  •  Approx. ").append(String.format(Locale.US, "%.2f MB", totalBytes / (1024.0 * 1024.0)));
        }
        report.append('\n');
        report.append("Detected: wallpapers=").append(wallpapers)
                .append(", icons=").append(icons)
                .append(", fonts=").append(fonts)
                .append(", lock=").append(lock)
                .append(", sounds=").append(sounds)
                .append(", overlays=").append(overlays).append('\n');

        if (!unsafe.isEmpty()) {
            report.append("\nSAFETY WARNING: Unsafe paths found (").append(unsafe.size()).append("):\n");
            for (int i = 0; i < Math.min(5, unsafe.size()); i++) {
                report.append("  ! ").append(unsafe.get(i)).append('\n');
            }
        } else {
            report.append("Safety check: passed (no zip-slip paths)\n");
        }

        if (!metaContent.isEmpty()) {
            report.append("\nMetadata (").append(metaName).append("):\n").append(metaContent.trim()).append('\n');
        } else {
            report.append("\nNo themeInfo.xml / theme.json / module.prop found.\n");
        }

        report.append("\nFiles (first ").append(Math.min(count, 45)).append("):\n").append(entries);
        return report.toString();
    }

    private static String readSnippet(ZipInputStream zip, int maxBytes) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int remaining = maxBytes;
        while (remaining > 0) {
            int n = zip.read(buf, 0, Math.min(buf.length, remaining));
            if (n <= 0) break;
            out.write(buf, 0, n);
            remaining -= n;
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
