package com.rimebreakout;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.rimebreakout.ui.Md3;

/** MD3 圆形图标按钮：容器层级 + 原生波纹 + 自绘齿轮。 */
public final class GearView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public GearView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        Md3.applyRipple(this);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = Math.min(w, h) * 0.5f;
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(isPressed() ? Md3.PRIMARY_CONTAINER : Md3.SURFACE_CONTAINER_HIGH);
        canvas.drawCircle(cx, cy, r - r * 0.05f, fill);
        stroke.setStrokeWidth(Math.max(1f, r * 0.045f));
        stroke.setColor(isPressed() ? Md3.PRIMARY : Md3.OUTLINE);
        canvas.drawCircle(cx, cy, r - r * 0.075f, stroke);

        fill.setColor(isPressed() ? Md3.ON_PRIMARY_CONTAINER : Md3.ON_SURFACE);
        float body = r * 0.37f;
        float toothLen = r * 0.21f;
        float toothW = r * 0.15f;
        for (int i = 0; i < 8; i++) {
            canvas.save();
            canvas.rotate(i * 45f, cx, cy);
            rect.set(cx - toothW * 0.5f, cy - body - toothLen, cx + toothW * 0.5f, cy - body + toothW * 0.4f);
            canvas.drawRoundRect(rect, toothW * 0.35f, toothW * 0.35f, fill);
            canvas.restore();
        }
        stroke.setColor(isPressed() ? Md3.ON_PRIMARY_CONTAINER : Md3.ON_SURFACE);
        stroke.setStrokeWidth(r * 0.155f);
        canvas.drawCircle(cx, cy, body * 0.84f, stroke);
        stroke.setStrokeWidth(r * 0.085f);
        canvas.drawCircle(cx, cy, body * 0.26f, stroke);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }
}
