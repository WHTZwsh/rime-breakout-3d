package com.rimebreakout.ui;

import android.view.View;

public final class UiInterpolator {
    private static boolean enabled = true;
    private static long lastFrameNanos = 0L;
    private static float frameDtSec = 1f / 60f;
    private static final float MIN_DT = 1f / 240f;
    private static final float MAX_DT = 0.1f;

    private UiInterpolator() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean on) {
        if (enabled == on) return;
        enabled = on;
        lastFrameNanos = 0L;
        frameDtSec = 1f / 60f;
    }

    public static void onFrame(long frameTimeNanos) {
        if (!enabled) return;
        if (lastFrameNanos > 0L) {
            float dt = (float) ((frameTimeNanos - lastFrameNanos) / 1e9);
            frameDtSec = dt < MIN_DT ? MIN_DT : (dt > MAX_DT ? MAX_DT : dt);
        } else {
            frameDtSec = 1f / 60f;
        }
        lastFrameNanos = frameTimeNanos;
    }

    public static float smooth(float current, float target, float tauSec) {
        if (!enabled || Float.isNaN(current)) return target;
        float tau = tauSec < 0.004f ? 0.004f : tauSec;
        float k = 1f - (float) Math.exp(-frameDtSec / tau);
        return current + (target - current) * Math.min(1f, Math.max(0f, k));
    }

    public static float blend(float from, float to, float t) {
        float u = Math.min(1f, Math.max(0f, t));
        u = u * u * (3f - 2f * u);
        return from + (to - from) * u;
    }

    public static void postCoalesced(View anchor, Runnable task) {
        if (anchor == null) {
            task.run();
            return;
        }
        anchor.removeCallbacks(task);
        anchor.postOnAnimation(task);
    }

    public static float displayFrameSec(View anchor) {
        if (anchor != null) {
            try {
                float rate = anchor.getDisplay().getRefreshRate();
                if (rate >= 30f && rate <= 240f) return 1f / rate;
            } catch (Throwable ignored) {
            }
        }
        return 1f / 60f;
    }
}
