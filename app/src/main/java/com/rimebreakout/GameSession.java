package com.rimebreakout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class GameSession {
    public interface HudSink {
        void postHud(String hud, String status);

        /** 可选：模组声明显示在屏幕左侧的文本（如连击提示）。 */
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

    /** 供界面层渲染的积分跳字快照（不可变拷贝，避免跨线程读到中间状态）。 */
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

    public final GameCore core = new GameCore();
    public final List<Particle> particles = new ArrayList<>();
    private final HudSink sink;
    private final Random rng = new Random(1337L);
    private Map<Integer, float[]> prevBricks = new HashMap<>();
    private Map<Integer, float[]> curBricks = new HashMap<>();
    private final float[][][] brickStates = {new float[MAX_BRICKS][7], new float[MAX_BRICKS][7]};
    private int stateSlot = 0;
    private int brickStateUsed = 0;
    private final List<Particle> particlePool = new ArrayList<>(MAX_PARTICLES);
    private final List<PopupView> popupPool = new ArrayList<>();
    private volatile float touchTarget = 0f;
    private volatile boolean launchQueued = false;
    private volatile boolean paused = false;
    public volatile boolean lighting = true;
    /** 挡板滑动残影开关（默认开启）。 */
    public volatile boolean paddleTrail = true;
    public volatile com.rimebreakout.mod.ModRuntime mods;
    public volatile int modGeneration = 0;
    private String lastHud = "";
    private String lastStatus = "";
    private String lastSide = "";

    // 挡板残影历史环形缓冲（仅由 packScene 调用线程读写，零每帧分配）
    private static final int TRAIL_HISTORY = 48;
    private static final float[] TRAIL_AGES = {0.022f, 0.042f, 0.064f, 0.088f, 0.114f, 0.142f};
    private final float[] trailTimes = new float[TRAIL_HISTORY];
    private final float[] trailXs = new float[TRAIL_HISTORY];
    private int trailHead = 0;
    private int trailSize = 0;
    private int trailLevel = -1;

    public GameSession(HudSink sink) {
        this.sink = sink;
    }

    /** 绑定模组运行时（由 MainActivity 创建并加载完成，或测试中手动创建）。 */
    public void attachMods(com.rimebreakout.mod.ModRuntime rt) {
        if (rt != null) {
            rt.bind(this);
        }
        this.mods = rt;
        core.attachMods(rt);
        modGeneration++;
        lastHud = "";
        lastStatus = "";
    }


    public void onModsChanged() {
        modGeneration++;
        lastHud = "";
        lastStatus = "";
    }

    public void onTouch(float x, int width, boolean down) {
        float f = width > 0 ? x / width : 0.5f;
        touchTarget = core.mapTouch(f);
        if (down) {
            launchQueued = true;
        }
    }

    public void setPaused(boolean value) {
        paused = value;
        if (value) {
            launchQueued = false;
        }
    }

    public void setLanguage(int value) {
        core.setLanguage(value);
        lastHud = "";
        lastStatus = "";
    }

    public void setSensitivity(float value) {
        core.setSensitivity(value);
    }

    public void setLighting(boolean value) {
        lighting = value;
    }

    public void setPaddleTrail(boolean value) {
        paddleTrail = value;
        if (!value) clearTrailHistory();
    }

    public boolean isPaddleTrail() {
        return paddleTrail;
    }

    private void clearTrailHistory() {
        trailHead = 0;
        trailSize = 0;
    }

    private void syncTrailLevel() {
        if (trailLevel != core.level) {
            trailLevel = core.level;
            clearTrailHistory();
        }
    }

    private void pushTrailSample(double t, float x) {
        trailTimes[trailHead] = (float) t;
        trailXs[trailHead] = x;
        trailHead = (trailHead + 1) % TRAIL_HISTORY;
        if (trailSize < TRAIL_HISTORY) trailSize++;
    }

    private float trailXAt(float t, int oldestIdx, float oldestTime, float newestX) {
        if (t <= oldestTime) return Float.NaN;
        // 从最旧到最新顺序线性扫描相邻采样区间
        int prev = oldestIdx;
            for (int k = 1; k < trailSize; k++) {
            int cur = (oldestIdx + k) % TRAIL_HISTORY;
            if (trailTimes[cur] >= t) {
                float t0 = trailTimes[prev];
                float t1 = trailTimes[cur];
                if (t1 - t0 > 0.06f) return trailXs[prev]; // 跨空档（暂停/跳帧）不做线性拉伸
                float f = t1 > t0 + 1e-6f ? (t - t0) / (t1 - t0) : 1f;
                if (f < 0f) f = 0f;
                if (f > 1f) f = 1f;
                return trailXs[prev] + (trailXs[cur] - trailXs[prev]) * f;
            }
            prev = cur;
        }
        return newestX;
    }

    /** 在场景表面末尾追加挡板残影（透明盒子），同时兼容 OpenGL 与 Vulkan 渲染路径。 */
    private void appendPaddleTrail(float[] out, float curX) {
        int surfCount = Math.min((int) out[com.rimebreakout.mod.Scene.SURFACES_COUNT], com.rimebreakout.mod.Scene.MAX_SURFACES);
        if (!paddleTrail) {
            out[com.rimebreakout.mod.Scene.SURFACES_COUNT] = (float) surfCount;
            return;
        }
        float now = (float) core.time;
        syncTrailLevel();
        // 若调用方未经过 tick 直接 packScene，兜底补录当前采样
        int lastIdx = (trailHead - 1 + TRAIL_HISTORY) % TRAIL_HISTORY;
        if (trailSize == 0 || now - trailTimes[lastIdx] > 1e-4f) pushTrailSample(now, curX);
        if (trailSize < 3 || surfCount >= com.rimebreakout.mod.Scene.MAX_SURFACES) {
            out[com.rimebreakout.mod.Scene.SURFACES_COUNT] = (float) surfCount;
            return;
        }
        int oldestIdx = (trailHead - trailSize + TRAIL_HISTORY) % TRAIL_HISTORY;
        float oldestTime = trailTimes[oldestIdx];
        if (now - oldestTime < 0.03f) {
            out[com.rimebreakout.mod.Scene.SURFACES_COUNT] = (float) surfCount;
            return;
        }
        float refX = trailXAt(now - 0.05f, oldestIdx, oldestTime, curX);
        float dtSpan = 0.05f;
        if (Float.isNaN(refX) && now - oldestTime > 0.006f) {
            refX = trailXs[oldestIdx];
            dtSpan = now - oldestTime;
        }
        float speed = Float.isNaN(refX) ? 0f : Math.abs(curX - refX) / dtSpan;
        float intensity = (speed - 1.1f) / 7.0f;
        if (intensity <= 0f) {
            out[com.rimebreakout.mod.Scene.SURFACES_COUNT] = (float) surfCount;
            return;
        }
        if (intensity > 1f) intensity = 1f;

        // 从最旧（最透明）画到最新（最接近本体），保证叠加层次自然
        for (int i = TRAIL_AGES.length - 1; i >= 0 && surfCount < com.rimebreakout.mod.Scene.MAX_SURFACES; i--) {
            float age = TRAIL_AGES[i];
            float t = now - age;
            if (t < oldestTime) continue;
            float gx = trailXAt(t, oldestIdx, oldestTime, curX);
            if (Float.isNaN(gx) || Math.abs(gx - curX) < 0.05f) continue;
            float ageNorm = i / (float) (TRAIL_AGES.length - 1);
            float alpha = 0.40f * (1f - 0.86f * ageNorm) * intensity;
            if (alpha < 0.012f) continue;
            if (alpha > 0.85f) alpha = 0.85f;
            int o = com.rimebreakout.mod.Scene.SURFACES_OFF + surfCount * com.rimebreakout.mod.Scene.SURF_STRIDE;
            out[o] = gx;
            out[o + 1] = GameCore.PADDLE_HALF_Y * (0.95f - 0.22f * ageNorm);
            out[o + 2] = GameCore.PADDLE_Z;
            out[o + 3] = com.rimebreakout.mod.Scene.SHAPE_BOX;
            out[o + 4] = GameCore.PADDLE_HALF_X * 2f * (0.94f - 0.14f * ageNorm);
            out[o + 5] = GameCore.PADDLE_HALF_Y * 2f * (0.86f - 0.26f * ageNorm);
            out[o + 6] = GameCore.PADDLE_HALF_Z * 2f * (0.92f - 0.24f * ageNorm);
            out[o + 7] = 0.24f;
            out[o + 8] = 0.88f;
            out[o + 9] = 1.0f;
            out[o + 10] = 1.35f;
            out[o + 11] = 0.30f;
            out[o + 12] = 1.1f;
            out[o + 13] = alpha;
            out[o + 14] = 0f;
            out[o + 15] = 0f;
            surfCount++;
        }
        out[com.rimebreakout.mod.Scene.SURFACES_COUNT] = (float) surfCount;
    }

    public void tick(float dt) {
        if (!paused) {
            float target = touchTarget;
            boolean action = launchQueued;
            launchQueued = false;
            core.update(dt, target, action);
            if (paddleTrail) {
                syncTrailLevel();
                pushTrailSample(core.time, core.paddleX);
            } else {
                clearTrailHistory();
            }
            updateEffects(dt);
        } else {
            launchQueued = false;
        }
        updateHud();
    }

    private void spawnBurst(float x, float y, float z, float r, float g, float b, int count) {
        for (int i = 0; i < count; i++) {
            Particle p = particlePool.isEmpty() ? new Particle() : particlePool.remove(particlePool.size() - 1);
            p.x = x + (rng.nextFloat() - 0.5f) * 0.5f;
            p.y = y + (rng.nextFloat() - 0.5f) * 0.6f;
            p.z = z + (rng.nextFloat() - 0.5f) * 0.4f;
            double a = rng.nextDouble() * Math.PI * 2.0;
            float sp = 1.8f + rng.nextFloat() * 3.8f;
            p.vx = (float) Math.cos(a) * sp;
            p.vz = (float) Math.sin(a) * sp * 0.8f;
            p.vy = 1.2f + rng.nextFloat() * 4.2f;
            p.size = 0.07f + rng.nextFloat() * 0.10f;
            p.maxLife = 0.45f + rng.nextFloat() * 0.45f;
            p.life = p.maxLife;
            float k = 1.0f + rng.nextFloat() * 0.5f;
            p.r = Math.min(1f, r * k + 0.08f);
            p.g = Math.min(1f, g * k + 0.08f);
            p.b = Math.min(1f, b * k + 0.08f);
            if (particles.size() < MAX_PARTICLES) {
                particles.add(p);
            } else {
                particlePool.add(particles.remove(0));
                particles.add(p);
            }
        }
    }

    private void updateEffects(float dt) {
        curBricks.clear();
        brickStateUsed = 0;
        if (core.state == GameCore.STATE_GAME_OVER) {
            prevBricks.clear();
        } else {
            for (int i = 0; i < core.bricks.size() && brickStateUsed < MAX_BRICKS; i++) {
                GameCore.Brick b = core.bricks.get(i);
                float[] st = brickStates[stateSlot][brickStateUsed++];
                st[0] = b.x;
                st[1] = b.y;
                st[2] = b.z;
                st[3] = b.hp;
                st[4] = b.r;
                st[5] = b.g;
                st[6] = b.b;
                curBricks.put(b.bodyId, st);
            }
            for (Map.Entry<Integer, float[]> e : prevBricks.entrySet()) {
                float[] prev = e.getValue();
                float[] now = curBricks.get(e.getKey());
                if (now == null) {
                    spawnBurst(prev[0], prev[1], prev[2], prev[4], prev[5], prev[6], 18);
                } else if ((int) now[3] < (int) prev[3]) {
                    spawnBurst(now[0], now[1], now[2], now[4], now[5], now[6], 5);
                }
            }
            Map<Integer, float[]> swap = prevBricks;
            prevBricks = curBricks;
            curBricks = swap;
        }
        stateSlot = 1 - stateSlot;
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.life -= dt;
            if (p.life <= 0f) {
                it.remove();
                particlePool.add(p);
                continue;
            }
            p.vy -= 13f * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.z += p.vz * dt;
            if (p.y < 0.04f) {
                p.y = 0.04f;
                p.vy = -p.vy * 0.35f;
                p.vx *= 0.72f;
                p.vz *= 0.72f;
            }
        }
        synchronized (core.scorePopups) {
            Iterator<GameCore.ScorePopup> pit = core.scorePopups.iterator();
            while (pit.hasNext()) {
                GameCore.ScorePopup sp = pit.next();
                sp.age += dt;
                if (sp.age >= sp.life) pit.remove();
            }
        }
    }

    /** 复制当前积分跳字列表，供 UI 线程每帧读取；复用快照对象避免每帧分配。 */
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

    private void updateHud() {
        String hud = core.hudText();
        String side = core.hudLeft;
        String status = core.statusText();
        if (!hud.equals(lastHud) || !status.equals(lastStatus) || !side.equals(lastSide)) {
            lastHud = hud;
            lastStatus = status;
            lastSide = side;
            sink.postHud(hud, status, side);
        }
    }

    public void packScene(float[] out) {
        GameCore c = core;
        out[0] = c.ballPos[0];
        out[1] = c.ballPos[1];
        out[2] = c.ballPos[2];
        out[3] = c.ballRot[0];
        out[4] = c.ballRot[1];
        out[5] = c.ballRot[2];
        out[6] = c.ballRot[3];
        out[7] = c.paddleX;
        int nb = Math.min(c.bricks.size(), MAX_BRICKS);
        out[8] = nb;
        for (int i = 0; i < nb; i++) {
            GameCore.Brick b = c.bricks.get(i);
            int o = SCENE_BRICKS_OFF + i * SCENE_BRICK_STRIDE;
            out[o] = b.x;
            out[o + 1] = b.y;
            out[o + 2] = b.z;
            out[o + 3] = b.hp;
            out[o + 4] = b.r;
            out[o + 5] = b.g;
            out[o + 6] = b.b;
        }
        int np = Math.min(particles.size(), MAX_PARTICLES);
        out[9] = np;
        for (int i = 0; i < np; i++) {
            Particle p = particles.get(i);
            int o = SCENE_PARTICLES_OFF + i * 8;
            float s = p.size * (0.35f + 0.65f * (p.life / p.maxLife));
            out[o] = p.x;
            out[o + 1] = p.y;
            out[o + 2] = p.z;
            out[o + 3] = s;
            out[o + 4] = p.r;
            out[o + 5] = p.g;
            out[o + 6] = p.b;
            out[o + 7] = 0f;
        }
        out[com.rimebreakout.mod.Scene.SURFACES_COUNT] = 0f;
        for (int i = 0; i < 16; i++) out[com.rimebreakout.mod.Scene.TAIL_POS + i] = 0f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_GLOW] = lighting ? 1f : 0f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_BG_TOP] = 0.008f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_BG_TOP + 1] = 0.018f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_BG_TOP + 2] = 0.05f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_BG_BOTTOM] = 0.055f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_BG_BOTTOM + 1] = 0.018f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_BG_BOTTOM + 2] = 0.10f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_VIGNETTE] = 1f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_GLOW_TINT] = 0.04f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_GLOW_TINT + 1] = 0.13f;
        out[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_GLOW_TINT + 2] = 0.26f;
        com.rimebreakout.mod.ModRuntime rt = mods;
        if (rt != null && rt.active()) {
            rt.renderScene(out);
        }
        appendPaddleTrail(out, out[7]);
    }
}
