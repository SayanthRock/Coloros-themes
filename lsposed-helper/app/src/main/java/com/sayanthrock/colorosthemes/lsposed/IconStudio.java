package com.sayanthrock.colorosthemes.lsposed;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 100% No-Root Icon Customization Engine:
 * 1) Live App Logo Switcher across 6 curated adaptive icons via <activity-alias>.
 * 2) Custom Home-Screen App Shortcut Creator using Android's ShortcutManager
 *    with selectable shapes, styles, colors, monograms, and custom labels.
 */
public final class IconStudio {

    public static final class AppLogo {
        public final String aliasName;
        public final String label;
        public final String labelMl;
        public final int mipmapRes;
        public final int swatchBg;
        public final int swatchFg;

        public AppLogo(String aliasName, String label, String labelMl,
                       int mipmapRes, int swatchBg, int swatchFg) {
            this.aliasName = aliasName;
            this.label = label;
            this.labelMl = labelMl;
            this.mipmapRes = mipmapRes;
            this.swatchBg = swatchBg;
            this.swatchFg = swatchFg;
        }
    }

    public static final class AppEntry {
        public final String packageName;
        public final String className;
        public final String label;
        public final Drawable icon;

        public AppEntry(String packageName, String className, String label, Drawable icon) {
            this.packageName = packageName;
            this.className = className;
            this.label = label;
            this.icon = icon;
        }
    }

    public static final AppLogo[] LOGOS = {
            new AppLogo("MainActivityDefault", "Prism Gold", "പ്രിസം ഗോൾഡ്", R.mipmap.ic_launcher, 0xFF141820, 0xFFEBCBA0),
            new AppLogo("MainActivityWine", "Wine Velvet", "വൈൻ വെൽവെറ്റ്", R.mipmap.ic_logo_wine, 0xFF470F22, 0xFFF5D7BC),
            new AppLogo("MainActivityEmerald", "Emerald Mint", "എമറാൾഡ്", R.mipmap.ic_logo_emerald, 0xFF0B3B31, 0xFF7CF2BA),
            new AppLogo("MainActivityOxygen", "Oxygen Blue", "ഓക്സിജൻ ബ്ലൂ", R.mipmap.ic_logo_oxygen, 0xFF0D2C66, 0xFF8ACAFF),
            new AppLogo("MainActivityOled", "Midnight OLED", "OLED ഡാർക്ക്", R.mipmap.ic_logo_oled, 0xFF000000, 0xFFE2E8F0),
            new AppLogo("MainActivityMono", "Minimal Mono", "മിനിമൽ മോണോ", R.mipmap.ic_logo_mono, 0xFFF4F1EA, 0xFF7B1E3A)
    };

    public static final String[] SHAPE_NAMES = {"Squircle", "Circle", "Rounded", "Teardrop", "Diamond"};
    public static final String[] STYLE_NAMES = {"Framed", "Glass", "Tinted", "Monogram", "Neon Ring", "Duotone", "Outline", "Gallery Photo"};

    public static final int[] ICON_PALETTE = {
            0xFF161922, 0xFF5E172E, 0xFF0B3B31, 0xFF0D2C66,
            0xFF3E1F5C, 0xFF8A4B08, 0xFFE2B884, 0xFF62E3A4,
            0xFF5C9DFF, 0xFFD94E73, 0xFFF4F1EA, 0xFF000000
    };

    private IconStudio() { }

