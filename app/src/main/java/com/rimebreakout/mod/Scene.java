package com.rimebreakout.mod;

import com.rimebreakout.GameCore;
import com.rimebreakout.GameSession;

import java.util.List;
import java.util.Map;

public final class Scene {
    public static final int BRICKS_OFF = GameSession.SCENE_BRICKS_OFF;
    public static final int BRICK_STRIDE = GameSession.SCENE_BRICK_STRIDE;
    public static final int PARTICLES_OFF = GameSession.SCENE_PARTICLES_OFF;
    public static final int PARTICLE_STRIDE = 8;
    public static final int BASE_FLOATS = PARTICLES_OFF + GameSession.MAX_PARTICLES * PARTICLE_STRIDE;
    public static final int MAX_SURFACES = 96;
    public static final int SURF_STRIDE = 16;
    public static final int SURFACES_OFF = BASE_FLOATS + 16;
    public static final int SURFACES_COUNT = BASE_FLOATS;
    public static final int TAIL_POS = SURFACES_OFF + MAX_SURFACES * SURF_STRIDE;
    public static final int TAIL_GLOW = 0;
    public static final int TAIL_BALL_RADIUS = 1;
    public static final int TAIL_BALL_SHAPE = 2;
    public static final int TAIL_BG_TOP = 3;
    public static final int TAIL_BG_BOTTOM = 6;
    public static final int TAIL_BALL_R = 10;
    public static final int TAIL_BALL_G = 11;
    public static final int TAIL_VIGNETTE = 9;
    public static final int TAIL_GLOW_TINT = 12;
    public static final int TAIL_BALL_B = 15;
    public static final int TAIL_PADDLE_HALF_X = 16;
    public static final int TAIL_SPECULAR = 17;
    public static final int FLOATS = TAIL_POS + 20;

    public static final int TEST_PARTICLE_OFF = PARTICLES_OFF;
    public static final int TEST_SURFACE_OFF = SURFACES_OFF;

    public static final int SHAPE_BOX = 0;
    public static final int SHAPE_SPHERE = 1;
    public static final int SHAPE_PLANE = 2;
    public static final int SHAPE_DISC = 3;

    public final float[] data = new float[FLOATS];
    private final float[] brickTmp = new float[GameSession.MAX_BRICKS * BRICK_STRIDE];
    private int surfCount;
    private int off;
    private static final float[] IDENT = {1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f};

    public float[] raw() {
        return data;
    }

    public int floats() {
        return FLOATS;
    }

    public Scene() {
    }

    public void begin(float[] bricks, int brickCount, int surfaceCount) {
        surfCount = Math.max(0, Math.min(surfaceCount, MAX_SURFACES));
        data[BASE_FLOATS] = (float) surfCount;
        resetTail();
        data[0] = 0f;
        data[1] = 0f;
        data[2] = 0f;
        data[3] = 1f;
        data[4] = 0f;
        data[5] = 0f;
        data[6] = 0f;
        data[7] = 0f;
        data[8] = 0f;
        data[9] = 0f;
        for (int i = 0; i < GameSession.MAX_BRICKS; i++) {
            int o = BRICKS_OFF + i * BRICK_STRIDE;
            data[o + 4] = 1f;
            data[o + 5] = 1f;
            data[o + 6] = 1f;
        }
        for (int i = 0; i < this.surfCount; i++) {
            int o = SURFACES_OFF + i * SURF_STRIDE;
            data[o + 13] = 1f;
            data[o + 14] = 1f;
            data[o + 15] = 0f;
        }
    }

    public void packBase(GameSession s) {
        GameCore core = s.core;
        data[0] = core.ballPos[0];
        data[1] = core.ballPos[1];
        data[2] = core.ballPos[2];
        data[3] = core.ballRot[0];
        data[4] = core.ballRot[1];
        data[5] = core.ballRot[2];
        data[6] = core.ballRot[3];
        data[7] = core.paddleX;
        int nb = Math.min(core.bricks.size(), GameSession.MAX_BRICKS);
        data[8] = nb;
        for (int i = 0; i < nb; i++) {
            GameCore.Brick b = core.bricks.get(i);
            int o = BRICKS_OFF + i * BRICK_STRIDE;
            data[o] = b.x;
            data[o + 1] = b.y;
            data[o + 2] = b.z;
            data[o + 3] = b.hp;
            data[o + 4] = b.r;
            data[o + 5] = b.g;
            data[o + 6] = b.b;
        }
        List<GameSession.Particle> ps = s.particles;
        int np = Math.min(ps.size(), GameSession.MAX_PARTICLES);
        data[9] = np;
        for (int i = 0; i < np; i++) {
            GameSession.Particle p = ps.get(i);
            int o = PARTICLES_OFF + i * PARTICLE_STRIDE;
            float sz = p.size * (0.35f + 0.65f * (p.life / p.maxLife));
            data[o] = p.x;
            data[o + 1] = p.y;
            data[o + 2] = p.z;
            data[o + 3] = sz;
            data[o + 4] = p.r;
            data[o + 5] = p.g;
            data[o + 6] = p.b;
            data[o + 7] = 0f;
        }
        for (int i = 0; i < MAX_SURFACES; i++) {
            int o = SURFACES_OFF + i * SURF_STRIDE;
            data[o + 13] = 1f;
            data[o + 14] = 1f;
            data[o + 15] = 0f;
        }
        data[BASE_FLOATS] = 0f;
        resetTail();
        data[TAIL_POS + TAIL_GLOW] = s.lighting ? s.glow : 0f;
        data[TAIL_POS + TAIL_PADDLE_HALF_X] = s.paddleHalfX;
        data[TAIL_POS + TAIL_SPECULAR] = s.specular;
    }

