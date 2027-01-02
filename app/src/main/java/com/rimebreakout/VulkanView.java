package com.rimebreakout;

import android.content.Context;
import android.os.Build;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public final class VulkanView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private final GameSession session;
    private final Runnable onFatal;
    private final float[] scene = new float[GameSession.SCENE_FLOATS];
    private final float[] lines = new float[8192];
    private volatile Thread thread;
    private volatile boolean running = false;
    private volatile int width = 0;
    private volatile int height = 0;

    public VulkanView(Context context, GameSession session, Runnable onFatal) {
        super(context);
        this.session = session;
        this.onFatal = onFatal;
        getHolder().addCallback(this);
        setFocusable(true);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        width = holder.getSurfaceFrame().width();
        height = holder.getSurfaceFrame().height();
        applyFrameRate();
        startLoop();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        width = w;
        height = h;
        applyFrameRate();
    }

    void applyFrameRate() {
        if (Build.VERSION.SDK_INT < 30) return;
        try {
            Surface s = getHolder().getSurface();
            if (s != null && s.isValid()) {
                float rate = session.fpsLimit <= 0 ? 120f : Math.max(60f, (float) session.fpsLimit);
                s.setFrameRate(rate, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        stopLoop();
    }

    public void onPause() {
        stopLoop();
    }

    public void onResume() {
        startLoop();
    }

    private synchronized void startLoop() {
        if (running) return;
        Surface s = getHolder().getSurface();
        if (s == null || !s.isValid()) return;
        running = true;
        thread = new Thread(this, "rime-vulkan");
        thread.start();
    }

    private synchronized void stopLoop() {
        running = false;
        Thread t = thread;
        thread = null;
        if (t != null && t != Thread.currentThread()) {
            try {
                t.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void run() {
        Surface surface = getHolder().getSurface();
        if (surface == null || !surface.isValid()) {
            postFatal();
            return;
        }
        long handle = 0;
        int samplesState = -1;
        long last = 0;
        int fail = 0;
        float glowState = Float.NaN;
        while (running && Thread.currentThread() == thread) {
            long waitNs = session.frameWaitNanos();
            if (waitNs > 1_500_000L) {
                long sleepNs = waitNs - 1_500_000L;
                try {
                    Thread.sleep(sleepNs / 1_000_000L, (int) (sleepNs % 1_000_000L));
                } catch (InterruptedException e) {
                    break;
                }
                continue;
            }
            if (waitNs > 0L) {
                long deadline = System.nanoTime() + waitNs;
                while (System.nanoTime() < deadline) {
                    Thread.yield();
                }
                continue;
            }
            if (!session.takeFrameSlot()) continue;
            int wantSamples = session.antialias ? GameCore.clampAaSamples(session.aaSamples) : 1;
            if (wantSamples != samplesState) {
                if (handle != 0) VulkanNative.destroy(handle);
                handle = VulkanNative.create(surface, wantSamples);
                if (handle == 0) {
                    postFatal();
                    return;
                }
                samplesState = wantSamples;
                glowState = Float.NaN;
            }
            long now = System.nanoTime();
            float dt = last == 0 ? 1f / 60f : (now - last) / 1e9f;
            last = now;
            if (dt < 0.001f) dt = 0.001f;
            if (dt > 0.05f) dt = 0.05f;
            session.tick(dt);
            session.packScene(scene);
            float wantGlow = session.lighting ? GameCore.clampGlow(session.glow) : 0f;
            if (Float.compare(wantGlow, glowState) != 0) {
                glowState = wantGlow;
                VulkanNative.setLighting(handle, wantGlow);
            }
            int w = width;
            int h = height;
            if (w <= 0 || h <= 0) {
                try {
                    Thread.sleep(4);
                } catch (InterruptedException e) {
                    break;
                }
                continue;
            }
            int lineCount = session.debugLines(lines);
            int rc = VulkanNative.render(handle, scene, lines, lineCount, w, h);
            if (rc != 0) {
                fail++;
                if (fail >= 3) break;
            } else {
                fail = 0;
            }
        }
        if (handle != 0) VulkanNative.destroy(handle);
        if (fail >= 3) {
            postFatal();
        }
    }

    private void postFatal() {
        post(new Runnable() {
            @Override
            public void run() {
                onFatal.run();
            }
        });
    }
}