    public static String activeLogoAlias(Context context) {
        PackageManager pm = context.getPackageManager();
        String pkg = context.getPackageName();
        for (AppLogo logo : LOGOS) {
            ComponentName cn = new ComponentName(pkg, pkg + "." + logo.aliasName);
            int state = pm.getComponentEnabledSetting(cn);
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return logo.aliasName;
            }
        }
        return LOGOS[0].aliasName;
    }

    /**
     * Switches the app's launcher logo cleanly: enables the new alias FIRST so
     * Android never sees zero launcher entry points, then disables the others.
     */
    public static boolean switchAppLogo(Context context, String targetAlias) {
        boolean found = false;
        for (AppLogo l : LOGOS) {
            if (l.aliasName.equals(targetAlias)) { found = true; break; }
        }
        if (!found) return false;
        PackageManager pm = context.getPackageManager();
        String pkg = context.getPackageName();
        try {
            ComponentName enableCn = new ComponentName(pkg, pkg + "." + targetAlias);
            pm.setComponentEnabledSetting(enableCn,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
            for (AppLogo l : LOGOS) {
                if (l.aliasName.equals(targetAlias)) continue;
                ComponentName disableCn = new ComponentName(pkg, pkg + "." + l.aliasName);
                pm.setComponentEnabledSetting(disableCn,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP);
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean supportsPinnedShortcuts(Context context) {
        ShortcutManager sm = context.getSystemService(ShortcutManager.class);
        return sm != null && sm.isRequestPinShortcutSupported();
    }

    public static List<AppEntry> listLaunchableApps(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = pm.queryIntentActivities(query, 0);
        List<AppEntry> list = new ArrayList<>();
        String selfPkg = context.getPackageName();
        for (ResolveInfo ri : infos) {
            if (ri.activityInfo == null) continue;
            if (selfPkg.equals(ri.activityInfo.packageName)) continue;
            CharSequence cs = ri.loadLabel(pm);
            String label = cs == null ? ri.activityInfo.packageName : cs.toString();
            Drawable icon = null;
            try { icon = ri.loadIcon(pm); } catch (Exception ignored) { }
            list.add(new AppEntry(ri.activityInfo.packageName, ri.activityInfo.name, label, icon));
        }
        Collections.sort(list, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return list;
    }

    /** Generates a 1–2 character monogram from an app or custom shortcut name. */
    public static String monogramText(String label) {
        if (label == null || label.trim().isEmpty()) return "R";
        String[] parts = label.trim().split("\\s+");
        if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
            return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase(Locale.US);
        }
        String single = parts[0];
        return single.substring(0, Math.min(2, single.length())).toUpperCase(Locale.US);
    }

    public static Bitmap renderCustomIcon(int sizePx, Drawable sourceIcon, String label,
                                          int shape, int style, int bgColor, int fgColor) {
        int s = Math.max(96, Math.min(512, sizePx));
        Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        float pad = s * 0.04f;
        RectF rect = new RectF(pad, pad, s - pad, s - pad);
        Path clip = buildShapePath(rect, shape);

        canvas.save();
        canvas.clipPath(clip);

        // Background fill
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (style == 1) {
            // Frosted glass gradient
            bg.setShader(new LinearGradient(0, 0, s, s,
                    ContrastUtils.withAlpha(ContrastUtils.blend(bgColor, 0xFFFFFFFF, 0.25f), 0xE8),
                    ContrastUtils.withAlpha(bgColor, 0xCC), Shader.TileMode.CLAMP));
        } else if (style == 4) {
            bg.setColor(0xFF07090F);
        } else if (style == 5) {
            bg.setShader(new LinearGradient(0, 0, s, s, bgColor, fgColor, Shader.TileMode.CLAMP));
        } else if (style == 6) {
            bg.setColor(ContrastUtils.withAlpha(bgColor, 0x22));
        } else {
            bg.setShader(new LinearGradient(0, 0, s, s,
                    ContrastUtils.blend(bgColor, 0xFFFFFFFF, 0.14f),
                    ContrastUtils.blend(bgColor, 0xFF000000, 0.22f), Shader.TileMode.CLAMP));
        }
        canvas.drawRect(rect, bg);

        // Soft top highlight sheen
        Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        sheen.setShader(new LinearGradient(0, rect.top, 0, rect.centerY() + s * 0.1f,
                0x36FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        canvas.drawRect(rect, sheen);

        if (style == 3 || sourceIcon == null) {
            // Monogram style
            Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            txt.setColor(fgColor);
            txt.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            txt.setTextAlign(Paint.Align.CENTER);
            String m = monogramText(label);
            txt.setTextSize(m.length() > 1 ? s * 0.36f : s * 0.44f);
            Paint.FontMetrics fm = txt.getFontMetrics();
            float baseY = rect.centerY() - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(m, rect.centerX(), baseY, txt);
        } else {
            int inset = Math.round(s * (style == 1 ? 0.20f : 0.21f));
            Drawable copy = sourceIcon.getConstantState() != null
                    ? sourceIcon.getConstantState().newDrawable().mutate()
                    : sourceIcon;
            if (style == 2 || style == 6 || style == 4) {
                float r = ((fgColor >>> 16) & 0xFF) / 255f;
                float g = ((fgColor >>> 8) & 0xFF) / 255f;
                float b = (fgColor & 0xFF) / 255f;
                android.graphics.ColorMatrix tint = new android.graphics.ColorMatrix(new float[]{
                        0.33f * r, 0.59f * r, 0.11f * r, 0, 20f * r,
                        0.33f * g, 0.59f * g, 0.11f * g, 0, 20f * g,
                        0.33f * b, 0.59f * b, 0.11f * b, 0, 20f * b,
                        0, 0, 0, 1, 0
                });
                copy.setColorFilter(new android.graphics.ColorMatrixColorFilter(tint));
            }
            copy.setBounds(inset, inset, s - inset, s - inset);
            copy.draw(canvas);
            copy.clearColorFilter();
        }
        canvas.restore();

        // Crisp rim border
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(2f, s * 0.018f));
        rim.setColor(style == 1 ? 0x66FFFFFF : ContrastUtils.withAlpha(fgColor, 0x33));
        if (style == 4) {
            rim.setColor(ContrastUtils.withAlpha(fgColor, 0x55));
            rim.setStrokeWidth(Math.max(6f, s * 0.055f));
            canvas.drawPath(clip, rim);
            rim.setColor(fgColor);
            rim.setStrokeWidth(Math.max(2f, s * 0.02f));
        } else if (style == 6) {
            rim.setColor(fgColor);
            rim.setStrokeWidth(Math.max(3f, s * 0.035f));
        }
        canvas.drawPath(clip, rim);
        return bmp;
    }

    /** Gallery-photo icon: center-crops the user's own image into the chosen shape. No root. */
    public static Bitmap renderPhotoIcon(int sizePx, Bitmap photo, int shape) {
        int s = Math.max(96, Math.min(512, sizePx));
        Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        float pad = s * 0.04f;
        RectF rect = new RectF(pad, pad, s - pad, s - pad);
        Path clip = buildShapePath(rect, shape);
        canvas.save();
        canvas.clipPath(clip);
        if (photo != null && !photo.isRecycled()) {
            int side = Math.min(photo.getWidth(), photo.getHeight());
            int x = (photo.getWidth() - side) / 2;
            int y = (photo.getHeight() - side) / 2;
            canvas.drawBitmap(photo, new android.graphics.Rect(x, y, x + side, y + side), rect, null);
        } else {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(0xFF161922);
            canvas.drawRect(rect, bg);
        }
        canvas.restore();
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(2f, s * 0.018f));
        rim.setColor(0x66FFFFFF);
        canvas.drawPath(clip, rim);
        return bmp;
    }

    private static Path buildShapePath(RectF r, int shape) {
        Path p = new Path();
        float w = r.width();
        float h = r.height();
        if (shape == 1) {
            p.addOval(r, Path.Direction.CW);
        } else if (shape == 2) {
            float rad = w * 0.22f;
            p.addRoundRect(r, rad, rad, Path.Direction.CW);
        } else if (shape == 3) {
            // Teardrop (modern Material / ColorOS leaf)
            float big = w * 0.48f;
            float sm = w * 0.14f;
            p.addRoundRect(r, new float[]{big, big, big, big, sm, sm, big, big}, Path.Direction.CW);
        } else if (shape == 4) {
            float cx = r.centerX(), cy = r.centerY();
            p.moveTo(cx, r.top);
            p.lineTo(r.right, cy);
            p.lineTo(cx, r.bottom);
            p.lineTo(r.left, cy);
            p.close();
        } else {
            // ColorOS / iOS Squircle approximation
            float cx = r.centerX(), cy = r.centerY();
            float k = w * 0.46f;
            p.moveTo(cx, r.top);
            p.cubicTo(cx + k, r.top, r.right, cy - k, r.right, cy);
            p.cubicTo(r.right, cy + k, cx + k, r.bottom, cx, r.bottom);
            p.cubicTo(cx - k, r.bottom, r.left, cy + k, r.left, cy);
            p.cubicTo(r.left, cy - k, cx - k, r.top, cx, r.top);
            p.close();
        }
        return p;
    }

    public static boolean pinShortcut(Context context, AppEntry app, String customLabel, Bitmap iconBmp) {
        ShortcutManager sm = context.getSystemService(ShortcutManager.class);
        if (sm == null || !sm.isRequestPinShortcutSupported()) return false;
        String finalLabel = (customLabel == null || customLabel.trim().isEmpty())
                ? app.label
                : customLabel.trim();
        Intent launch = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(app.packageName, app.className))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        String id = "rock_icon_" + app.packageName + "_" + System.currentTimeMillis();
        ShortcutInfo info = new ShortcutInfo.Builder(context, id)
                .setShortLabel(finalLabel)
                .setLongLabel(finalLabel)
                .setIcon(Icon.createWithBitmap(iconBmp))
                .setIntent(launch)
                .build();
        return sm.requestPinShortcut(info, null);
    }
}