    public void resetTail() {
        for (int i = 0; i < 20; i++) data[TAIL_POS + i] = 0f;
        data[TAIL_POS + TAIL_PADDLE_HALF_X] = GameCore.PADDLE_HALF_X;
        data[TAIL_POS + TAIL_GLOW] = 1f;
        data[TAIL_POS + TAIL_SPECULAR] = GameCore.SPEC_DEFAULT;
        data[TAIL_POS + TAIL_BG_TOP] = 0.008f;
        data[TAIL_POS + TAIL_BG_TOP + 1] = 0.018f;
        data[TAIL_POS + TAIL_BG_TOP + 2] = 0.05f;
        data[TAIL_POS + TAIL_BG_BOTTOM] = 0.055f;
        data[TAIL_POS + TAIL_BG_BOTTOM + 1] = 0.018f;
        data[TAIL_POS + TAIL_BG_BOTTOM + 2] = 0.10f;
        data[TAIL_POS + TAIL_VIGNETTE] = 1f;
        data[TAIL_POS + TAIL_GLOW_TINT] = 0.04f;
        data[TAIL_POS + TAIL_GLOW_TINT + 1] = 0.13f;
        data[TAIL_POS + TAIL_GLOW_TINT + 2] = 0.26f;
    }

    public float[] tail() {
        float[] t = new float[16];
        System.arraycopy(data, TAIL_POS, t, 0, 16);
        return t;
    }

    public void setTail(float[] t) {
        System.arraycopy(t, 0, data, TAIL_POS, Math.min(16, t.length));
    }

    public void setBall(float x, float y, float z, float qw, float qx, float qy, float qz) {
        data[0] = x;
        data[1] = y;
        data[2] = z;
        data[3] = qw;
        data[4] = qx;
        data[5] = qy;
        data[6] = qz;
    }

    public void setPaddleX(float x) {
        data[7] = x;
    }

    public int addBrick(float x, float y, float z, float hp, float r, float g, float b) {
        int nb = (int) data[8];
        if (nb >= GameSession.MAX_BRICKS) return -1;
        int o = BRICKS_OFF + nb * BRICK_STRIDE;
        data[o] = x;
        data[o + 1] = y;
        data[o + 2] = z;
        data[o + 3] = hp;
        data[o + 4] = r;
        data[o + 5] = g;
        data[o + 6] = b;
        data[8] = nb + 1;
        return nb;
    }

    public int addParticle(float x, float y, float z, float size, float r, float g, float b) {
        int np = (int) data[9];
        if (np >= GameSession.MAX_PARTICLES) return -1;
        int o = PARTICLES_OFF + np * PARTICLE_STRIDE;
        data[o] = x;
        data[o + 1] = y;
        data[o + 2] = z;
        data[o + 3] = size;
        data[o + 4] = r;
        data[o + 5] = g;
        data[o + 6] = b;
        data[o + 7] = 0f;
        data[9] = np + 1;
        return np;
    }

    public int addSurface(int shape, float x, float y, float z, float sx, float sy, float sz, float r, float g, float b, float emissive, float spec, float rim, float alpha, float pattern) {
        int n = surfCount;
        if (n >= MAX_SURFACES) return -1;
        int o = SURFACES_OFF + n * SURF_STRIDE;
        data[o] = x;
        data[o + 1] = y;
        data[o + 2] = z;
        data[o + 3] = shape;
        data[o + 4] = sx;
        data[o + 5] = sy;
        data[o + 6] = sz;
        data[o + 7] = r;
        data[o + 8] = g;
        data[o + 9] = b;
        data[o + 10] = emissive;
        data[o + 11] = spec;
        data[o + 12] = rim;
        data[o + 13] = alpha;
        data[o + 14] = pattern;
        data[o + 15] = 0f;
        surfCount++;
        data[BASE_FLOATS] = (float) surfCount;
        return n;
    }

    public float[] snapshot() {
        float[] c = new float[FLOATS];
        System.arraycopy(data, 0, c, 0, FLOATS);
        return c;
    }

    public void restore(float[] c) {
        System.arraycopy(c, 0, data, 0, FLOATS);
    }

