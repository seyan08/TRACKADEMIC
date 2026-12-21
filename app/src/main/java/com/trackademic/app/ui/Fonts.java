package com.trackademic.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.res.ResourcesCompat;

import com.trackademic.app.R;

/** Gives the big headings the Bricolage Grotesque font. */
public final class Fonts {
    private static final float HEADING_MIN_SP = 17.5f;
    private static Typeface heading;
    private static boolean warned;

    private Fonts() { }

    /** Walks a screen and sets the heading font on every large TextView. */
    public static void applyHeadings(View root) {
        Typeface tf = heading(root.getContext());
        if (tf == null) return;
        walk(root, tf);
    }

    private static Typeface heading(Context context) {
        if (heading == null) {
            try {
                heading = ResourcesCompat.getFont(context, R.font.bricolage_grotesque_extrabold);
            } catch (Exception ignored) {
                heading = null;
            }
            if (heading == null && !warned) {
                warned = true;
                Toast.makeText(context, "Heading font could not be loaded", Toast.LENGTH_LONG).show();
            }
        }
        return heading;
    }

    private static void walk(View v, Typeface tf) {
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) v;
            for (int i = 0; i < group.getChildCount(); i++) walk(group.getChildAt(i), tf);
        } else if (v instanceof TextView && !(v instanceof EditText) && !(v instanceof Button)) {
            TextView t = (TextView) v;
            float sp = t.getTextSize()
                    / t.getResources().getDisplayMetrics().density
                    / t.getResources().getConfiguration().fontScale;
            if (sp >= HEADING_MIN_SP) t.setTypeface(tf);
        }
    }
}