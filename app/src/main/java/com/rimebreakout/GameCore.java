package com.rimebreakout;

import com.rime.physics.RimeWorld;

import java.util.ArrayList;
import java.util.List;

/**
 * Java 薄门面：物理玩法状态机与核心数据已由 Rust 核心（librime_game.so）实现。
 * 保留原有 public 字段与方法签名供渲染器、模组脚本（ScriptApi）与测试代码零改动使用；
 * 每次 native 调用后通过批量数组同步回 Java 字段。
 */
public final class GameCore {
    static {
        System.loadLibrary("rime_game");
    }

    public static final int STATE_READY = 0;
    public static final int STATE_PLAYING = 1;
    public static final int STATE_LEVEL_CLEAR = 2;
    public static final int STATE_GAME_OVER = 3;

    public static final float TABLE_HALF_X = 4.0f;
    public static final float BRICK_HALF_X = 0.38f;
    public static final float BRICK_HALF_Y = 0.42f;
    public static final float BRICK_HALF_Z = 0.28f;
    public static final float BALL_RADIUS = 0.26f;
    public static final float BALL_RADIUS_MIN = 0.16f;
    public static final float BALL_RADIUS_MAX = 0.42f;
    public static final int BALL_SHAPES = 10; // 0 球体 1 立方体 2 八面体 3 圆环 4 圆柱 5 圆锥 6 胶囊 7 星形 8 二十面体 9 钻石
    public static float clampBallRadius(float v) {
        if (Float.isNaN(v)) return BALL_RADIUS;
        return v < BALL_RADIUS_MIN ? BALL_RADIUS_MIN : (v > BALL_RADIUS_MAX ? BALL_RADIUS_MAX : v);
    }
    public static int clampBallShape(int v) {
        return v < 0 ? 0 : (v >= BALL_SHAPES ? BALL_SHAPES - 1 : v);
    }
    public static final float PADDLE_HALF_X = 0.95f;
    public static final float PADDLE_HALF_X_MIN = 0.55f;
    public static final float PADDLE_HALF_X_MAX = 1.55f;
    public static final float PADDLE_HALF_Y = 0.26f;
    public static final float PADDLE_HALF_Z = 0.2f;
    public static final float PADDLE_Z = -0.9f;
    public static final float PADDLE_LIMIT = 2.9f;
    public static final float GLOW_MIN = 0.0f;
    public static final float GLOW_MAX = 2.0f;
    public static final float GLOW_DEFAULT = 1.0f;

    public static float clampPaddleHalfX(float v) {
        if (Float.isNaN(v)) return PADDLE_HALF_X;
        return v < PADDLE_HALF_X_MIN ? PADDLE_HALF_X_MIN : (v > PADDLE_HALF_X_MAX ? PADDLE_HALF_X_MAX : v);
    }

    public static float clampGlow(float v) {
        if (Float.isNaN(v)) return GLOW_DEFAULT;
        return v < GLOW_MIN ? GLOW_MIN : (v > GLOW_MAX ? GLOW_MAX : v);
    }
    public static final float SPEC_MIN = 0.0f;
    public static final float SPEC_MAX = 2.0f;
    public static final float SPEC_DEFAULT = 1.0f;

    public static float clampSpecular(float v) {
        if (Float.isNaN(v)) return SPEC_DEFAULT;
        return v < SPEC_MIN ? SPEC_MIN : (v > SPEC_MAX ? SPEC_MAX : v);
    }
    public static final int AA_SAMPLES_MIN = 2;
    public static final int AA_SAMPLES_MAX = 8;
    public static final int AA_SAMPLES_DEFAULT = 4;

    public static int clampAaSamples(int v) {
        return v >= AA_SAMPLES_MAX ? AA_SAMPLES_MAX : (v >= 4 ? 4 : AA_SAMPLES_MIN);
    }
    public static final float SENS_MIN = 0.5f;
    public static final float SENS_MAX = 4.0f;
    public static final float SENS_DEFAULT = 1.0f;
    public static final float TOUCH_WORLD_HALF = 4.35f;
    /** 挡板颜色预设（ARGB），索引 0 为默认青色。 */
    public static final int[] PADDLE_COLORS = {
            0xFF4CE6FF, 0xFFFFFFFF, 0xFFFF5C8A, 0xFFFFC44D, 0xFF5CF29B, 0xFFB388FF
    };