    public static Object[] readParticle(float[] scene, int index) {
        int o = PARTICLES_OFF + index * PARTICLE_STRIDE;
        return new Object[]{scene[o], scene[o + 1], scene[o + 2], scene[o + 3], scene[o + 4], scene[o + 5], scene[o + 6]};
    }

    public static void writeParticle(float[] scene, int index, Map<String, Object> m) {
        int o = PARTICLES_OFF + index * PARTICLE_STRIDE;
        if (m.containsKey("x")) scene[o] = (float) d(m.get("x"), scene[o]);
        if (m.containsKey("y")) scene[o + 1] = (float) d(m.get("y"), scene[o + 1]);
        if (m.containsKey("z")) scene[o + 2] = (float) d(m.get("z"), scene[o + 2]);
        if (m.containsKey("size")) scene[o + 3] = (float) d(m.get("size"), scene[o + 3]);
        if (m.containsKey("r")) scene[o + 4] = (float) d(m.get("r"), scene[o + 4]);
        if (m.containsKey("g")) scene[o + 5] = (float) d(m.get("g"), scene[o + 5]);
        if (m.containsKey("b")) scene[o + 6] = (float) d(m.get("b"), scene[o + 6]);
    }

    public static Object[] readBrick(float[] scene, int index) {
        int o = BRICKS_OFF + index * BRICK_STRIDE;
        return new Object[]{scene[o], scene[o + 1], scene[o + 2], scene[o + 3], scene[o + 4], scene[o + 5], scene[o + 6]};
    }

    public static void writeBrick(float[] scene, int index, Map<String, Object> m) {
        int o = BRICKS_OFF + index * BRICK_STRIDE;
        if (m.containsKey("x")) scene[o] = (float) d(m.get("x"), scene[o]);
        if (m.containsKey("y")) scene[o + 1] = (float) d(m.get("y"), scene[o + 1]);
        if (m.containsKey("z")) scene[o + 2] = (float) d(m.get("z"), scene[o + 2]);
        if (m.containsKey("hp")) scene[o + 3] = Math.max(1f, (float) d(m.get("hp"), scene[o + 3]));
        if (m.containsKey("r")) scene[o + 4] = (float) d(m.get("r"), scene[o + 4]);
        if (m.containsKey("g")) scene[o + 5] = (float) d(m.get("g"), scene[o + 5]);
        if (m.containsKey("b")) scene[o + 6] = (float) d(m.get("b"), scene[o + 6]);
    }

    public static Object[] readSurface(float[] scene, int index) {
        int o = SURFACES_OFF + index * SURF_STRIDE;
        return new Object[]{scene[o], scene[o + 1], scene[o + 2], scene[o + 3], scene[o + 4], scene[o + 5], scene[o + 6], scene[o + 7], scene[o + 8], scene[o + 9], scene[o + 10], scene[o + 11], scene[o + 12], scene[o + 13], scene[o + 14]};
    }

    public static void writeSurface(float[] scene, int index, Map<String, Object> m) {
        int o = SURFACES_OFF + index * SURF_STRIDE;
        if (m.containsKey("x")) scene[o] = (float) d(m.get("x"), scene[o]);
        if (m.containsKey("y")) scene[o + 1] = (float) d(m.get("y"), scene[o + 1]);
        if (m.containsKey("z")) scene[o + 2] = (float) d(m.get("z"), scene[o + 2]);
        if (m.containsKey("sx")) scene[o + 4] = (float) d(m.get("sx"), scene[o + 4]);
        if (m.containsKey("sy")) scene[o + 5] = (float) d(m.get("sy"), scene[o + 5]);
        if (m.containsKey("sz")) scene[o + 6] = (float) d(m.get("sz"), scene[o + 6]);
        if (m.containsKey("r")) scene[o + 7] = (float) d(m.get("r"), scene[o + 7]);
        if (m.containsKey("g")) scene[o + 8] = (float) d(m.get("g"), scene[o + 8]);
        if (m.containsKey("b")) scene[o + 9] = (float) d(m.get("b"), scene[o + 9]);
        if (m.containsKey("emissive")) scene[o + 10] = (float) d(m.get("emissive"), scene[o + 10]);
        if (m.containsKey("spec")) scene[o + 11] = (float) d(m.get("spec"), scene[o + 11]);
        if (m.containsKey("rim")) scene[o + 12] = (float) d(m.get("rim"), scene[o + 12]);
        if (m.containsKey("alpha")) scene[o + 13] = (float) d(m.get("alpha"), scene[o + 13]);
    }

    public static double d(Object o, double def) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o instanceof Boolean) return ((Boolean) o) ? 1.0 : 0.0;
        if (o instanceof String) {
            try {
                return Double.parseDouble((String) o);
            } catch (Exception e) {
                return def;
            }
        }
        return def;
    }

    public static float[] cubeRot() {
        return IDENT;
    }
}
