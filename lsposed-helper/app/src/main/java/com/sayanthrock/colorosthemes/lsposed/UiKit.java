package com.sayanthrock.colorosthemes.lsposed;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
 * Reusable high-craft UI component kit for Rock Customizer v3.
 * Supports Dark, AMOLED Black, Light, and System themes with dynamic
 * luminance-aware ink colors and Easy Mode scaling.
 */
final class UiKit {

    static final String[] ACCENT_NAMES = {
            "Desert Sand", "Mint", "Oxygen Blue", "Cyan", "Violet", "Rose", "Amber", "Slate"
    };
    static final int[] ACCENT_COLORS = {
            0xFFE2B884, 0xFF62E3A4, 0xFF5C9DFF, 0xFF38BDF8,
            0xFFA78BFA, 0xFFF472B6, 0xFFFBBF24, 0xFFCBD5E1
    };

    static final class Palette {
        final boolean dark;
        final int bg;
        final int card;
        final int cardSoft;
        final int navBg;
        final int text;
        final int muted;
        final int border;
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
                card = 0xFF0F1115;
                cardSoft = 0xFF1A1E26;
                navBg = 0xF00B0D11;
                text = 0xFFF7F5F0;
                muted = 0xFFA4AAB5;
                border = 0x29FFFFFF;
                ok = 0xFF5AE09B;
                warn = 0xFFF8C55A;
                danger = 0xFFFF6B73;
            } else if (dark) {
                bg = 0xFF0E1014;
                card = 0xFF171A21;
                cardSoft = 0xFF222630;
                navBg = 0xF214171D;
                text = 0xFFF5F2EA;
                muted = 0xFFB0B5C0;
                border = 0x26FFFFFF;
                ok = 0xFF5AE09B;
                warn = 0xFFF8C55A;
                danger = 0xFFFF6B73;
            } else {
                bg = 0xFFF3F1EC;
                card = 0xFFFFFFFF;
                cardSoft = 0xFFE8E4DC;
                navBg = 0xF5FFFFFF;
                text = 0xFF15171C;
                muted = 0xFF5E626B;
                border = 0x1F000000;
                ok = 0xFF198754;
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
        TextView v = tv(s, ts(13.5f), color, false);
        v.setLineSpacing(dp(2), 1.18f);
        v.setPadding(0, dp(6), 0, dp(2));
        return v;
    }

    TextView chip(String s, int bgColor, int fgColor) {
        TextView v = tv(s, ts(11), fgColor, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(10), dp(5), dp(10), dp(5));
        v.setBackground(rounded(bgColor, 999, ContrastUtils.withAlpha(fgColor, 0x22)));
        return v;
    }

    TextView accentChip(String s) {
        return chip(s, p.accent, p.onAccent);
    }

    TextView softChip(String s, int tint) {
        return chip(s, ContrastUtils.withAlpha(tint, p.dark ? 0x28 : 0x1E), tint);
    }

