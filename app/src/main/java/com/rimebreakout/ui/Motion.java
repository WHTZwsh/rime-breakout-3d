package com.rimebreakout.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 灵动视效引擎：由「设置 → 外观与显示 → 灵动视效」控制。
 * 开启后为按压、面板入场、对话框弹出、HUD 更新与开关切换提供弹性动效；
 * 关闭后立刻取消全部动画并恢复干净静态状态，不影响任何点击与触摸分发。
 */
public final class Motion {
    private static boolean enabled = false;
    private static final Map<View, ValueAnimator> ACTIVE = new HashMap<>();

    private Motion() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean on) {
        enabled = on;
        if (!on) cancelAll();
    }

    /** 绑定弹性按压反馈；始终返回 false，不拦截原有点击 / 触摸分发。 */
    public static void attachPress(final View v) {
        attachPress(v, 0.94f);
    }

    public static void attachPress(final View v, final float pressedScale) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                if (!enabled) return false;
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    springScale(v, pressedScale, 170f, 190L);
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    springScale(v, 1f, 1.4f, 320L);
                }
                return false;
            }
        });
    }

    /** 弹性缩放（带轻微回弹）；onAnimationEnd 强制写回最终值，避免动画中断残留。 */
    public static void springScale(View v, float target, float overshoot, long duration) {
        if (!enabled) {
            settle(v);
            return;
        }
        final float from = v.getScaleX();
        final float to = target;
        animate(v, 1f, 1f, from, to, 0f, 0f, duration, 0L, overshoot, false);
    }

    /** 分区 / 卡片交错入场：淡入 + 上浮 + 轻微放大回弹。 */
    public static void enter(View v, int order) {
        if (!enabled) {
            settle(v);
            return;
        }
        float dy = v.getResources().getDisplayMetrics().density * 12f;
        animate(v, 0f, 1f, 0.96f, 1f, dy, 0f, 300L, Math.min(order, 10) * 24L, 1.15f, true);
    }

    /** 对话框弹性弹出。 */
    public static void revealDialog(View shell) {
        if (shell == null) return;
        if (!enabled) {
            settle(shell);
            return;
        }
        float dy = shell.getResources().getDisplayMetrics().density * 14f;
        animate(shell, 0f, 1f, 0.93f, 1f, dy, 0f, 340L, 0L, 1.35f, true);
    }

    /** HUD 数值变化时的短暂弹性脉冲。 */
    public static void pulse(View v, float peak) {
        if (!enabled || v == null) return;
        ValueAnimator old = ACTIVE.remove(v);
        if (old != null) old.cancel();
        ValueAnimator a = ValueAnimator.ofFloat(1f, peak, 1f);
        a.setDuration(300L);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator anim) {
                float s = (Float) anim.getAnimatedValue();
                v.setScaleX(s);
                v.setScaleY(s);
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator anim) {
                v.setScaleX(1f);
                v.setScaleY(1f);
                ACTIVE.remove(v);
            }

            @Override
            public void onAnimationCancel(Animator anim) {
                ACTIVE.remove(v);
            }
        });
        ACTIVE.put(v, a);
        try {
            a.start();
        } catch (RuntimeException ignored) {
            settle(v);
        }
    }

    /** 设置项开关由关到开时的即时光反馈（脉冲后回到 1.0，不残留缩放）。 */
    public static void celebrate(View v) {
        pulse(v, 1.14f);
    }

    /** 取消指定视图动画并恢复静态。 */
    public static void settle(View v) {
        if (v == null) return;
        ValueAnimator old = ACTIVE.remove(v);
        if (old != null) old.cancel();
        v.setAlpha(1f);
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.setTranslationX(0f);
        v.setTranslationY(0f);
    }

    /** 取消全部动画并恢复所有视图静态（关闭开关 / 对话框销毁时调用）。 */
    public static void cancelAll() {
        List<Map.Entry<View, ValueAnimator>> snapshot = new ArrayList<>(ACTIVE.entrySet());
        ACTIVE.clear();
        for (Map.Entry<View, ValueAnimator> e : snapshot) {
            e.getValue().cancel();
            View v = e.getKey();
            v.setAlpha(1f);
            v.setScaleX(1f);
            v.setScaleY(1f);
            v.setTranslationX(0f);
            v.setTranslationY(0f);
        }
    }

    private static void animate(View v, float alphaFrom, float alphaTo, float scaleFrom, float scaleTo,
                                float tyFrom, float tyTo, long duration, long delay, float overshoot,
                                boolean alphaFade) {
        ValueAnimator old = ACTIVE.remove(v);
        if (old != null) old.cancel();
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(duration);
        a.setStartDelay(delay);
        a.setInterpolator(new OvershootInterpolator(overshoot));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator anim) {
                float t = (Float) anim.getAnimatedValue();
                float clamped = Math.max(0f, Math.min(1f, t));
                if (alphaFade) v.setAlpha(alphaFrom + (alphaTo - alphaFrom) * clamped);
                float s = scaleFrom + (scaleTo - scaleFrom) * t;
                v.setScaleX(s);
                v.setScaleY(s);
                v.setTranslationY(tyFrom + (tyTo - tyFrom) * t);
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator anim) {
                settleFinal(v, alphaTo, scaleTo, tyTo);
                ACTIVE.remove(v);
            }

            @Override
            public void onAnimationCancel(Animator anim) {
                ACTIVE.remove(v);
            }
        });
        ACTIVE.put(v, a);
        try {
            a.start();
        } catch (RuntimeException ignored) {
            settleFinal(v, alphaTo, scaleTo, tyTo);
            ACTIVE.remove(v);
        }
    }

    private static void settleFinal(View v, float alpha, float scale, float ty) {
        v.setAlpha(alpha);
        v.setScaleX(scale);
        v.setScaleY(scale);
        v.setTranslationY(ty);
    }
}
