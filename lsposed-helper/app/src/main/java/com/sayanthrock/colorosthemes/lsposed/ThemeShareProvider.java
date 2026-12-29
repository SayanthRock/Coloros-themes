package com.sayanthrock.colorosthemes.lsposed;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Minimal zero-dependency read-only ContentProvider for sharing exported
 * .theme packs directly via WhatsApp, Telegram, Nearby Share, or Drive.
 * Strictly confined to cacheDir/shared_themes/.
 */
public final class ThemeShareProvider extends ContentProvider {

    public static final String SHARED_DIR = "shared_themes";

    public static File sharedDir(android.content.Context context) {
        File dir = new File(context.getCacheDir(), SHARED_DIR);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static Uri uriForFile(android.content.Context context, File file) {
        return new Uri.Builder()
                .scheme("content")
                .authority(context.getPackageName() + ".themes")
                .appendPath(file.getName())
                .build();
    }

    private File resolveSafe(Uri uri) throws FileNotFoundException {
        if (getContext() == null || uri == null || uri.getLastPathSegment() == null) {
            throw new FileNotFoundException("Invalid theme URI");
        }
        String name = uri.getLastPathSegment();
        if (name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new FileNotFoundException("Unsafe filename rejected");
        }
        try {
            File base = sharedDir(getContext()).getCanonicalFile();
            File target = new File(base, name).getCanonicalFile();
            if (!target.getPath().startsWith(base.getPath() + File.separator) || !target.isFile()) {
                throw new FileNotFoundException("Theme file not found");
            }
            return target;
        } catch (IOException e) {
            throw new FileNotFoundException(e.getMessage());
        }
    }

    @Override public boolean onCreate() { return true; }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        try {
            File f = resolveSafe(uri);
            String[] cols = projection != null ? projection
                    : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            MatrixCursor c = new MatrixCursor(cols, 1);
            Object[] row = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = f.getName();
                else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
                else row[i] = null;
            }
            c.addRow(row);
            return c;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override
    public String getType(Uri uri) {
        return "application/zip";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(resolveSafe(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