    GradientDrawable rounded(int fill, int radiusDp, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) d.setStroke(Math.max(1, dp(1)), stroke);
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
        int rippleColor = ContrastUtils.withAlpha(ContrastUtils.onColor(fill), 0x24);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), base, null);
    }

    LinearLayout card(boolean elevated) {
        LinearLayout c = col();
        c.setPadding(dp(16), dp(15), dp(16), dp(15));
        c.setBackground(rounded(elevated ? p.cardSoft : p.card, 22, p.border));
        return c;
    }

    void addSection(LinearLayout parent, String title, String sub) {
        TextView t = tv(title, ts(17), p.text, true);
        t.setPadding(dp(2), dp(14), dp(2), dp(2));
        parent.addView(t, wrap());
        if (sub != null && !sub.isEmpty()) {
            TextView s = tv(sub, ts(12.5f), p.muted, false);
            s.setPadding(dp(2), 0, dp(2), dp(8));
            parent.addView(s, wrap());
        } else {
            parent.addView(spacer(6));
        }
    }

    void addInfoCard(LinearLayout parent, String title, String bodyText, String badge, int badgeTint) {
        LinearLayout c = card(false);
        LinearLayout head = row();
        head.addView(tv(title, ts(15), p.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (badge != null && !badge.isEmpty()) {
            head.addView(softChip(badge, badgeTint));
        }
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
        b.setOnClickListener(click);
        return b;
    }

    Button pillBtn(String label, boolean active, View.OnClickListener click) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(ts(12.5f));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(40));
        b.setMinimumHeight(dp(40));
        b.setPadding(dp(10), dp(6), dp(10), dp(6));
        b.setStateListAnimator(null);
        b.setTextColor(active ? p.onAccent : p.text);
        b.setBackground(rippleBg(active ? p.accent : p.cardSoft, 999, active ? 0 : p.border));
        b.setOnClickListener(click);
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
        lp.setMargins(-dp(4), 0, -dp(4), dp(8));
        parent.addView(r, lp);
        return r;
    }

    private LinearLayout tile(String title, String sub, View.OnClickListener click) {
        LinearLayout t = col();
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
        t.setBackground(rippleBg(p.card, 20, p.border));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(click);
        t.addView(tv(title, ts(14.5f), p.text, true));
        TextView sv = tv(sub, ts(12), p.muted, false);
        sv.setPadding(0, dp(4), 0, 0);
        t.addView(sv);
        return t;
    }

    Switch addSwitchCard(LinearLayout parent, String title, String sub, boolean checked,
                         String badge, int badgeTint, java.util.function.Consumer<Boolean> onToggle) {
        LinearLayout c = card(false);
        LinearLayout r = row();
        LinearLayout texts = col();
        LinearLayout titleRow = row();
        titleRow.addView(tv(title, ts(14.5f), p.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (badge != null && !badge.isEmpty()) {
            TextView b = softChip(badge, badgeTint);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
            blp.setMargins(dp(6), 0, dp(8), 0);
            titleRow.addView(b, blp);
        }
        texts.addView(titleRow);
        if (sub != null && !sub.isEmpty()) {
            TextView sv = tv(sub, ts(12), p.muted, false);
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
        int[] thumb = {p.accent, p.dark ? 0xFFBDC3CE : 0xFF7D828D};
        int[] track = {ContrastUtils.withAlpha(p.accent, 0x66), p.dark ? 0x33FFFFFF : 0x33000000};
        sw.setThumbTintList(new ColorStateList(states, thumb));
        sw.setTrackTintList(new ColorStateList(states, track));
    }

    void addGauge(LinearLayout parent, String label, String valueText, int percent, int barColor) {
        LinearLayout c = col();
        LinearLayout r = row();
        r.addView(tv(label, ts(13), p.muted, true), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(tv(valueText, ts(13), p.text, true));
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
        LinearLayout head = row();
        head.addView(tv(title, ts(14.5f), p.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView val = softChip(initialValue, p.accent);
        head.addView(val);
        c.addView(head);
        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max);
        sb.setProgress(ContrastUtils.clampInt(progress, 0, max));
        sb.setProgressTintList(ColorStateList.valueOf(p.accent));
        sb.setThumbTintList(ColorStateList.valueOf(p.accent));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(p.border));
        LinearLayout.LayoutParams slp = wrap();
        slp.setMargins(0, dp(10), 0, 0);
        c.addView(sb, slp);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                if (formatter != null) val.setText(formatter.apply(value));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                if (onDone != null) onDone.accept(seekBar.getProgress());
            }
        });
        parent.addView(c, cardLp());
        return sb;
    }

    FrameLayout phonePreview(Bitmap previewBitmap, String caption) {
        FrameLayout outer = new FrameLayout(ctx);
        outer.setPadding(dp(4), dp(4), dp(4), dp(4));
        outer.setBackground(rounded(p.dark ? 0xFF282C36 : 0xFF23262E, 26, p.border));

        FrameLayout screen = new FrameLayout(ctx);
        screen.setClipToOutline(true);
        screen.setBackground(rounded(0xFF000000, 22, 0));

        ImageView img = new ImageView(ctx);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (previewBitmap != null) img.setImageBitmap(previewBitmap);
        screen.addView(img, new FrameLayout.LayoutParams(-1, -1));

        // Top simulated clock overlay
        LinearLayout overlay = col();
        overlay.setGravity(Gravity.CENTER_HORIZONTAL);
        overlay.setPadding(dp(12), dp(18), dp(12), dp(12));
        overlay.addView(tv("09:41", 28, 0xFFFFFFFF, true));
        TextView date = tv("Tue, Dec 29", 10, 0xE0FFFFFF, true);
        date.setPadding(0, dp(2), 0, 0);
        overlay.addView(date);
        screen.addView(overlay, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        // Bottom simulated glass dock + pill
        LinearLayout bottom = col();
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        bottom.setPadding(dp(12), 0, dp(12), dp(10));
        LinearLayout dock = row();
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(dp(8), dp(6), dp(8), dp(6));
        dock.setBackground(rounded(0x66000000, 14, 0x33FFFFFF));
        for (int i = 0; i < 4; i++) {
            View icon = new View(ctx);
            int c = i == 0 ? p.accent : (i == 1 ? 0xFF62E3A4 : (i == 2 ? 0xFF5C9DFF : 0xFFF5F2EA));
            icon.setBackground(rounded(c, 5, 0));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(16), dp(16));
            ilp.setMargins(dp(4), 0, dp(4), 0);
            dock.addView(icon, ilp);
        }
        bottom.addView(dock, new LinearLayout.LayoutParams(-2, -2));
        TextView cap = tv(caption, 10, 0xF0FFFFFF, true);
        cap.setPadding(0, dp(6), 0, 0);
        bottom.addView(cap);
        screen.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        outer.addView(screen, new FrameLayout.LayoutParams(dp(156), dp(264), Gravity.CENTER));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            outer.setElevation(dp(4));
        }
        return outer;
    }

    ImageView vectorIcon(int resId, int sizeDp, int tintColor) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(resId);
        iv.setImageTintList(ColorStateList.valueOf(tintColor));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }
}
