package com.trackademic.app.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/** Small helpers shared by the screens. */
public final class UiUtils {
    private UiUtils() { }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static int color(Context c, int res) {
        return ContextCompat.getColor(c, res);
    }

    /** Gives a TextView a rounded "pill" background and text color. */
    public static void pill(TextView tv, int bg, int fg) {
        tag(tv, bg, fg, 99);
    }

    /** Rounded background with a custom corner radius (used for the grade chips). */
    public static void tag(TextView tv, int bg, int fg, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(tv.getContext(), radiusDp));
        tv.setBackground(d);
        tv.setTextColor(fg);
    }
}
