package com.trackademic.app.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;
import java.util.Locale;

import com.trackademic.app.R;
import com.trackademic.app.logic.HonorsPolicy;
import com.trackademic.app.ui.UiUtils;

/** A bar from GWA 1.00 to just past the last honors level, with a zone for each level and a marker at the student's GWA. */
public class HonorsScaleView extends View {
    private static final int[] ZONES = {0xFF0F5A36, 0xFF2A9460, 0xFF7FD6A5, 0xFFA9E3C2, 0xFFCDEFDB};
    private static final int NO_HONORS = 0xFFFFD1E0;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private List<HonorsPolicy.Level> levels = HonorsPolicy.defaults().getLevels();
    private double gwa;

    public HonorsScaleView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    /** Sets the school's levels (best first) and the student's GWA, then redraws. */
    public void setScale(List<HonorsPolicy.Level> levels, double gwa) {
        this.levels = levels;
        this.gwa = gwa;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), UiUtils.dp(getContext(), 96));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (levels == null || levels.isEmpty()) return;
        Context c = getContext();
        float w = getWidth();
        float barTop = UiUtils.dp(c, 40), barH = UiUtils.dp(c, 16);
        double scaleMax = Math.max(2.0, levels.get(levels.size() - 1).getMaxGwa() + 0.25);

        // zones, clipped to a rounded bar
        Path clip = new Path();
        rect.set(0, barTop, w, barTop + barH);
        clip.addRoundRect(rect, barH / 2, barH / 2, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        double prev = 1.0;
        for (int i = 0; i < levels.size(); i++) {
            double limit = Math.max(prev, levels.get(i).getMaxGwa());
            paint.setColor(ZONES[Math.min(i, ZONES.length - 1)]);
            canvas.drawRect(x(prev, scaleMax, w), barTop, x(limit, scaleMax, w), barTop + barH, paint);
            prev = limit;
        }
        paint.setColor(NO_HONORS);
        canvas.drawRect(x(prev, scaleMax, w), barTop, w, barTop + barH, paint);
        canvas.restore();

        // tick labels: the start, the limit of each level, and the end
        paint.setColor(UiUtils.color(c, R.color.muted));
        paint.setTextSize(UiUtils.dp(c, 12));
        int n = levels.size() + 2;
        for (int i = 0; i < n; i++) {
            double v = i == 0 ? 1.0 : i == n - 1 ? scaleMax : levels.get(i - 1).getMaxGwa();
            String label = String.format(Locale.US, i == n - 1 ? "%.2f+" : "%.2f", v);
            paint.setTextAlign(i == 0 ? Paint.Align.LEFT : i == n - 1 ? Paint.Align.RIGHT : Paint.Align.CENTER);
            canvas.drawText(label, x(v, scaleMax, w), barTop + barH + UiUtils.dp(c, 20), paint);
        }

        // marker
        if (gwa > 0) {
            double t = Math.max(0.02, Math.min(0.98, (gwa - 1.0) / (scaleMax - 1.0)));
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

    /** Position of a GWA value along the bar. */
    private static float x(double value, double scaleMax, float width) {
        double t = (value - 1.0) / (scaleMax - 1.0);
        return (float) (width * Math.max(0, Math.min(1, t)));
    }
}