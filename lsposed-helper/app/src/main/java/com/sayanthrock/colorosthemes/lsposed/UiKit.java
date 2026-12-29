package com.sayanthrock.colorosthemes.lsposed;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Flagship 2026 UI design kit: layered glassmorphic cards, hairline specular
 * rims, subtle accent ambient glows, grouped dividers, Wine Velvet accent,
 * dual-mode Lock/Home phone preview, and luminance-safe typography.
 */
final class UiKit {

    static final String[] ACCENT_NAMES = {
            "Desert Sand", "Wine Velvet", "Mint", "Oxygen Blue",
            "Cyan", "Violet", "Rose", "Amber", "Slate"
    };
    static final int[] ACCENT_COLORS = {
            0xFFE2B884, 0xFFD94E73, 0xFF62E3A4, 0xFF5C9DFF,
            0xFF38BDF8, 0xFFA78BFA, 0xFFF472B6, 0xFFFBBF24, 0xFFCBD5E1
    };

    static final class Palette {
        final boolean dark;
        final int bg;
        final int bgGlow;
        final int cardTop;
        final int cardBottom;
        final int cardSoft;
        final int navBg;
        final int text;
        final int muted;
        final int border;
        final int divider;
        final int accent;
        final int onAccent;
        final int ok;
        final int warn;
        final int danger;

        Palette(String mode, boolean systemDark, int accentIndex) {
            if ("light".equals(mode)) dark = false;
            else if ("system".equals(mode)) dark = systemDark;
            else dark = true;

            accent = ACCENT_COLORS[ContrastUtils.clampInt(accentIndex, 0, ACCENT_COLORS.length - 1)];
            onAccent = ContrastUtils.onColor(accent);

            if ("amoled".equals(mode)) {
                bg = 0xFF000000;
                bgGlow = ContrastUtils.withAlpha(accent, 0x1F);
                cardTop = 0xFF13151B;
                cardBottom = 0xFF0A0B0F;
                cardSoft = 0xFF1A1D26;
                navBg = 0xEE0D0F14;
                text = 0xFFF7F5F0;
                muted = 0xFF9EA5B2;
                border = 0x2AFFFFFF;
                divider = 0x17FFFFFF;
                ok = 0xFF5AE09B;
                warn = 0xFFF8C55A;
                danger = 0xFFFF6B73;
            } else if (dark) {
                bg = 0xFF0C0E13;
                bgGlow = ContrastUtils.withAlpha(accent, 0x26);
                cardTop = 0xFF1B1F29;
                cardBottom = 0xFF14171F;
                cardSoft = 0xFF232836;
                navBg = 0xEA141821;
                text = 0xFFF5F2EA;
                muted = 0xFFAAB1C0;
                border = 0x29FFFFFF;
                divider = 0x1AFFFFFF;
                ok = 0xFF5AE09B;
                warn = 0xFFF8C55A;
                danger = 0xFFFF6B73;
            } else {
                bg = 0xFFF2EFEA;
                bgGlow = ContrastUtils.withAlpha(accent, 0x22);
                cardTop = 0xFFFFFFFF;
                cardBottom = 0xFFF8F6F2;
                cardSoft = 0xFFE9E4DC;
                navBg = 0xF0FFFFFF;
                text = 0xFF16181F;
                muted = 0xFF5C616B;
                border = 0x1E000000;
                divider = 0x14000000;
                ok = 0xFF15804C;
                warn = 0xFFB4690E;
                danger = 0xFFC92A37;
            }
        }
    }

    private final Context ctx;
    final Palette p;
    private final boolean easy;
    private final boolean ml;

    UiKit(Context ctx, Palette p, boolean easy, boolean ml) {
        this.ctx = ctx;
        this.p = p;
        this.easy = easy;
        this.ml = ml;
    }

    String tr(String en, String mal) { return ml ? mal : en; }
    float ts(float sp) { return easy ? sp * 1.15f : sp; }
    int dp(int v) { return Math.round(v * ctx.getResources().getDisplayMetrics().density); }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout.LayoutParams wrap() { return new LinearLayout.LayoutParams(-1, -2); }

    LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = wrap();
        lp.setMargins(0, 0, 0, dp(12));
        return lp;
    }

    LinearLayout.LayoutParams weight(int marginH) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(dp(marginH), dp(3), dp(marginH), dp(3));
        return lp;
    }

    View spacer(int h) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(h)));
        return v;
    }

    View divider() {
        View v = new View(ctx);
        v.setBackgroundColor(p.divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        lp.setMargins(0, dp(8), 0, dp(8));
        v.setLayoutParams(lp);
        return v;
    }

    /** Ambient background gradient with soft accent radial bloom at the top. */
    LayerDrawable ambientBg() {
        GradientDrawable base = new GradientDrawable();
        base.setColor(p.bg);
        GradientDrawable glow = new GradientDrawable();
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glow.setGradientRadius(dp(360));
        glow.setGradientCenter(0.85f, 0.0f);
        glow.setColors(new int[]{p.bgGlow, 0x00000000});
        return new LayerDrawable(new GradientDrawable[]{base, glow});
    }

    TextView tv(String s, float sp, int color, boolean bold) {
        TextView v = new TextView(ctx);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        v.setIncludeFontPadding(false);
        return v;
    }

    TextView body(String s, int color) {
        TextView v = tv(s, ts(13), color, false);
        v.setLineSpacing(dp(2), 1.2f);
        v.setPadding(0, dp(5), 0, dp(2));
        return v;
    }

    TextView chip(String s, int bgColor, int fgColor) {
        TextView v = tv(s, ts(10.5f), fgColor, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(10), dp(5), dp(10), dp(5));
        v.setBackground(rounded(bgColor, 999, ContrastUtils.withAlpha(fgColor, 0x22)));
        return v;
    }

    TextView softChip(String s, int tint) {
        return chip(s, ContrastUtils.withAlpha(tint, p.dark ? 0x28 : 0x1D), tint);
    }

    GradientDrawable rounded(int fill, int radiusDp, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    GradientDrawable glassCardBg(boolean elevated) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                elevated
                        ? new int[]{ContrastUtils.blend(p.cardSoft, p.accent, 0.08f), p.cardTop}
                        : new int[]{p.cardTop, p.cardBottom});
        d.setCornerRadius(dp(24));
        d.setStroke(Math.max(1, dp(1)), elevated ? ContrastUtils.withAlpha(p.accent, 0x55) : p.border);
        return d;
    }

    GradientDrawable gradientBox(int start, int end, int radiusDp, int stroke) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    RippleDrawable rippleBg(int fill, int radiusDp, int stroke) {
        GradientDrawable base = rounded(fill, radiusDp, stroke);
        int rippleColor = ContrastUtils.withAlpha(ContrastUtils.onColor(fill), 0x28);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), base, null);
    }

    LinearLayout card(boolean elevated) {
        LinearLayout c = col();
        c.setPadding(dp(16), dp(15), dp(16), dp(15));
        c.setBackground(glassCardBg(elevated));
        if (!p.dark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            c.setElevation(dp(1));
        }
        return c;
    }

    void addSection(LinearLayout parent, String title, String sub) {
        LinearLayout h = col();
        h.setPadding(dp(4), dp(16), dp(4), dp(8));
        TextView t = tv(title, ts(16.5f), p.text, true);
        t.setLetterSpacing(-0.01f);
        h.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = tv(sub, ts(12), p.muted, false);
            s.setPadding(0, dp(3), 0, 0);
            h.addView(s);
        }
        parent.addView(h, wrap());
    }

    void addInfoCard(LinearLayout parent, String title, String bodyText, String badge, int badgeTint) {
        LinearLayout c = card(false);
        LinearLayout head = row();
        head.addView(tv(title, ts(14.5f), p.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (badge != null && !badge.isEmpty()) head.addView(softChip(badge, badgeTint));
        c.addView(head);
        c.addView(body(bodyText, p.muted));
        parent.addView(c, cardLp());
    }

    Button button(String label, boolean primary, View.OnClickListener click) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(ts(13.5f));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(48));
        b.setMinimumHeight(dp(48));
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        b.setStateListAnimator(null);
        int fill = primary ? p.accent : p.cardSoft;
        int fg = primary ? p.onAccent : p.text;
        int stroke = primary ? 0 : p.border;
        b.setTextColor(fg);
        b.setBackground(rippleBg(fill, 16, stroke));
        b.setOnClickListener(v -> { pulse(v); click.onClick(v); });
        return b;
    }

    Button pillBtn(String label, boolean active, View.OnClickListener click) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(ts(12));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(38));
        b.setMinimumHeight(dp(38));
        b.setPadding(dp(9), dp(6), dp(9), dp(6));
        b.setStateListAnimator(null);
        b.setTextColor(active ? p.onAccent : p.text);
        b.setBackground(rippleBg(active ? p.accent : p.cardSoft, 999, active ? 0 : p.border));
        b.setOnClickListener(v -> { pulse(v); click.onClick(v); });
        return b;
    }

    void addAction(LinearLayout parent, String label, boolean primary, View.OnClickListener click) {
        Button b = button(label, primary, click);
        LinearLayout.LayoutParams lp = wrap();
        lp.setMargins(0, dp(2), 0, dp(8));
        parent.addView(b, lp);
    }

    LinearLayout addTileRow(LinearLayout parent, String t1, String s1, View.OnClickListener c1,
                            String t2, String s2, View.OnClickListener c2) {
        LinearLayout r = row();
        r.addView(tile(t1, s1, c1), weight(4));
        r.addView(tile(t2, s2, c2), weight(4));
        LinearLayout.LayoutParams lp = wrap();
        lp.setMargins(-dp(4), 0, -dp(4), dp(6));
        parent.addView(r, lp);
        return r;
    }

    private LinearLayout tile(String title, String sub, View.OnClickListener click) {
        LinearLayout t = col();
        if (click == null) { t.setVisibility(View.INVISIBLE); return t; }
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable bg = glassCardBg(false);
        t.setBackground(new RippleDrawable(
                ColorStateList.valueOf(ContrastUtils.withAlpha(p.accent, 0x22)), bg, null));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(v -> { pulse(v); click.onClick(v); });
        View dot = new View(ctx);
        dot.setBackground(rounded(ContrastUtils.withAlpha(p.accent, 0xCC), 999, 0));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(22), dp(4));
        dlp.setMargins(0, 0, 0, dp(10));
        t.addView(dot, dlp);
        t.addView(tv(title, ts(14), p.text, true));
        TextView sv = tv(sub, ts(11.5f), p.muted, false);
        sv.setPadding(0, dp(4), 0, 0);
        sv.setLineSpacing(dp(1), 1.15f);
        t.addView(sv);
        return t;
    }

    Switch addSwitchCard(LinearLayout parent, String title, String sub, boolean checked,
                         String badge, int badgeTint, java.util.function.Consumer<Boolean> onToggle) {
        LinearLayout c = card(false);
        LinearLayout r = row();
        LinearLayout texts = col();
        LinearLayout titleRow = row();
        titleRow.addView(tv(title, ts(14), p.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (badge != null && !badge.isEmpty()) {
            TextView b = softChip(badge, badgeTint);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
            blp.setMargins(dp(6), 0, dp(8), 0);
            titleRow.addView(b, blp);
        }
        texts.addView(titleRow);
        if (sub != null && !sub.isEmpty()) {
            TextView sv = tv(sub, ts(11.5f), p.muted, false);
            sv.setPadding(0, dp(3), dp(8), 0);
            texts.addView(sv);
        }
        r.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        Switch sw = new Switch(ctx);
        sw.setMinHeight(dp(44));
        sw.setChecked(checked);
        styleSwitch(sw);
        sw.setOnCheckedChangeListener((btn, isChecked) -> onToggle.accept(isChecked));
        r.addView(sw);
        c.addView(r);
        parent.addView(c, cardLp());
        return sw;
    }

    void styleSwitch(Switch sw) {
        int[][] states = {{android.R.attr.state_checked}, {}};
        int[] thumb = {p.accent, p.dark ? 0xFFB8C0CC : 0xFF7D828D};
        int[] track = {ContrastUtils.withAlpha(p.accent, 0x66), p.dark ? 0x33FFFFFF : 0x2E000000};
        sw.setThumbTintList(new ColorStateList(states, thumb));
        sw.setTrackTintList(new ColorStateList(states, track));
    }

    void addGauge(LinearLayout parent, String label, String valueText, int percent, int barColor) {
        LinearLayout c = col();
        LinearLayout r = row();
        r.addView(tv(label, ts(12.5f), p.muted, true), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(tv(valueText, ts(12.5f), p.text, true));
        c.addView(r);
        ProgressBar bar = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(ContrastUtils.clampInt(percent, 0, 100));
        bar.setProgressTintList(ColorStateList.valueOf(barColor));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(p.cardSoft));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(7));
        blp.setMargins(0, dp(5), 0, dp(10));
        c.addView(bar, blp);
        parent.addView(c, wrap());
    }

    SeekBar addSliderCard(LinearLayout parent, String title, String initialValue, int max, int progress,
                          java.util.function.IntFunction<String> formatter,
                          java.util.function.IntConsumer onDone) {
        LinearLayout c = card(false);
        addSliderInline(c, title, initialValue, max, progress, formatter, onDone);
        parent.addView(c, cardLp());
        return null;
    }

    SeekBar addSliderInline(LinearLayout parent, String title, String initialValue, int max, int progress,
                            java.util.function.IntFunction<String> formatter,
                            java.util.function.IntConsumer onDone) {
        LinearLayout head = row();
        head.addView(tv(title, ts(13.5f), p.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView val = softChip(initialValue, p.accent);
        head.addView(val);
        parent.addView(head);
        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max);
        sb.setProgress(ContrastUtils.clampInt(progress, 0, max));
        sb.setProgressTintList(ColorStateList.valueOf(p.accent));
        sb.setThumbTintList(ColorStateList.valueOf(p.accent));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(p.border));
        LinearLayout.LayoutParams slp = wrap();
        slp.setMargins(0, dp(8), 0, dp(4));
        parent.addView(sb, slp);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                if (formatter != null) val.setText(formatter.apply(value));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                if (onDone != null) onDone.accept(seekBar.getProgress());
            }
        });
        return sb;
    }

    /** Dual-mode interactive phone frame: Lock Screen clock OR Home Screen icon grid. */
    FrameLayout phonePreview(Bitmap previewBitmap, String caption, boolean homeMode) {
        FrameLayout outer = new FrameLayout(ctx);
        outer.setPadding(dp(5), dp(5), dp(5), dp(5));
        outer.setBackground(rounded(p.dark ? 0xFF282D38 : 0xFF22252E, 28, ContrastUtils.withAlpha(0xFFFFFFFF, 0x24)));

        FrameLayout screen = new FrameLayout(ctx);
        screen.setClipToOutline(true);
        screen.setBackground(rounded(0xFF000000, 23, 0));

        ImageView img = new ImageView(ctx);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (previewBitmap != null) img.setImageBitmap(previewBitmap);
        screen.addView(img, new FrameLayout.LayoutParams(-1, -1));

        // Status bar dots
        LinearLayout sb = row();
        sb.setPadding(dp(12), dp(8), dp(12), 0);
        sb.addView(tv("9:41", 8.5f, 0xE6FFFFFF, true), new LinearLayout.LayoutParams(0, -2, 1f));
        sb.addView(tv("5G  92%", 8f, 0xD8FFFFFF, true));
        screen.addView(sb, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        if (!homeMode) {
            LinearLayout lock = col();
            lock.setGravity(Gravity.CENTER_HORIZONTAL);
            lock.setPadding(dp(10), dp(34), dp(10), 0);
            lock.addView(tv("Tue, Dec 29", 9.5f, 0xE6FFFFFF, true));
            TextView clk = tv("09:41", 34, 0xFFFFFFFF, true);
            clk.setLetterSpacing(-0.02f);
            lock.addView(clk);
            TextView pill = tv("Lock Screen • Crisp", 8.5f, 0xF0FFFFFF, true);
            pill.setPadding(dp(8), dp(3), dp(8), dp(3));
            pill.setBackground(rounded(0x44000000, 999, 0x33FFFFFF));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
            plp.setMargins(0, dp(8), 0, 0);
            lock.addView(pill, plp);
            screen.addView(lock, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        } else {
            // Realistic Home Screen icon grid to preview blur legibility!
            LinearLayout grid = col();
            grid.setGravity(Gravity.CENTER_HORIZONTAL);
            grid.setPadding(dp(14), dp(34), dp(14), 0);
            int[] iconCols = {p.accent, 0xFF62E3A4, 0xFF5C9DFF, 0xFFF472B6, 0xFFA78BFA, 0xFFFBBF24, 0xFF38BDF8, 0xFFD94E73};
            String[] iconLbls = {"Theme", "Photos", "Music", "Notes", "Clock", "Store", "Mail", "Camera"};
            for (int r = 0; r < 2; r++) {
                LinearLayout row = row();
                row.setPadding(0, 0, 0, dp(12));
                for (int c = 0; c < 4; c++) {
                    int idx = r * 4 + c;
                    LinearLayout item = col();
                    item.setGravity(Gravity.CENTER);
                    View ic = new View(ctx);
                    ic.setBackground(gradientBox(iconCols[idx], ContrastUtils.blend(iconCols[idx], 0xFF000000, 0.25f), 8, 0x44FFFFFF));
                    item.addView(ic, new LinearLayout.LayoutParams(dp(24), dp(24)));
                    TextView l = tv(iconLbls[idx], 7f, 0xF5FFFFFF, true);
                    l.setPadding(0, dp(3), 0, 0);
                    l.setShadowLayer(4f, 0f, 1f, 0x99000000);
                    item.addView(l);
                    row.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
                }
                grid.addView(row, uiWrap());
            }
            screen.addView(grid, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        }

        // Frosted dock
        LinearLayout bottom = col();
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        bottom.setPadding(dp(10), 0, dp(10), dp(10));
        LinearLayout dock = row();
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(dp(8), dp(6), dp(8), dp(6));
        dock.setBackground(rounded(0x5A000000, 14, 0x33FFFFFF));
        for (int i = 0; i < 4; i++) {
            View icon = new View(ctx);
            int c = i == 0 ? p.accent : (i == 1 ? 0xFF62E3A4 : (i == 2 ? 0xFF5C9DFF : 0xFFF5F2EA));
            icon.setBackground(rounded(c, 6, 0));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(18), dp(18));
            ilp.setMargins(dp(5), 0, dp(5), 0);
            dock.addView(icon, ilp);
        }
        bottom.addView(dock, new LinearLayout.LayoutParams(-2, -2));
        TextView cap = tv(caption, 9f, 0xF0FFFFFF, true);
        cap.setPadding(0, dp(5), 0, 0);
        cap.setShadowLayer(4f, 0f, 1f, 0x99000000);
        bottom.addView(cap);
        screen.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        outer.addView(screen, new FrameLayout.LayoutParams(dp(168), dp(286), Gravity.CENTER));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            outer.setElevation(dp(8));
        }
        return outer;
    }

    private LinearLayout.LayoutParams uiWrap() { return new LinearLayout.LayoutParams(-1, -2); }

    ImageView vectorIcon(int resId, int sizeDp, int tintColor) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(resId);
        iv.setImageTintList(ColorStateList.valueOf(tintColor));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    void pulse(View v) {
        v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(110).start())
                .start();
    }
}
