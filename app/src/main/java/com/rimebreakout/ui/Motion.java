package com.rimebreakout.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 灵动视效引擎：由「设置 → 外观与显示 → 灵动视效」控制。
 *
 * 设计约束（针对真机稳定性）：
 * - 不占用 View.setOnTouchListener，按压回调由各控件 dispatchTouchEvent 主动调用 {@link #onTouch}，
 *   因此不会覆盖控件或外部业务已有的触摸监听。
 * - 所有动画属性严格限幅，取消 / 结束时强制归位，杜绝 alpha=0、缩放卡住或位移残留。
 * - 只对已附加到窗口的视图播放动画；视图 detach 时自动取消并归位，避免视图树泄漏。
 * - 切换主题 / 强调色重建设置内容时只做轻量无延迟过渡，不重播整页交错入场。
 */
public final class Motion {
    private static boolean enabled = false;
    private static final Map<View, ValueAnimator> ACTIVE = new HashMap<>();
    private static final Map<View, Long> LAST_PULSE = new HashMap<>();
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<View, Boolean>());

    private Motion() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean on) {
        if (enabled == on) return;
        enabled = on;
        if (!on) cancelAll();
    }

    /** 由控件在 dispatchTouchEvent 中调用；不消费事件，仅提供弹性按压反馈。 */
    public static void onTouch(View v, MotionEvent e) {
        if (v == null || e == null) return;
        if (!enabled) {
            if (isAnimating(v)) settle(v);
            return;
        }
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            springScale(v, 0.93f, 0.92f, 150L);
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            springScale(v, 1f, 1.18f, 260L);
        }
    }

    /** 弹性缩放；onAnimationEnd / onAnimationCancel 均写回精确终值。 */
    public static void springScale(View v, float target, float overshoot, long duration) {
        if (!enabled || v == null) {
            settle(v);
            return;
        }
        animate(v, 1f, 1f, clampScale(v.getScaleX()), clampScale(target), 0f, 0f,
                duration, 0L, overshoot, false);
    }

    /** 对话框首次打开时交错入场：短延迟、温和淡入上浮，不遮挡交互。 */
    public static void enter(View v, int order) {
        if (!enabled || v == null) {
            settle(v);
            return;
        }
        float dy = v.getResources().getDisplayMetrics().density * 8f;
        long delay = Math.min(order, 6) * 16L;
        animate(v, 0.35f, 1f, 0.98f, 1f, dy, 0f, 220L, delay, 0.4f, true);
    }

    /** 主题 / 强调色切换后的轻量过渡：无延迟、高起始不透明度，避免闪白。 */
    public static void enterSubtle(View v) {
        if (!enabled || v == null) {
            settle(v);
            return;
        }
        animate(v, 0.82f, 1f, 0.99f, 1f, 0f, 0f, 160L, 0L, 0f, true);
    }

    /** 对话框弹性弹出；post 到下一帧，确保窗口已完成布局。 */
    public static void revealDialog(final View shell) {
        if (shell == null) return;
        if (!enabled) {
            settle(shell);
            return;
        }
        final float dy = shell.getResources().getDisplayMetrics().density * 10f;
        shell.post(new Runnable() {
            @Override
            public void run() {
                if (shell.getParent() == null) return;
                animate(shell, 0.45f, 1f, 0.96f, 1f, dy, 0f, 240L, 0L, 0.45f, true);
            }
        });
    }

    /** HUD 数值变化时的短暂弹性脉冲（带节流，避免高频得分导致持续抖动）。 */
    public static void pulse(View v, float peak) {
        if (!enabled || v == null) return;
        Long last = LAST_PULSE.get(v);
        long now = android.os.SystemClock.uptimeMillis();
        if (last != null && now - last < 240L) return;
        LAST_PULSE.put(v, now);

        ValueAnimator old = ACTIVE.remove(v);
        if (old != null) old.cancel();
        final float p = Math.max(1f, Math.min(1.14f, peak));
        ValueAnimator a = ValueAnimator.ofFloat(1f, p, 1f);
        a.setDuration(260L);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator anim) {
                float s = clampScale((Float) anim.getAnimatedValue());
                v.setScaleX(s);
                v.setScaleY(s);
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator anim) {
                settle(v);
            }

            @Override
            public void onAnimationCancel(Animator anim) {
                ACTIVE.remove(v);
                v.setScaleX(1f);
                v.setScaleY(1f);
            }
        });
        ACTIVE.put(v, a);
        watchDetach(v);
        try {
            a.start();
        } catch (RuntimeException ignored) {
            settle(v);
        }
    }

    /** 设置项开关由关到开时的即时光反馈。 */
    public static void celebrate(View v) {
        pulse(v, 1.08f);
    }

    public static boolean isAnimating(View v) {
        return v != null && ACTIVE.containsKey(v);
    }

    /** 取消指定视图动画并恢复静态。 */
    public static void settle(View v) {
        if (v == null) return;
        ValueAnimator old = ACTIVE.remove(v);
        if (old != null) old.cancel();
        LAST_PULSE.remove(v);
        v.setAlpha(1f);
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.setTranslationX(0f);
        v.setTranslationY(0f);
    }

    /** 取消整棵视图树的动画并归位（对话框重建 / 销毁前调用）。 */
    public static void settleTree(View root) {
        if (root == null) return;
        settle(root);
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                settleTree(g.getChildAt(i));
            }
        }
    }

    /** 取消全部动画并恢复所有视图静态（关闭灵动视效 / 对话框销毁时调用）。 */
    public static void cancelAll() {
        List<Map.Entry<View, ValueAnimator>> snapshot = new ArrayList<>(ACTIVE.entrySet());
        ACTIVE.clear();
        LAST_PULSE.clear();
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

    private static float clampScale(float s) {
        if (Float.isNaN(s) || Float.isInfinite(s)) return 1f;
        return Math.max(0.6f, Math.min(1.25f, s));
    }

    private static void watchDetach(final View v) {
        if (!WATCHED.add(v)) return;
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                settle(view);
                WATCHED.remove(view);
                view.removeOnAttachStateChangeListener(this);
            }
        });
    }

    private static void animate(View v, float alphaFrom, float alphaTo, float scaleFrom, float scaleTo,
                                float tyFrom, float tyTo, long duration, long delay, float overshoot,
                                boolean alphaFade) {
        ValueAnimator old = ACTIVE.remove(v);
        if (old != null) old.cancel();
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(duration);
        a.setStartDelay(delay);
        a.setInterpolator(overshoot > 0f ? new OvershootInterpolator(overshoot) : new DecelerateInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator anim) {
                float raw = (Float) anim.getAnimatedValue();
                float t = Math.max(0f, Math.min(1f, raw));
                if (alphaFade) v.setAlpha(Math.max(0f, Math.min(1f, alphaFrom + (alphaTo - alphaFrom) * t)));
                float s = clampScale(scaleFrom + (scaleTo - scaleFrom) * raw);
                v.setScaleX(s);
                v.setScaleY(s);
                float ty = tyFrom + (tyTo - tyFrom) * raw;
                v.setTranslationY(Float.isNaN(ty) ? 0f : Math.max(-24f, Math.min(24f, ty)));
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator anim) {
                settleFinal(v, alphaTo, scaleTo, tyTo);
                ACTIVE.remove(v);
                LAST_PULSE.remove(v);
            }

            @Override
            public void onAnimationCancel(Animator anim) {
                ACTIVE.remove(v);
                v.setAlpha(1f);
                v.setScaleX(1f);
                v.setScaleY(1f);
                v.setTranslationY(0f);
            }
        });
        ACTIVE.put(v, a);
        watchDetach(v);
        try {
            a.start();
        } catch (RuntimeException ignored) {
            settleFinal(v, alphaTo, scaleTo, tyTo);
            ACTIVE.remove(v);
        }
    }

    private static void settleFinal(View v, float alpha, float scale, float ty) {
        v.setAlpha(Math.max(0f, Math.min(1f, alpha)));
        v.setScaleX(clampScale(scale));
        v.setScaleY(clampScale(scale));
        v.setTranslationY(ty);
    }
}
