package com.trackademic.app.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.trackademic.app.R;

/**
 * A small line chart of the GWA of each term. A lower GWA is better, so the axis is flipped:
 * the line goes UP when the student improves.
 */
public class TrendChartView extends View {
    private final List<String> labels = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();

    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valueText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotCore = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int pink, green, cardColor;

    public TrendChartView(Context context) { this(context, null); }

    public TrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        pink = ContextCompat.getColor(context, R.color.pinkText);
        green = ContextCompat.getColor(context, R.color.fixedBrandGreen);
        cardColor = ContextCompat.getColor(context, R.color.card);
        int muted = ContextCompat.getColor(context, R.color.muted);
        int ink = ContextCompat.getColor(context, R.color.ink);

        grid.setColor(ContextCompat.getColor(context, R.color.mint));
        grid.setStrokeWidth(dp(1.5f));
        axisText.setColor(muted);
        axisText.setTextSize(sp(11));
        valueText.setColor(ink);
        valueText.setTextSize(sp(11));
        valueText.setTypeface(Typeface.DEFAULT_BOLD);
        valueText.setTextAlign(Paint.Align.CENTER);
        line.setColor(pink);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(3));
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        fill.setColor(pink);
        fill.setAlpha(28);
        dotRing.setStyle(Paint.Style.FILL);
        dotCore.setStyle(Paint.Style.FILL);
    }

    /** One label and one GWA per term, in school order. */
    public void setData(List<String> termLabels, List<Double> gwas) {
        labels.clear();
        values.clear();
        labels.addAll(termLabels);
        values.addAll(gwas);
        setContentDescription(describe());
        invalidate();
    }

    private String describe() {
        StringBuilder sb = new StringBuilder("GWA by term: ");
        for (int i = 0; i < values.size(); i++) {
            sb.append(labels.get(i)).append(' ').append(String.format(Locale.US, "%.2f", values.get(i)));
            if (i < values.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = values.size();
        if (n == 0) return;

        float left = dp(42), right = getWidth() - dp(16);
        float top = dp(26), bottom = getHeight() - dp(30);
        float plotW = right - left, plotH = bottom - top;

        // the axis only spans the range of the data, rounded to quarter points
        double min = Double.MAX_VALUE, max = 0;
        for (double v : values) { min = Math.min(min, v); max = Math.max(max, v); }
        double axisTop = Math.max(1.0, Math.floor((min - 0.1) * 4) / 4);
        double axisBottom = Math.min(5.0, Math.ceil((max + 0.1) * 4) / 4);
        if (axisBottom - axisTop < 0.5) axisBottom = Math.min(5.0, axisTop + 0.5);
        if (axisBottom - axisTop < 0.5) axisTop = axisBottom - 0.5;

        // grid lines and axis numbers: best (lowest) GWA on top
        axisText.setTextAlign(Paint.Align.LEFT);
        int ticks = 4;
        for (int i = 0; i < ticks; i++) {
            float y = top + plotH * i / (ticks - 1);
            double v = axisTop + (axisBottom - axisTop) * i / (ticks - 1);
            canvas.drawLine(left, y, right, y, grid);
            canvas.drawText(String.format(Locale.US, "%.2f", v), dp(2), y + dp(4), axisText);
        }

        // points
        float inset = dp(14);
        float[] xs = new float[n], ys = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = n == 1 ? (left + right) / 2 : left + inset + (plotW - 2 * inset) * i / (n - 1);
            ys[i] = (float) (top + plotH * (values.get(i) - axisTop) / (axisBottom - axisTop));
        }

        if (n > 1) {
            Path path = new Path();
            path.moveTo(xs[0], ys[0]);
            for (int i = 1; i < n; i++) path.lineTo(xs[i], ys[i]);
            Path area = new Path(path);
            area.lineTo(xs[n - 1], bottom);
            area.lineTo(xs[0], bottom);
            area.close();
            canvas.drawPath(area, fill);
            canvas.drawPath(path, line);
        }

        axisText.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < n; i++) {
            boolean last = i == n - 1;
            dotRing.setColor(last ? green : pink);
            canvas.drawCircle(xs[i], ys[i], dp(last ? 8 : 7), dotRing);
            dotCore.setColor(last ? green : cardColor);
            canvas.drawCircle(xs[i], ys[i], dp(last ? 4.5f : 3.5f), dotCore);
            if (n <= 7 || last) {
                canvas.drawText(String.format(Locale.US, "%.2f", values.get(i)), xs[i], ys[i] - dp(12), valueText);
            }
            canvas.drawText(labels.get(i), xs[i], getHeight() - dp(8), axisText);
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}