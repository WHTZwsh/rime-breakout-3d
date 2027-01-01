package com.rimebreakout;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

import com.rimebreakout.ui.Md3;
import com.rimebreakout.ui.Motion;
import com.rimebreakout.ui.Theme;

/**
 * 右上角设置入口：纯三横杠（汉堡菜单），无任何背景形状、无边框、无圆形底。
 * 三条横线使用与 HUD 一致的高对比浅色令牌并带轻投影；按下时略微提亮而非变暗，
 * 保证在深色 3D 场景上任何状态都清晰可读。灵动视效开启时带收拢与弹性按压。
 */
public final class MenuView extends View {
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator foldAnimator;
    private float fold = 0f;

    public MenuView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        bar.setStrokeCap(Paint.Cap.ROUND);
        restyle();
    }

    /** 主题切换后按新令牌刷新三横杠颜色与粗细；永远不设置背景。 */
    public void restyle() {
        setBackground(null);
        float density = getResources().getDisplayMetrics().density;
        float stroke = (Md3.STYLE == Theme.STYLE_COMIC ? 3.0f : 2.4f) * density;
        bar.setStrokeWidth(stroke);
        bar.setShadowLayer(2f * density, 0f, 1f * density, 0x99000000);
        if (!Motion.enabled()) resetFold();
        invalidate();
    }

    private int barColor() {
        return isPressed() ? Theme.mix(Md3.HUD_LABEL_BG, 0xFFFFFFFF, 0.35f) : Md3.HUD_LABEL_BG;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;
        float density = getResources().getDisplayMetrics().density;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float baseHalf = (Md3.STYLE == Theme.STYLE_COMIC ? 12.5f : 11.5f) * density;
        float gap = (Md3.STYLE == Theme.STYLE_COMIC ? 7.0f : 6.5f) * density;
        bar.setColor(barColor());

        float f = Math.max(0f, Math.min(1f, fold));
        float topGap = gap * (1f - 0.22f * f);
        float half = baseHalf * (1f - 0.10f * f);
        canvas.drawLine(cx - half, cy - topGap, cx + half, cy - topGap, bar);
        canvas.drawLine(cx - baseHalf, cy, cx + baseHalf, cy, bar);
        canvas.drawLine(cx - half, cy + topGap, cx + half, cy + topGap, bar);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        Motion.onTouch(this, event);
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int a = event.getActionMasked();
        if (Motion.enabled()) {
            if (a == MotionEvent.ACTION_DOWN) foldTo(1f, 160L);
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) foldTo(0f, 260L);
        } else {
            resetFold();
        }
        return super.onTouchEvent(event);
    }

    private void resetFold() {
        if (foldAnimator != null) {
            foldAnimator.cancel();
            foldAnimator = null;
        }
        if (fold != 0f) {
            fold = 0f;
            invalidate();
        }
    }

    private void foldTo(float target, long duration) {
        if (foldAnimator != null) foldAnimator.cancel();
        ValueAnimator anim = ValueAnimator.ofFloat(Math.max(0f, Math.min(1f, fold)), target);
        anim.setDuration(duration);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                fold = Math.max(0f, Math.min(1f, (Float) a.getAnimatedValue()));
                invalidate();
            }
        });
        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                fold = target;
                invalidate();
            }

            @Override
            public void onAnimationCancel(Animator a) {
                fold = 0f;
                invalidate();
            }
        });
        foldAnimator = anim;
        try {
            anim.start();
        } catch (RuntimeException ignored) {
            fold = target;
            invalidate();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        resetFold();
        Motion.settle(this);
        super.onDetachedFromWindow();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    /** 按当前主题把菜单按钮挂到右上角（48dp 触摸热区，无可见背景）。 */
    public static FrameLayout.LayoutParams topEndLayout(Context c) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                Md3.dp(c, 48), Md3.dp(c, 48), Gravity.TOP | Gravity.END);
        lp.topMargin = Md3.dp(c, 12);
        lp.rightMargin = Md3.dp(c, 16);
        return lp;
    }
}
