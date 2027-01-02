package com.rimebreakout;

import java.util.ArrayList;
import java.util.List;

/**
 * Java 薄门面：核心更新、挡板残影、粒子系统与场景基础打包均在 Rust（librime_game.so）中执行。
 * 所有 native Session 调用都收敛到渲染线程（tick / packScene），UI 线程仅更新 volatile 意图字段，
 * 消除双线程无锁读写同一 Rust Session 造成的数据竞争与随机崩溃。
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

        default void postFps(int fps) { }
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
    public volatile float glow = GameCore.GLOW_DEFAULT;
    public volatile float specular = GameCore.SPEC_DEFAULT;
    public volatile float paddleHalfX = GameCore.PADDLE_HALF_X;
    public volatile boolean paddleTrail = true;
    public volatile int paddleColor = GameCore.PADDLE_COLORS[0];
    public volatile float ballRadius = GameCore.BALL_RADIUS;
    public volatile int ballShape = 0;
    public volatile int ballColor = GameCore.BALL_COLORS[0];
    public volatile boolean paused = false;
    public volatile int language = 1;
    public volatile float sensitivity = GameCore.SENS_DEFAULT;
    public volatile boolean showFps = false;
    public volatile int fpsLimit = 60; // 0 = 不限制
    // 引擎 1.0 物理开关（默认与 Rust GameCore 构造时一致）
    public volatile boolean parallelSolve = false;
    public volatile boolean meshFloor = false;
    public volatile boolean ballCcd = false;
    public volatile boolean debugDraw = false;
    public volatile boolean aimGuide = true;
    public volatile boolean frameInterp = false;
    public volatile boolean antialias = false;
    public volatile int aaSamples = GameCore.AA_SAMPLES_DEFAULT;
    private final float[] debugLineBuf = new float[8192];
    public volatile com.rimebreakout.mod.ModRuntime mods;
    public volatile int modGeneration = 0;

    // UI 线程写入、渲染线程消费的控制意图
    private volatile int touchSeq = 0;
    private volatile float touchX = 0f;
    private volatile int touchW = 0;
    private volatile boolean touchDown = false;
    private volatile boolean hudInvalidated = false;
    private volatile boolean destroyed = false;

    // 渲染线程已应用到 native 的状态
    private boolean appliedLighting = true;
    private float appliedGlow = GameCore.GLOW_DEFAULT;
    private float appliedSpecular = GameCore.SPEC_DEFAULT;
    private float appliedPaddleHalfX = GameCore.PADDLE_HALF_X;
    private boolean appliedPaddleTrail = true;
    private boolean appliedPaused = false;
    private boolean appliedParallel = false;
    private boolean appliedMeshFloor = false;
    private boolean appliedBallCcd = false;
    private boolean appliedDebugDraw = false;
    private boolean appliedAimGuide = true;
    private boolean appliedFrameInterp = false;
    private int appliedLanguage = 1;
    private float appliedSensitivity = GameCore.SENS_DEFAULT;
    private int appliedPaddleColor = -1;
    private float appliedBallRadius = GameCore.BALL_RADIUS;
    private int appliedBallShape = 0;
    private int appliedBallColor = -1;
    private int appliedTouchSeq = 0;

    private final float[] pBuf = new float[MAX_PARTICLES * 12];
    private final List<PopupView> popupPool = new ArrayList<>();
    private final String[] hudTmp = new String[3];
    private long fpsLastNano = 0L;
    private int fpsFrames = 0;
    private volatile long lastRenderNano = 0L;
    private final Object frameLock = new Object();
    /** 帧槽容差上限：兼容 60Hz 显示刷新相位，同时按刷新间隔收缩以适配 120Hz。 */
    private static final long FRAME_SLOT_TOLERANCE_NANOS = 6_000_000L;

    public GameSession(HudSink sink) {
        this.sink = sink;
        this.sessionPtr = nativeSessionCreate();
        this.core = new GameCore(nativeSessionCore(sessionPtr), false);
        nativeSessionSetLighting(sessionPtr, lighting);
        nativeSessionSetGlow(sessionPtr, glow);
        nativeSessionSetSpecular(sessionPtr, specular);
        nativeSessionSetPaddleHalfX(sessionPtr, paddleHalfX);
        nativeSessionSetPaddleTrail(sessionPtr, paddleTrail);
    }

    public void attachMods(com.rimebreakout.mod.ModRuntime rt) {
        if (rt != null) {
            rt.bind(this);
        }
        this.mods = rt;
        core.attachMods(rt);
        hudInvalidated = true;
        modGeneration++;
    }

    public void onModsChanged() {
        core.refreshHooks();
        modGeneration++;
        hudInvalidated = true;
    }

    public void onTouch(float x, int width, boolean down) {
        touchX = x;
        touchW = width;
        if (down) touchDown = true;
        touchSeq++;
    }

    public void setPaused(boolean value) {
        paused = value;
    }

    public void setLanguage(int value) {
        language = value == 1 ? 1 : 0;
        hudInvalidated = true;
    }

    public void setSensitivity(float value) {
        float v = value < GameCore.SENS_MIN ? GameCore.SENS_MIN
                : (value > GameCore.SENS_MAX ? GameCore.SENS_MAX : value);
        sensitivity = Float.isNaN(v) ? GameCore.SENS_DEFAULT : v;
    }

    public void setLighting(boolean value) {
        lighting = value;
    }

    public void setGlow(float value) {
        glow = GameCore.clampGlow(value);
    }

    public void setSpecular(float value) {
        specular = GameCore.clampSpecular(value);
    }

    public void setPaddleHalfX(float halfX) {
        paddleHalfX = GameCore.clampPaddleHalfX(halfX);
    }

    public void setPaddleTrail(boolean value) {
        paddleTrail = value;
    }

    public void setPaddleColor(int argb) {
        paddleColor = argb;
    }

    public void setBallRadius(float radius) {
        ballRadius = GameCore.clampBallRadius(radius);
    }

    public void setBallShape(int shape) {
        ballShape = GameCore.clampBallShape(shape);
    }

    public void setBallColor(int argb) {
        ballColor = argb;
    }

    public void setParallelSolve(boolean value) {
        parallelSolve = value;
    }

    public void setMeshFloor(boolean value) {
        meshFloor = value;
    }

    public void setBallCcd(boolean value) {
        ballCcd = value;
    }

    public void setDebugDraw(boolean value) {
        debugDraw = value;
    }

    public void setAimGuide(boolean value) {
        aimGuide = value;
    }

    public void setFrameInterp(boolean value) {
        frameInterp = value;
    }

    public void setAntialias(boolean value) {
        antialias = value;
    }

    public void setAaSamples(int samples) {
        aaSamples = GameCore.clampAaSamples(samples);
    }

    /** 引擎 1.0 调试线框（每 6 个 float 一条线段）；仅 debugDraw 开启时向 native 拉取，返回写入的 float 数。 */
    public int debugLines(float[] out) {
        if (destroyed || sessionPtr == 0L || !debugDraw) return 0;
        return nativeSessionDebugLines(sessionPtr, out);
    }

    public int debugLines() {
        return debugLines(debugLineBuf);
    }

    public boolean isPaddleTrail() {
        return paddleTrail;
    }

    /** 在渲染线程把 UI 线程的设置与触摸意图一次性应用到 native Session。 */
    private void flushPending() {
        if (destroyed || sessionPtr == 0L) return;
        boolean l = lighting;
        if (l != appliedLighting) {
            appliedLighting = l;
            nativeSessionSetLighting(sessionPtr, l);
        }
        float gl = glow;
        if (Float.compare(gl, appliedGlow) != 0) {
            appliedGlow = gl;
            nativeSessionSetGlow(sessionPtr, gl);
        }
        float sp = specular;
        if (Float.compare(sp, appliedSpecular) != 0) {
            appliedSpecular = sp;
            nativeSessionSetSpecular(sessionPtr, sp);
        }
        float ph = paddleHalfX;
        if (Float.compare(ph, appliedPaddleHalfX) != 0) {
            appliedPaddleHalfX = ph;
            nativeSessionSetPaddleHalfX(sessionPtr, ph);
        }
        boolean pt = paddleTrail;
        if (pt != appliedPaddleTrail) {
            appliedPaddleTrail = pt;
            nativeSessionSetPaddleTrail(sessionPtr, pt);
        }
        boolean p = paused;
        if (p != appliedPaused) {
            appliedPaused = p;
            nativeSessionSetPaused(sessionPtr, p);
        }
        boolean par = parallelSolve;
        if (par != appliedParallel) {
            appliedParallel = par;
            nativeSessionSetParallel(sessionPtr, par);
        }
        boolean mf = meshFloor;
        if (mf != appliedMeshFloor) {
            appliedMeshFloor = mf;
            nativeSessionSetMeshFloor(sessionPtr, mf);
        }
        boolean ccd = ballCcd;
        if (ccd != appliedBallCcd) {
            appliedBallCcd = ccd;
            nativeSessionSetBallCcd(sessionPtr, ccd);
        }
        boolean dd = debugDraw;
        if (dd != appliedDebugDraw) {
            appliedDebugDraw = dd;
            nativeSessionSetDebugDraw(sessionPtr, dd);
        }
        boolean ag = aimGuide;
        if (ag != appliedAimGuide) {
            appliedAimGuide = ag;
            nativeSessionSetAimGuide(sessionPtr, ag);
        }
        boolean fi = frameInterp;
        if (fi != appliedFrameInterp) {
            appliedFrameInterp = fi;
            nativeSessionSetFrameInterp(sessionPtr, fi);
        }
        int lang = language;
        if (lang != appliedLanguage) {
            appliedLanguage = lang;
            nativeSessionSetLanguage(sessionPtr, lang);
        }
        float sens = sensitivity;
        if (Float.compare(sens, appliedSensitivity) != 0) {
            appliedSensitivity = sens;
            nativeSessionSetSensitivity(sessionPtr, sens);
            core.setSensitivity(sens);
        }
        int color = paddleColor;
        if (color != appliedPaddleColor) {
            appliedPaddleColor = color;
            float[] rgb = GameCore.paddleColorRgb(color);
            nativeSessionSetPaddleColor(sessionPtr, rgb[0], rgb[1], rgb[2]);
        }
        float radius = ballRadius;
        if (Float.compare(radius, appliedBallRadius) != 0) {
            appliedBallRadius = radius;
            nativeSessionSetBallRadius(sessionPtr, radius);
        }
        int shape = ballShape;
        if (shape != appliedBallShape) {
            appliedBallShape = shape;
            nativeSessionSetBallShape(sessionPtr, shape);
        }
        int bcolor = ballColor;
        if (bcolor != appliedBallColor) {
            appliedBallColor = bcolor;
            float[] rgb = GameCore.ballColorRgb(bcolor);
            nativeSessionSetBallColor(sessionPtr, rgb[0], rgb[1], rgb[2]);
        }
        if (hudInvalidated) {
            hudInvalidated = false;
            nativeSessionInvalidateHud(sessionPtr);
        }
        int seq = touchSeq;
        if (seq != appliedTouchSeq) {
            appliedTouchSeq = seq;
            boolean down = touchDown;
            touchDown = false;
            nativeSessionOnTouch(sessionPtr, touchX, touchW, down);
        }
    }

    public void setShowFps(boolean value) {
        showFps = value;
        fpsFrames = 0;
        fpsLastNano = 0L;
        if (!value) sink.postFps(0);
    }

    public void setFpsLimit(int value) {
        synchronized (frameLock) {
            fpsLimit = value >= 0 ? value : 60;
            lastRenderNano = 0L;
        }
    }

    /** 帧率上限对应的最小帧间隔（纳秒）；0 表示不限制。 */
    public static long frameIntervalNanos(int fpsLimit) {
        return fpsLimit > 0 ? 1_000_000_000L / fpsLimit : 0L;
    }

    /** 帧槽容差：随帧间隔收缩，120fps 下不会早于上一帧 1/4 间隔而误放行。 */
    static long frameSlotToleranceNanos(int fpsLimit) {
        long interval = frameIntervalNanos(fpsLimit);
        if (interval <= 0L) return 0L;
        return Math.min(FRAME_SLOT_TOLERANCE_NANOS, interval / 3);
    }

    /**
     * 计算下一帧许可时刻，返回 -1 表示未到帧槽应跳过。
     * 以目标帧时刻推进相位并配合动态容差，使 30 / 45 / 60 / 120 档位在 60Hz / 120Hz 屏上准确生效。
     */
    static long nextFrameSlotNanos(long lastRenderNano, long now, int fpsLimit) {
        long interval = frameIntervalNanos(fpsLimit);
        if (interval <= 0L || lastRenderNano == 0L) return now;
        long due = lastRenderNano + interval;
        long tolerance = frameSlotToleranceNanos(fpsLimit);
        if (now + tolerance < due) return -1L;
        return now > due + tolerance ? now : due;
    }

    /** 渲染线程按帧率上限放行一帧；返回 false 时跳过绘制与物理推进。 */
    public boolean takeFrameSlot() {
        long now = System.nanoTime();
        synchronized (frameLock) {
            long next = nextFrameSlotNanos(lastRenderNano, now, fpsLimit);
            if (next < 0L) return false;
            lastRenderNano = next;
            return true;
        }
    }

    /** 自驱动渲染线程在下一帧许可前需要等待的纳秒数，避免忙等耗电并保持 120fps 帧间隔准确。 */
    public long frameWaitNanos() {
        synchronized (frameLock) {
            long interval = frameIntervalNanos(fpsLimit);
            if (interval <= 0L || lastRenderNano == 0L) return 0L;
            long wait = lastRenderNano + interval - System.nanoTime();
            return wait > 0L ? wait : 0L;
        }
    }

    public void tick(float dt) {
        if (destroyed || sessionPtr == 0L) return;
        flushPending();
        nativeSessionTick(sessionPtr, dt, core);
        core.syncFromNative();
        syncParticles();
        if (nativeSessionConsumeHudDirty(sessionPtr)) {
            nativeSessionGetHud(sessionPtr, hudTmp);
            sink.postHud(hudTmp[0], hudTmp[1], hudTmp[2]);
        }
        if (showFps) {
            fpsFrames++;
            long now = System.nanoTime();
            if (fpsLastNano == 0L) {
                fpsLastNano = now;
            } else if (now - fpsLastNano >= 500_000_000L) {
                int fps = (int) Math.round(fpsFrames * 1e9 / (now - fpsLastNano));
                fpsFrames = 0;
                fpsLastNano = now;
                sink.postFps(fps);
            }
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
        if (destroyed || sessionPtr == 0L) return;
        flushPending();
        core.pushFieldsToNative();
        nativeSessionPackScene(sessionPtr, out);
        core.syncFromNative();
        syncParticles();
        com.rimebreakout.mod.ModRuntime rt = mods;
        if (rt != null && rt.active()) {
            rt.renderScene(out);
        }
        nativeSessionAppendTrail(sessionPtr, out);
        nativeSessionAppendOverlays(sessionPtr, out);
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

    /** 释放 native Session；幂等，避免 finalizer 与显式销毁重复释放。 */
    public void dispose() {
        if (destroyed) return;
        destroyed = true;
        if (sessionPtr != 0L) nativeSessionDestroy(sessionPtr);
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
    private static native void nativeSessionSetGlow(long ptr, float v);
    private static native void nativeSessionSetSpecular(long ptr, float v);
    private static native void nativeSessionSetPaddleHalfX(long ptr, float v);
    private static native void nativeSessionSetLanguage(long ptr, int v);
    private static native void nativeSessionSetSensitivity(long ptr, float v);
    private static native void nativeSessionSetPaddleColor(long ptr, float r, float g, float b);
    private static native void nativeSessionSetBallRadius(long ptr, float r);
    private static native void nativeSessionSetBallShape(long ptr, int shape);
    private static native void nativeSessionSetBallColor(long ptr, float r, float g, float b);
    private static native void nativeSessionInvalidateHud(long ptr);
    private static native boolean nativeSessionConsumeHudDirty(long ptr);
    private static native void nativeSessionGetHud(long ptr, String[] out3);
    private static native void nativeSessionPackScene(long ptr, float[] out);
    private static native void nativeSessionAppendTrail(long ptr, float[] out);
    private static native int nativeSessionParticles(long ptr, float[] out, int cap);
    private static native void nativeSessionSetParallel(long ptr, boolean v);
    private static native void nativeSessionSetBallCcd(long ptr, boolean v);
    private static native void nativeSessionSetMeshFloor(long ptr, boolean v);
    private static native void nativeSessionSetDebugDraw(long ptr, boolean v);
    private static native void nativeSessionSetAimGuide(long ptr, boolean v);
    private static native void nativeSessionSetFrameInterp(long ptr, boolean v);
    private static native void nativeSessionAppendOverlays(long ptr, float[] out);
    private static native int nativeSessionDebugLines(long ptr, float[] out);

    @SuppressWarnings({"deprecation", "removal"})
    @Override
    protected void finalize() throws Throwable {
        try {
            if (!destroyed && sessionPtr != 0L) nativeSessionDestroy(sessionPtr);
        } finally {
            super.finalize();
        }
    }
}
