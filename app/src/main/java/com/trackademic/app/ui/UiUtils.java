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
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(tv.getContext(), 99));
        tv.setBackground(d);
        tv.setTextColor(fg);
    }
}
