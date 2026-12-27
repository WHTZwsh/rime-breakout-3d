package com.rimebreakout;

import java.util.ArrayList;
import java.util.List;

/**
 * Java 薄门面：核心更新、挡板残影、粒子系统与场景基础打包均在 Rust（librime_game.so）中执行。
 * 模组场景合成（ModRuntime.renderScene）与 MD3 UI 回调保留 Java 接口，行为与原版一致。
 */
public final class GameSession {
    static {
        System.loadLibrary("rime_game");
    }

    public interface HudSink {
        void postHud(String hud, String status);

        default void postHud(String hud, String status, String side) {
            postHud(hud, status);
        }
    }

    public static final int MAX_BRICKS = 64;
    public static final int MAX_PARTICLES = 256;
    public static final int SCENE_BRICKS_OFF = 16;
    public static final int SCENE_BRICK_STRIDE = 7;
    public static final int SCENE_PARTICLES_OFF = 16 + MAX_BRICKS * SCENE_BRICK_STRIDE;
    public static final int SCENE_FLOATS = com.rimebreakout.mod.Scene.FLOATS;

    public static final class Particle {
        public float x;
        public float y;
        public float z;
        public float vx;
        public float vy;
        public float vz;
        public float size;
        public float life;
        public float maxLife;
        public float r;
        public float g;
        public float b;
    }

    public static final class PopupView {
        public int id;
        public float x;
        public float y;
        public float z;
        public int amount;
        public boolean crit;
        public float age;
        public float life;
    }

    public final GameCore core;
    public final List<Particle> particles = new ArrayList<>();
    private final HudSink sink;
    private final long sessionPtr;
    public volatile boolean lighting = true;
    public volatile boolean paddleTrail = true;
    public volatile boolean paused = false;
    public volatile com.rimebreakout.mod.ModRuntime mods;
    public volatile int modGeneration = 0;

    private final float[] pBuf = new float[MAX_PARTICLES * 12];
    private final List<PopupView> popupPool = new ArrayList<>();
    private final String[] hudTmp = new String[3];

    public GameSession(HudSink sink) {
        this.sink = sink;
        this.sessionPtr = nativeSessionCreate();
        this.core = new GameCore(nativeSessionCore(sessionPtr), false);
        nativeSessionSetLighting(sessionPtr, lighting);
        nativeSessionSetPaddleTrail(sessionPtr, paddleTrail);
    }

    public void attachMods(com.rimebreakout.mod.ModRuntime rt) {
        if (rt != null) {
            rt.bind(this);
        }
        this.mods = rt;
        core.attachMods(rt);
        nativeSessionInvalidateHud(sessionPtr);
        modGeneration++;
    }

    public void onModsChanged() {
        core.refreshHooks();
        modGeneration++;
        nativeSessionInvalidateHud(sessionPtr);
    }

    public void onTouch(float x, int width, boolean down) {
        nativeSessionOnTouch(sessionPtr, x, width, down);
    }

    public void setPaused(boolean value) {
        paused = value;
        nativeSessionSetPaused(sessionPtr, value);
    }

    public void setLanguage(int value) {
        nativeSessionSetLanguage(sessionPtr, value);
        core.syncFromNative();
    }

    public void setSensitivity(float value) {
        nativeSessionSetSensitivity(sessionPtr, value);
        core.setSensitivity(value);
    }

    public void setLighting(boolean value) {
        lighting = value;
        nativeSessionSetLighting(sessionPtr, value);
    }

    public void setPaddleTrail(boolean value) {
        paddleTrail = value;
        nativeSessionSetPaddleTrail(sessionPtr, value);
    }

    public boolean isPaddleTrail() {
        return paddleTrail;
    }

    public void tick(float dt) {
        nativeSessionTick(sessionPtr, dt, core);
        core.syncFromNative();
        syncParticles();
        if (nativeSessionConsumeHudDirty(sessionPtr)) {
            nativeSessionGetHud(sessionPtr, hudTmp);
            sink.postHud(hudTmp[0], hudTmp[1], hudTmp[2]);
        }
    }

    public void snapshotPopups(List<PopupView> out) {
        out.clear();
        synchronized (core.scorePopups) {
            int n = core.scorePopups.size();
            while (popupPool.size() < n) popupPool.add(new PopupView());
            int k = 0;
            for (GameCore.ScorePopup sp : core.scorePopups) {
                PopupView v = popupPool.get(k++);
                v.id = sp.id;
                v.x = sp.x;
                v.y = sp.y;
                v.z = sp.z;
                v.amount = sp.amount;
                v.crit = sp.crit;
                v.age = sp.age;
                v.life = sp.life;
                out.add(v);
            }
        }
    }

    public void packScene(float[] out) {
        core.pushFieldsToNative();
        nativeSessionPackScene(sessionPtr, out);
        core.syncFromNative();
        syncParticles();
        com.rimebreakout.mod.ModRuntime rt = mods;
        if (rt != null && rt.active()) {
            rt.renderScene(out);
        }
        nativeSessionAppendTrail(sessionPtr, out);
    }

    private void syncParticles() {
        int n = nativeSessionParticles(sessionPtr, pBuf, MAX_PARTICLES);
        while (particles.size() > n) particles.remove(particles.size() - 1);
        for (int i = 0; i < n; i++) {
            Particle p;
            if (i < particles.size()) {
                p = particles.get(i);
            } else {
                p = new Particle();
                particles.add(p);
            }
            int o = i * 12;
            p.x = pBuf[o]; p.y = pBuf[o + 1]; p.z = pBuf[o + 2];
            p.vx = pBuf[o + 3]; p.vy = pBuf[o + 4]; p.vz = pBuf[o + 5];
            p.size = pBuf[o + 6]; p.life = pBuf[o + 7]; p.maxLife = pBuf[o + 8];
            p.r = pBuf[o + 9]; p.g = pBuf[o + 10]; p.b = pBuf[o + 11];
        }
    }

    // ------------------------------------------------------------------ native 声明

    private static native long nativeSessionCreate();
    private static native void nativeSessionDestroy(long ptr);
    private static native long nativeSessionCore(long ptr);
    private static native void nativeSessionTick(long ptr, float dt, GameCore coreObj);
    private static native void nativeSessionOnTouch(long ptr, float x, int w, boolean down);
    private static native void nativeSessionSetPaused(long ptr, boolean v);
    private static native void nativeSessionSetPaddleTrail(long ptr, boolean v);
    private static native void nativeSessionSetLighting(long ptr, boolean v);
    private static native void nativeSessionSetLanguage(long ptr, int v);
    private static native void nativeSessionSetSensitivity(long ptr, float v);
    private static native void nativeSessionInvalidateHud(long ptr);
    private static native boolean nativeSessionConsumeHudDirty(long ptr);
    private static native void nativeSessionGetHud(long ptr, String[] out3);
    private static native void nativeSessionPackScene(long ptr, float[] out);
    private static native void nativeSessionAppendTrail(long ptr, float[] out);
    private static native int nativeSessionParticles(long ptr, float[] out, int cap);

    @SuppressWarnings({"deprecation", "removal"})
    @Override
    protected void finalize() throws Throwable {
        try {
            nativeSessionDestroy(sessionPtr);
        } finally {
            super.finalize();
        }
    }
}
