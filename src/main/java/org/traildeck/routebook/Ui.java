package org.traildeck.routebook;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

final class Ui {
    static final int INK = 0xff163c34, GREEN = 0xff106149, MUTED = 0xff50685f,
            CLAY = 0xff9c4c20, RED = 0xffa33325, MINT = 0xffdceee2, PAPER = 0xfff6f6ef,
            LINE = 0xffdae3db, WHITE = 0xffffffff;

    private Ui() {}

    static String language(Context c) {
        return c.getSharedPreferences("preferences", 0).getString("language", "");
    }

    static String t(Context c, String en, String zh) {
        String lang = language(c);
        if (lang.isEmpty()) lang = Locale.getDefault().getLanguage();
        return "zh".equals(lang) ? zh : en;
    }

    static int dp(Context c, int value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    static String distance(Context c, int m) {
        if (m < 1000) return m + t(c, " m", " 米");
        String whole = Integer.toString(m / 1000);
        if (m % 1000 != 0) whole += "." + String.format(Locale.ROOT, "%03d", m % 1000).replaceFirst("0+$", "");
        return whole + t(c, " km", " 公里");
    }

    static GradientDrawable bg(Context c, int color, int radius) {
        GradientDrawable b = new GradientDrawable();
        b.setCornerRadius(dp(c, radius));
        b.setColor(color);
        return b;
    }

    static TextView text(Context c, String s, int size, int color) {
        TextView label = new TextView(c);
        label.setTextColor(color);
        label.setTextSize(size);
        label.setText(s);
        label.setIncludeFontPadding(false);
        label.setLineSpacing(dp(c, 2), 1);
        label.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_LTR);
        return label;
    }

    static TextView heading(Context c, String s, int sp) {
        TextView label = text(c, s, sp, INK);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setLetterSpacing(-0.018f);
        return label;
    }

    static TextView eyebrow(Context c, String s) {
        TextView label = text(c, s.toUpperCase(Locale.ROOT), 12, GREEN);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setLetterSpacing(0.09f);
        return label;
    }

    static LinearLayout column(Context c) {
        LinearLayout layout = new LinearLayout(c);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    static LinearLayout row(Context c) {
        LinearLayout layout = new LinearLayout(c);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    static LinearLayout page(Context c) {
        LinearLayout p = column(c);
        int screen = c.getResources().getConfiguration().screenWidthDp;
        int side = dp(c, Math.max(screen < 355 ? 14 : 18, (screen - 620) / 2));
        p.setPadding(side, dp(c, 6), side, dp(c, 22));
        return p;
    }

    static ScrollView scroll(LinearLayout page) {
        ScrollView scroll = new ScrollView(page.getContext());
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.setBackgroundColor(PAPER);
        scroll.addView(page, -1, -2);
        return scroll;
    }

    static LinearLayout card(Context c) {
        LinearLayout panel = column(c);
        GradientDrawable b = bg(c, WHITE, 20);
        b.setStroke(1, LINE);
        panel.setBackground(b);
        int pad = dp(c, 16);
        panel.setPadding(pad, pad, pad, pad);
        return panel;
    }

    static void add(LinearLayout parent, View v, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(parent.getContext(), top);
        parent.addView(v, lp);
    }

    static void weight(LinearLayout parent, View v, int left) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(parent.getContext(), left);
        parent.addView(v, lp);
    }

    static RippleDrawable ripple(Context c, int color, int radius) {
        int overlay = color == GREEN ? 0x40ffffff : 0x20106149;
        return new RippleDrawable(ColorStateList.valueOf(overlay), bg(c, color, radius), bg(c, WHITE, radius));
    }

    private static Button button(Context c, String label, int color, int fill) {
        Button b = new Button(c);
        b.setBackground(ripple(c, fill, 14));
        b.setStateListAnimator(null);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setLetterSpacing(0);
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},
                new int[]{fill == GREEN ? 0xaaffffff : 0x8850685f, color}));
        b.setText(label);
        b.setMinimumWidth(0);
        b.setMinWidth(0);
        b.setMinimumHeight(dp(c, 48));
        b.setMinHeight(dp(c, 48));
        b.setPadding(dp(c, 10), dp(c, 9), dp(c, 10), dp(c, 9));
        return b;
    }

    static Button primary(Context c, String s) { return button(c, s, WHITE, GREEN); }
    static Button secondary(Context c, String s) { return button(c, s, GREEN, MINT); }
    static Button link(Context c, String s) { return button(c, s, GREEN, 0); }

    static EditText input(Context c, String hint) {
        EditText edit = new EditText(c);
        edit.setTextSize(16);
        edit.setTextColor(INK);
        edit.setHintTextColor(MUTED);
        edit.setHint(hint);
        edit.setMinHeight(dp(c, 48));
        edit.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        GradientDrawable b = bg(c, 0xfff7faf7, 12);
        b.setStroke(dp(c, 1), 0xffbfcec5);
        edit.setBackground(b);
        int pad = dp(c, 12);
        edit.setPadding(pad, pad, pad, pad);
        return edit;
    }

    static void share(Context c, String subject, String body) {
        if (body.length() > 100000) {
            Toast.makeText(c, t(c, "Shorten the text before sharing.", "内容过长，请精简后再分享。"), Toast.LENGTH_LONG).show();
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, body);
        try {
            c.startActivity(Intent.createChooser(send, t(c, "Share with", "分享至")));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(c, t(c, "No sharing app available", "没有可用的分享应用"), Toast.LENGTH_SHORT).show();
        }
    }
}
