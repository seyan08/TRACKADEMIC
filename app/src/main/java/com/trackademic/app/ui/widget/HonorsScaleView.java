package com.trackademic.app.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

import com.trackademic.app.R;
import com.trackademic.app.ui.UiUtils;

/** A bar from GWA 1.00 to 2.00 with the Summa, Magna and Cum laude zones and a marker at the student's GWA. */
public class HonorsScaleView extends View {
    private static final int[] ZONES = {0xFF0F5A36, 0xFF2A9460, 0xFF7FD6A5, 0xFFFFD1E0};
    private static final String[] LABELS = {"1.00", "1.25", "1.50", "1.75", "2.00+"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private double gwa;

    public HonorsScaleView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setGwa(double gwa) {
        this.gwa = gwa;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), UiUtils.dp(getContext(), 96));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Context c = getContext();
        float w = getWidth();
        float barTop = UiUtils.dp(c, 40), barH = UiUtils.dp(c, 16);

        // zones, clipped to a rounded bar
        Path clip = new Path();
        rect.set(0, barTop, w, barTop + barH);
        clip.addRoundRect(rect, barH / 2, barH / 2, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        for (int i = 0; i < 4; i++) {
            paint.setColor(ZONES[i]);
            canvas.drawRect(w * i / 4f, barTop, w * (i + 1) / 4f, barTop + barH, paint);
        }
        canvas.restore();

        // tick labels
        paint.setColor(UiUtils.color(c, R.color.muted));
        paint.setTextSize(UiUtils.dp(c, 12));
        for (int i = 0; i < LABELS.length; i++) {
            paint.setTextAlign(i == 0 ? Paint.Align.LEFT : i == LABELS.length - 1 ? Paint.Align.RIGHT : Paint.Align.CENTER);
            canvas.drawText(LABELS[i], w * i / 4f, barTop + barH + UiUtils.dp(c, 20), paint);
        }

        // marker
        if (gwa > 0) {
            double t = Math.max(0.02, Math.min(0.98, gwa - 1.0));
            float x = (float) (w * t);
            paint.setColor(UiUtils.color(c, R.color.brandPink));
            canvas.drawRect(x - UiUtils.dp(c, 1.5f), barTop - UiUtils.dp(c, 8), x + UiUtils.dp(c, 1.5f), barTop + barH, paint);
            String text = String.format(Locale.US, "%.3f", gwa);
            paint.setTextSize(UiUtils.dp(c, 12));
            paint.setFakeBoldText(true);
            float tw = paint.measureText(text), padX = UiUtils.dp(c, 8), padY = UiUtils.dp(c, 4);
            float left = Math.max(0, Math.min(w - tw - 2 * padX, x - tw / 2 - padX));
            rect.set(left, 0, left + tw + 2 * padX, UiUtils.dp(c, 26));
            canvas.drawRoundRect(rect, UiUtils.dp(c, 8), UiUtils.dp(c, 8), paint);
            paint.setColor(0xFFFFFFFF);
            paint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(text, left + padX, UiUtils.dp(c, 26) - padY - UiUtils.dp(c, 2), paint);
            paint.setFakeBoldText(false);
        }
    }
}
