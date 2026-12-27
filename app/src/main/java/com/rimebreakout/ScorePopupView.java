package com.rimebreakout;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** 积分跳字专用绘制 View：圆润打包字体 + 独立双 Paint 描边，设置内预览共用。 */
public final class ScorePopupView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String label = "+0";
    private boolean crit = false;
    private float textSizePx = 60f;
    private float strokePx = 8f;
    private int strokeColor = 0xFF0B1424;
    private Typeface tf;
    private String lastKey = "";

    public ScorePopupView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        fill.setStyle(Paint.Style.FILL);
        fill.setAntiAlias(true);
        fill.setTextAlign(Paint.Align.CENTER);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setAntiAlias(true);
        stroke.setTextAlign(Paint.Align.CENTER);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setStrokeCap(Paint.Cap.ROUND);
    }

    public void style(String text, boolean isCrit, Typeface typeface, float textSizePx, float strokePx, int strokeColor) {
        String key = text + "|" + isCrit + "|" + System.identityHashCode(typeface) + "|" + textSizePx + "|" + strokePx + "|" + strokeColor;
        boolean sizeChanged = !key.equals(lastKey);
        lastKey = key;
        this.label = text;
        this.crit = isCrit;
        this.tf = typeface;
        this.textSizePx = textSizePx;
        this.strokePx = strokePx;
        this.strokeColor = strokeColor;
        if (tf != null) {
            fill.setTypeface(tf);
            stroke.setTypeface(tf);
        }
        fill.setTextSize(textSizePx);
        stroke.setTextSize(textSizePx);
        stroke.setStrokeWidth(strokePx);
        fill.setColor(isCrit ? 0xFFFFD166 : 0xFFFFF6D6);
        stroke.setColor(strokeColor);
        if (sizeChanged) {
            // 同步测量，避免调用方同帧读到旧尺寸导致定位偏移
            measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
            requestLayout();
            invalidate();
        }
    }

    public boolean isCritLabel() {
        return crit;
    }

    public String label() {
        return label;
    }

    public float textCenterY() {
        Paint.FontMetrics fm = fill.getFontMetrics();
        return (getHeight() - fm.ascent - fm.descent) * 0.5f;
    }

    public float textHalfWidth() {
        float w = fill.measureText(label) + strokePx;
        return w * 0.5f;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float w = fill.measureText(label) + strokePx * 2.5f + 8f;
        Paint.FontMetrics fm = fill.getFontMetrics();
        float h = (fm.descent - fm.ascent) + strokePx * 2f + 8f;
        setMeasuredDimension((int) Math.ceil(w), (int) Math.ceil(h));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() * 0.5f;
        Paint.FontMetrics fm = fill.getFontMetrics();
        float baseline = (getHeight() - fm.ascent - fm.descent) * 0.5f;
        if (strokePx > 0.05f) {
            canvas.drawText(label, cx, baseline, stroke);
        }
        canvas.drawText(label, cx, baseline, fill);
    }
}
