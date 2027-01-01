package com.rimebreakout;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.rimebreakout.ui.Md3;
import com.rimebreakout.ui.Theme;

/** MD3 圆形图标按钮：圆角/圆形波纹背景（background）+ 自绘齿轮（onDraw 位于波纹之上，绝不被遮盖）。 */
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
        restyle();
    }

    /** 主题切换后按新令牌刷新按钮背景：M3 圆形 / Hyper 白圆角 / Comic 方框硬阴影。 */
    public void restyle() {
        Context c = getContext();
        if (Md3.STYLE == Theme.STYLE_COMIC) {
            setBackground(Md3.layeredBg(c, Md3.SURFACE_CONTAINER, Md3.RADIUS_CARD, 2, Md3.OUTLINE, 3,
                    Md3.CARD_SHADOW_COLOR));
            setPadding(0, 0, Md3.dp(c, 3), Md3.dp(c, 3));
        } else if (Md3.STYLE == Theme.STYLE_HYPER) {
            setBackground(Md3.layeredBg(c, 0xFFFFFFFF, 10, 1, Md3.OUTLINE_VARIANT, 0, 0));
            setPadding(0, 0, 0, 0);
        } else {
            Md3.applyCircleRipple(this, Md3.SURFACE_CONTAINER_HIGH, 0, 0f);
            setPadding(0, 0, 0, 0);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;
        float sh = Md3.STYLE == Theme.STYLE_COMIC ? Md3.dp(getContext(), 3) : 0;
        float cx = (w - sh) * 0.5f;
        float cy = (h - sh) * 0.5f;
        float r = Math.min(w - sh, h - sh) * 0.5f;
        fill.setStyle(Paint.Style.FILL);

        int iconColor = isPressed() ? Md3.PRIMARY
                : (Md3.STYLE == Theme.STYLE_COMIC ? Md3.ON_SURFACE : Md3.ON_SURFACE_VARIANT);
        fill.setColor(iconColor);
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
        stroke.setColor(iconColor);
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
