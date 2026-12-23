package com.trackademic.app.ui;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.MotionEvent;
import android.widget.EditText;

import com.trackademic.app.R;

/** Puts a "show / hide password" eye at the right end of a password box. */
public final class PasswordEye {
    private PasswordEye() { }

    @SuppressLint("ClickableViewAccessibility")
    public static void attach(EditText et) {
        show(et, false);
        et.setOnTouchListener((v, event) -> {
            if (event.getAction() != MotionEvent.ACTION_UP) return false;
            int iconStart = et.getWidth() - et.getPaddingRight() - UiUtils.dp(et.getContext(), 36);
            if (event.getX() < iconStart) return false;
            boolean visible = (et.getInputType() & InputType.TYPE_MASK_VARIATION) == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
            show(et, !visible);
            v.performClick();
            return true;
        });
    }

    private static void show(EditText et, boolean visible) {
        int selection = et.getSelectionEnd();
        Typeface tf = et.getTypeface();
        et.setInputType(InputType.TYPE_CLASS_TEXT | (visible
                ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_TEXT_VARIATION_PASSWORD));
        et.setTypeface(tf);
        et.setCompoundDrawablesWithIntrinsicBounds(0, 0, visible ? R.drawable.ic_eye_off : R.drawable.ic_eye, 0);
        et.setCompoundDrawablePadding(UiUtils.dp(et.getContext(), 8));
        if (selection >= 0) et.setSelection(Math.min(selection, et.getText().length()));
    }
}