    public static float[] paddleColorRgb(int argb) {
        int idx = 0;
        for (int i = 0; i < PADDLE_COLORS.length; i++) {
            if (PADDLE_COLORS[i] == argb) { idx = i; break; }
        }
        int c = PADDLE_COLORS[idx];
        return new float[]{((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f};
    }

    /** 球体预设颜色（ARGB），索引 0 为默认冰白。 */
    public static final int[] BALL_COLORS = {
            0xFFDCF2FF, 0xFF4CE6FF, 0xFFFF5C8A, 0xFFFFC44D,
            0xFF5CF29B, 0xFFB388FF, 0xFFFF9F43, 0xFFFF5252
    };

    public static float[] ballColorRgb(int argb) {
        return new float[]{((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f};
    }

    public static final class Brick {
        public float x;
        public float y;
        public float z;
        public float r;
        public float g;
        public float b;
        public int hp;
        public int maxHp;
        public int bodyId;
        public boolean alive = true;
        public int col;
        public int row;

        Brick(float x, float y, float z, int hp, int maxHp, int bodyId, int col, int row, float r, float g, float b) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.hp = hp;
            this.maxHp = maxHp;
            this.bodyId = bodyId;
            this.col = col;
            this.row = row;
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }

    public static final class ScorePopup {
        public int id;
        public float x;
        public float y;
        public float z;
        public int amount;
        public boolean crit;
        public float age;
        public float life;
    }

    public int state = STATE_READY;
    public int score = 0;
    public int lives = 3;
    public int level = 1;
    public int patternId = 0;
    public float paddleX = 0f;
    public final float[] ballPos = new float[3];
    public final float[] ballRot = new float[4];
    public volatile float sensitivity = SENS_DEFAULT;
    public volatile int language = 1;
    public String hudLeft = "";
    public double time = 0.0;
    public int ballLostCount = 0;
    public final List<Brick> bricks = new ArrayList<>();
    public final List<ScorePopup> scorePopups = new ArrayList<>();
    public int remaining = 0;
    public int totalBricks = 0;

    private final Hooks h = new Hooks();
    private final long ptr;
    private final boolean ownsNative;
    private RimeWorld worldView;
    private long worldPtrSeen = 0L;

    // 模组在 native hook 内重入时的本地状态
    private volatile boolean inNativeHook = false;
    private int deferredLoadLevel = 0;
    private boolean brickDirty = false;
    private boolean pendingRewind = false;
    private boolean pendingCheckpointSave = false;
    private boolean pendingRebase = false;
    private float pendingRebaseX = 0f, pendingRebaseY = 0f, pendingRebaseZ = 0f;

    private final float[] fBuf = new float[12];
    private final int[] iBuf = new int[10];
    private final double[] dBuf = new double[2];
    private final float[] brickBuf = new float[64 * 11];
    private final float[] popupBuf = new float[256 * 8];

    public GameCore() {
        this(nativeCreate(), true);
    }

    GameCore(long sharedPtr, boolean owned) {
        this.ptr = sharedPtr;
        this.ownsNative = owned;
        syncFromNative();
    }

    public void attachMods(com.rimebreakout.mod.ModRuntime rt) {
        h.attach(rt);
        refreshHooks();
    }

    /** 把当前模组激活状态与 hook 掩码同步给 Rust，使未注册的 hook 在 Rust 内直接短路。 */
    public void refreshHooks() {
        com.rimebreakout.mod.ModRuntime rt = h.runtime();
        String[] names = {
            "tick", "update", "pre_physics", "paddle", "launch", "launch_pos",
            "brick_hit", "brick_broken", "ball", "ball_lost", "hud", "status",
            "restart", "load_level", "level_start", "level_ready"
        };
        long mask = 0L;
        boolean active = rt != null && rt.active();
        if (active) {
            for (int i = 0; i < names.length; i++) {
                if (rt.hasHook(names[i])) mask |= (1L << i);
            }
        }
        nativeSetHooks(ptr, mask, active);
    }

    /** 兼容反射调用与内部测试直接击砖（保留与原版一致的私有签名）。 */
    @SuppressWarnings("unused")
    private void hitBrick(Brick br, int mult) {
        nativeHitBrick(ptr, br.bodyId, br.hp, br.maxHp, mult, this);
        syncFromNative();
    }

    public Hooks hooks() {
        return h;
    }

    public void loadLevel(int lv) {
        if (inNativeHook) {
            deferredLoadLevel = Math.max(1, lv);
            return;
        }
        nativeLoadLevel(ptr, lv, this);
        syncFromNative();
    }

    public void setSensitivity(float value) {
        sensitivity = value < SENS_MIN ? SENS_MIN : (value > SENS_MAX ? SENS_MAX : value);
        nativeSetSensitivity(ptr, sensitivity);
    }

    public void setLanguage(int value) {
        language = value == 1 ? 1 : 0;
        nativeSetLanguage(ptr, language);
    }

    public float paddleMaxSpeed() {
        return 14f + 14f * sensitivity;
    }

    public float mapTouch(float fraction) {
        float x = (fraction * 2f - 1f) * TOUCH_WORLD_HALF * sensitivity;
        return x < -PADDLE_LIMIT ? -PADDLE_LIMIT : (x > PADDLE_LIMIT ? PADDLE_LIMIT : x);
    }

    public void update(float dt, float targetX, boolean action) {
        pushFieldsToNative();
        nativeUpdate(ptr, dt, targetX, action, this);
        syncFromNative();
        if (pendingCheckpointSave) {
            pendingCheckpointSave = false;
            nativeCheckpointSave(ptr);
        }
        if (pendingRewind) {
            pendingRewind = false;
            if (nativeCheckpointRestore(ptr)) syncFromNative();
        }
        if (pendingRebase) {
            pendingRebase = false;
            nativeRebase(ptr, pendingRebaseX, pendingRebaseY, pendingRebaseZ);
            syncFromNative();
        }
    }

    /** 引擎 1.0 原点重定位：平移物理世界与玩法坐标；hook 内调用延迟到本次 update 结束。 */
    public void rebaseWorld(float x, float y, float z) {
        if (inNativeHook) {
            pendingRebase = true;
            pendingRebaseX = x; pendingRebaseY = y; pendingRebaseZ = z;
            return;
        }
        nativeRebase(ptr, x, y, z);
        syncFromNative();
    }

    /** 引擎 1.0 快照：手动保存检查点（含形状资产 / 网格 BVH / 复合部件与全部玩法状态）。 */
    public void saveCheckpoint() {
        if (inNativeHook) {
            pendingCheckpointSave = true;
            return;
        }
        nativeCheckpointSave(ptr);
    }

    /** 引擎 1.0 快照：回退到最近一次检查点（发球前自动保存）；在 hook 内调用时延迟到本次 update 结束执行。 */
    public boolean rewind() {
        if (inNativeHook) {
            pendingRewind = true;
            return true;
        }
        boolean ok = nativeCheckpointRestore(ptr);
        if (ok) syncFromNative();
        return ok;
    }

    public String hudText() {
        pushFieldsToNative();
        String[] left = new String[1];
        String s = nativeHudText(ptr, this, left);
        hudLeft = left[0] != null ? left[0] : "";
        syncScalarsOnly();
        return s;
    }

    public String statusText() {
        pushFieldsToNative();
        return nativeStatusText(ptr, this);
    }

    public float progress() {
        return totalBricks == 0 ? 0f : 1f - (float) remaining / (float) totalBricks;
    }

    public int ballId() {
        nativeGetState(ptr, fBuf, iBuf, dBuf);
        return iBuf[7];
    }

    public int paddleId() {
        nativeGetState(ptr, fBuf, iBuf, dBuf);
        return iBuf[9];
    }

    void pushFieldsToNative() {
        nativePushFields(ptr, paddleX, sensitivity, language, state, level, score, lives);
    }

    public RimeWorld world() {
        syncWorldView();
        return worldView;
    }

    // ------------------------------------------------------------------ 同步与模组桥（包内可见）

    void syncFromNative() {
        nativeGetState(ptr, fBuf, iBuf, dBuf);
        ballPos[0] = fBuf[0]; ballPos[1] = fBuf[1]; ballPos[2] = fBuf[2];
        ballRot[0] = fBuf[3]; ballRot[1] = fBuf[4]; ballRot[2] = fBuf[5]; ballRot[3] = fBuf[6];
        paddleX = fBuf[7];
        patternId = (int) fBuf[8];
        sensitivity = fBuf[10];
        state = iBuf[0];
        score = iBuf[1];
        lives = iBuf[2];
        level = iBuf[3];
        remaining = iBuf[4];
        totalBricks = iBuf[5];
        ballLostCount = iBuf[6];
        language = iBuf[8];
        time = dBuf[0];
        syncWorldView();
        syncBricks();
        syncPopups();
    }

    private void syncScalarsOnly() {
        nativeGetState(ptr, fBuf, iBuf, dBuf);
        state = iBuf[0]; score = iBuf[1]; lives = iBuf[2]; level = iBuf[3];
        paddleX = fBuf[7]; time = dBuf[0];
    }

    private void syncWorldView() {
        long wp = nativeWorldPtr(ptr);
        if (wp != worldPtrSeen || worldView == null) {
            worldPtrSeen = wp;
            worldView = wp != 0 ? RimeWorld.wrap(wp) : null;
        }
    }

    void syncBricks() {
        synchronized (bricks) {
            syncBricksLocked();
        }
    }

    private void syncBricksLocked() {
        int n = nativeGetBricks(ptr, brickBuf, 64);
        // 保留仍存在 bodyId 的 Java Brick 原对象引用（保证 contains(br) 与模组引用语义一致），并移除已击碎对象
        java.util.IdentityHashMap<Brick, Boolean> keep = new java.util.IdentityHashMap<>();
        for (int i = 0; i < n; i++) {
            int bid = (int) brickBuf[i * 11 + 8];
            for (int j = 0; j < bricks.size(); j++) {
                Brick cand = bricks.get(j);
                if (cand.bodyId == bid && !keep.containsKey(cand)) {
                    keep.put(cand, Boolean.TRUE);
                    break;
                }
            }
        }
        for (int j = bricks.size() - 1; j >= 0; j--) {
            if (!keep.containsKey(bricks.get(j))) bricks.remove(j);
        }
        for (int i = 0; i < n; i++) {
            int o = i * 11;
            int bid = (int) brickBuf[o + 8];
            int col = (int) brickBuf[o + 9];
            int row = (int) brickBuf[o + 10];
            Brick b = null;
            for (int j = 0; j < bricks.size(); j++) {
                if (bricks.get(j).bodyId == bid) { b = bricks.get(j); break; }
            }
            if (b == null) {
                b = new Brick(0, 0, 0, 1, 1, bid, col, row, 0, 0, 0);
                bricks.add(i < bricks.size() ? i : bricks.size(), b);
            } else {
                int curIdx = bricks.indexOf(b);
                if (curIdx != i) {
                    bricks.remove(curIdx);
                    if (i < bricks.size()) bricks.add(i, b); else bricks.add(b);
                }
            }
            b.x = brickBuf[o]; b.y = brickBuf[o + 1]; b.z = brickBuf[o + 2];
            b.r = brickBuf[o + 3]; b.g = brickBuf[o + 4]; b.b = brickBuf[o + 5];
            b.hp = (int) brickBuf[o + 6]; b.maxHp = (int) brickBuf[o + 7]; b.bodyId = bid;
            b.col = col; b.row = row;
            b.alive = true;
        }
    }

    private void syncPopups() {
        synchronized (scorePopups) {
            int n = nativeGetPopups(ptr, popupBuf, 256);
            while (scorePopups.size() > n) scorePopups.remove(scorePopups.size() - 1);
            for (int i = 0; i < n; i++) {
                ScorePopup sp;
                if (i < scorePopups.size()) {
                    sp = scorePopups.get(i);
                } else {
                    sp = new ScorePopup();
                    scorePopups.add(sp);
                }
                int o = i * 8;
                sp.id = (int) popupBuf[o];
                sp.x = popupBuf[o + 1]; sp.y = popupBuf[o + 2]; sp.z = popupBuf[o + 3];
                sp.amount = (int) popupBuf[o + 4]; sp.crit = popupBuf[o + 5] > 0.5f;
                sp.age = popupBuf[o + 6]; sp.life = popupBuf[o + 7];
            }
        }
    }

    /** C shim 模组 hook 回调：同步 Rust 标量到 Java 门面，运行 Java 模组脚本后回写模组修改。 */
    boolean nativeBridgeHook(String name, double a, double b, double c, double[] scalars, float[] numOut, float[] brickOut) {
        score = (int) scalars[0];
        lives = (int) scalars[1];
        level = (int) scalars[2];
        state = (int) scalars[3];
        paddleX = (float) scalars[4];
        syncBricks();
        brickDirty = false;
        inNativeHook = true;
        boolean res;
        try {
            res = h.dispatch(name, a, b, c);
        } finally {
            inNativeHook = false;
        }
        scalars[0] = score;
        scalars[1] = lives;
        scalars[2] = level;
        scalars[3] = state;
        scalars[4] = paddleX;
        scalars[5] = deferredLoadLevel;
        deferredLoadLevel = 0;
        scalars[6] = brickDirty ? 1.0 : 0.0;
        brickDirty = false;
        if (scalars[6] > 0.5) {
            synchronized (bricks) {
                int n = Math.min(bricks.size(), 64);
                for (int i = 0; i < n; i++) {
                    Brick bk = bricks.get(i);
                    brickOut[i * 4] = bk.x;
                    brickOut[i * 4 + 1] = bk.y;
                    brickOut[i * 4 + 2] = bk.z;
                    brickOut[i * 4 + 3] = bk.hp;
                }
            }
        }
        float[] n = h.last3();
        numOut[0] = n[0];
        numOut[1] = n[1];
        numOut[2] = n[2];
        return res;
    }

    String nativeBridgeOutput(String key) {
        com.rimebreakout.mod.ModRuntime rt = h.runtime();
        if (rt == null) return null;
        Object v = rt.output(h.lastName(), key);
        return v == null ? null : String.valueOf(v);
    }

    public void markBrickDirty() {
        brickDirty = true;
    }

    long nativeHandle() {
        return ptr;
    }

    // ------------------------------------------------------------------ native 声明

    private static native void nativePushFields(long ptr, float paddleX, float sens, int lang, int state, int level, int score, int lives);
    private static native void nativeHitBrick(long ptr, int bodyId, int hp, int maxHp, int mult, GameCore coreObj);
    private static native long nativeCreate();
    private static native void nativeDestroy(long ptr);
    private static native long nativeWorldPtr(long ptr);
    private static native void nativeSetHooks(long ptr, long mask, boolean active);
    private static native void nativeLoadLevel(long ptr, int lv, GameCore coreObj);
    private static native void nativeUpdate(long ptr, float dt, float targetX, boolean action, GameCore coreObj);
    private static native void nativeSetSensitivity(long ptr, float v);
    private static native void nativeSetLanguage(long ptr, int v);
    private static native void nativeGetState(long ptr, float[] f, int[] i, double[] d);
    private static native int nativeGetBricks(long ptr, float[] out, int cap);
    private static native int nativeGetPopups(long ptr, float[] out, int cap);
    private static native String nativeHudText(long ptr, GameCore coreObj, String[] leftOut);
    private static native String nativeStatusText(long ptr, GameCore coreObj);
    private static native void nativeCheckpointSave(long ptr);
    private static native boolean nativeCheckpointRestore(long ptr);
    private static native void nativeRebase(long ptr, float x, float y, float z);

    @SuppressWarnings({"deprecation", "removal"})
    @Override
    protected void finalize() throws Throwable {
        try {
            if (ownsNative) nativeDestroy(ptr);
        } finally {
            super.finalize();
        }
    }
}
