package com.rimebreakout;

import com.rime.physics.RimeWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 无尽程序化关卡生成器：同一关卡号完全确定（可复现），不同关卡按 8 关一组洗牌轮换 8 种结构图案，
 * 并叠加行数、空洞、HP、主题色相与对称随机变体，保证关卡无限且不重复单调。
 */
public final class LevelGenerator {
    public static final int COLS = 9;
    public static final int MIN_ROWS = 3;
    public static final int MAX_ROWS = 6;
    public static final int MIN_BRICKS = 22;
    public static final int MAX_HP = 4;
    public static final float START_X = -3.6f;
    public static final float STEP_X = 0.9f;
    public static final float START_Z = -5.5f;
    public static final float STEP_Z = 0.76f;

    public static final int PATTERN_CLASSIC = 0;
    public static final int PATTERN_CHECKER = 1;
    public static final int PATTERN_PRISM = 2;
    public static final int PATTERN_FORTRESS = 3;
    public static final int PATTERN_WAVE = 4;
    public static final int PATTERN_RING = 5;
    public static final int PATTERN_CHEVRON = 6;
    public static final int PATTERN_NEBULA = 7;
    public static final int PATTERN_COUNT = 8;

    private static final long BASE_SEED = 0x5EED20261227L;

    private static final String[] NAMES_ZH = {
            "经典阵列", "棋盘星阵", "菱形棱镜", "对称要塞", "正弦光波", "环形回廊", "箭雨斜列", "星云簇团"
    };
    private static final String[] NAMES_EN = {
            "CLASSIC GRID", "CHECKERFIELD", "PRISM", "FORTRESS", "SINE WAVE", "HALO RING", "CHEVRON", "NEBULA"
    };

    private LevelGenerator() {
    }

    public static long seedForLevel(int lv) {
        long x = BASE_SEED ^ (lv * 0x9E3779B97F4A7C15L);
        x ^= (x >>> 33);
        x *= 0xFF51AFD7ED558CCDL;
        x ^= (x >>> 33);
        return x;
    }

    /** 无状态图案轮换：每连续 8 关恰好包含全部 8 种图案各一次。 */
    public static int archetypeForLevel(int lv) {
        long idx = Math.max(1L, (long) lv) - 1L;
        long block = idx / PATTERN_COUNT;
        int pos = (int) (idx % PATTERN_COUNT);
        int[] perm = {0, 1, 2, 3, 4, 5, 6, 7};
        Random r = new Random(0x2545F4914F6CDD1DL ^ (block * 0x9E3779B97F4A7C15L));
        for (int i = PATTERN_COUNT - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = perm[i];
            perm[i] = perm[j];
            perm[j] = t;
        }
        return perm[pos];
    }

    public static String patternName(int archetype, boolean english) {
        int a = ((archetype % PATTERN_COUNT) + PATTERN_COUNT) % PATTERN_COUNT;
        return english ? NAMES_EN[a] : NAMES_ZH[a];
    }

    /** 在指定物理世界中创建当前关卡的程序化砖块，并登记到列表与索引映射。 */
    public static int build(RimeWorld world, int lv, List<GameCore.Brick> out, Map<Integer, GameCore.Brick> byBody) {
        Random rng = new Random(seedForLevel(lv));
        int archetype = archetypeForLevel(lv);
        int rows;
        switch (archetype) {
            case PATTERN_CLASSIC:
                rows = 3 + (lv <= 1 ? 0 : rng.nextInt(2));
                break;
            case PATTERN_CHECKER:
            case PATTERN_CHEVRON:
                rows = 4 + rng.nextInt(2);
                break;
            default:
                rows = 4 + rng.nextInt(3);
                break;
        }
        if (rows > MAX_ROWS) rows = MAX_ROWS;
        if (rows < MIN_ROWS) rows = MIN_ROWS;

        boolean[][] mask = new boolean[rows][COLS];
        switch (archetype) {
            case PATTERN_CLASSIC:
                fillClassic(mask, rows, rng);
                break;
            case PATTERN_CHECKER:
                fillChecker(mask, rows, rng);
                break;
            case PATTERN_PRISM:
                fillPrism(mask, rows, rng);
                break;
            case PATTERN_FORTRESS:
                fillFortress(mask, rows, rng);
                break;
            case PATTERN_WAVE:
                fillWave(mask, rows, rng);
                break;
            case PATTERN_RING:
                fillRing(mask, rows, rng);
                break;
            case PATTERN_CHEVRON:
                fillChevron(mask, rows, rng);
                break;
            default:
                fillNebula(mask, rows, rng);
                break;
        }
        enforceMinCount(mask, rows, rng);

        int maxHpCap = lv <= 2 ? 2 : (lv <= 7 ? 3 : MAX_HP);
        float tough = Math.min(1f, (lv - 1) / 14.0f);
        float baseHue = rng.nextFloat();
        float hueSpread = 0.14f + rng.nextFloat() * 0.18f;
        float[] rgb = new float[3];
        int count = 0;
        for (int r = 0; r < rows; r++) {
            float depth = rows <= 1 ? 0f : (float) r / (float) (rows - 1);
            for (int c = 0; c < COLS; c++) {
                if (!mask[r][c]) continue;
                int hp = 1;
                float roll = rng.nextFloat();
                float p2 = 0.14f + 0.34f * depth + 0.26f * tough;
                if (roll < p2) hp = 2;
                if (maxHpCap >= 3 && lv >= 3 && rng.nextFloat() < (0.04f + 0.22f * depth) * tough + (lv >= 4 ? 0.05f : 0f)) {
                    hp = 3;
                }
                if (maxHpCap >= 4 && lv >= 10 && hp == 3 && rng.nextFloat() < 0.16f * tough) {
                    hp = 4;
                }
                if (hp > maxHpCap) hp = maxHpCap;

                float bx = START_X + c * STEP_X;
                float bz = START_Z - r * STEP_Z;
                float hue = baseHue + (depth - 0.5f) * hueSpread * 2f + (c - 4) * 0.012f + (rng.nextFloat() - 0.5f) * 0.05f;
                float sat = 0.66f + rng.nextFloat() * 0.26f;
                float val = 0.90f + rng.nextFloat() * 0.10f;
                hsvToRgb(hue, sat, val, rgb);
                int id = world.addBox(GameCore.BRICK_HALF_X, GameCore.BRICK_HALF_Y, GameCore.BRICK_HALF_Z,
                        400f, bx, GameCore.BRICK_HALF_Y, bz, RimeWorld.STATIC);
                world.setFriction(id, 0.15f);
                world.setRestitution(id, 1.0f);
                GameCore.Brick b = new GameCore.Brick(bx, GameCore.BRICK_HALF_Y, bz, hp, hp, id, c, r, rgb[0], rgb[1], rgb[2]);
                out.add(b);
                byBody.put(id, b);
                count++;
            }
        }
        return count;
    }

    private static void enforceMinCount(boolean[][] mask, int rows, Random rng) {
        int n = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLS; c++) {
                if (mask[r][c]) n++;
            }
        }
        int target = Math.min(rows * COLS, MIN_BRICKS);
        List<Integer> cand = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLS; c++) {
                if (!mask[r][c]) cand.add(r * COLS + c);
            }
        }
        for (int i = cand.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Integer t = cand.get(i);
            cand.set(i, cand.get(j));
            cand.set(j, t);
        }
        int k = 0;
        while (n < target && k < cand.size()) {
            int idx = cand.get(k++);
            mask[idx / COLS][idx % COLS] = true;
            n++;
        }
    }

    private static void fillClassic(boolean[][] m, int rows, Random rng) {
        boolean skipLeftBack = rng.nextBoolean();
        for (int r = 0; r < rows; r++) {
            boolean edgeRow = (r == rows - 1) || (r == rows - 2 && rng.nextBoolean());
            int holes = r == 0 ? 1 + rng.nextInt(2) : 1 + (rng.nextFloat() < 0.45f ? 1 : 0);
            for (int c = 0; c < COLS; c++) {
                boolean corner = (r == rows - 1 && (c == 0 || c == COLS - 1))
                        || (edgeRow && r == rows - 2 && (c == 0 || c == COLS - 1));
                if (edgeRow && ((skipLeftBack && c == 0) || (!skipLeftBack && c == COLS - 1)) && r == rows - 2) {
                    corner = false; // 只在一侧做斜角，形成不对称节奏
                }
                if (!corner) m[r][c] = true;
            }
            // 在非边界固定格中挖洞
            for (int h = 0; h < holes; h++) {
                int c = rng.nextInt(COLS);
                if (m[r][c]) m[r][c] = false;
            }
        }
    }

    private static void fillChecker(boolean[][] m, int rows, Random rng) {
        int phase = rng.nextInt(2);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLS; c++) {
                if ((r + c + phase) % 2 == 0) m[r][c] = true;
                else if (rng.nextFloat() < 0.40f) m[r][c] = true;
            }
        }
    }

    private static void fillPrism(boolean[][] m, int rows, Random rng) {
        float centerR = (rows - 1) * 0.5f;
        float radius = 3.3f + rng.nextFloat() * 1.3f;
        boolean innerHollow = rng.nextBoolean();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLS; c++) {
                float d = Math.abs(c - 4f) * 1.15f + Math.abs(r - centerR) * 2.05f;
                if (d <= radius) {
                    if (innerHollow && d < 1.1f && radius > 4.0f) continue;
                    m[r][c] = true;
                }
            }
        }
    }

    private static void fillFortress(boolean[][] m, int rows, Random rng) {
        // 先生成左半 (0..4)，镜像到右半，保证左右对称要塞结构
        boolean[] gateRow = new boolean[rows];
        int gate1 = rng.nextInt(rows);
        int gate2 = rng.nextInt(rows);
        gateRow[gate1] = true;
        gateRow[gate2] = true;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c <= 4; c++) {
                boolean fill = false;
                if (c == 0) fill = !gateRow[r]; // 外墙带城门缺口
                else if (c == 1) fill = r == 0 || r == rows - 1 || rng.nextFloat() < 0.35f;
                else if (c == 2) fill = !gateRow[r] && rng.nextFloat() < 0.82f;
                else if (c == 3) fill = r == 1 || r == rows - 2 || rng.nextFloat() < 0.3f;
                else fill = rng.nextFloat() < 0.75f;
                m[r][c] = fill;
                m[r][COLS - 1 - c] = fill;
            }
        }
    }

    private static void fillWave(boolean[][] m, int rows, Random rng) {
        float phase = rng.nextFloat() * (float) Math.PI * 2f;
        float amp = (rows - 1) * (0.28f + rng.nextFloat() * 0.12f);
        float freq = 0.62f + rng.nextFloat() * 0.35f;
        float center = (rows - 1) * 0.5f;
        boolean doubleBand = rng.nextBoolean();
        for (int c = 0; c < COLS; c++) {
            float wave = (float) Math.sin(c * freq + phase);
            int r0 = Math.round(center + amp * wave);
            r0 = Math.max(0, Math.min(rows - 1, r0));
            m[r0][c] = true;
            if (doubleBand || rng.nextFloat() < 0.62f) {
                int r1 = r0 + (wave >= 0f ? 1 : -1);
                if (r1 >= 0 && r1 < rows) m[r1][c] = true;
            }
        }
    }

    private static void fillRing(boolean[][] m, int rows, Random rng) {
        float centerR = (rows - 1) * 0.5f;
        double gapCenter = rng.nextDouble() * Math.PI * 2.0;
        double gapHalf = 0.28 + rng.nextDouble() * 0.18;
        boolean core = rng.nextBoolean();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLS; c++) {
                double nx = (c - 4.0) / 4.0;
                double nz = (r - centerR) / Math.max(1.4, centerR + 0.4);
                double d = Math.sqrt(nx * nx + nz * nz);
                double ang = Math.atan2(nz, nx);
                double diff = Math.abs(Math.atan2(Math.sin(ang - gapCenter), Math.cos(ang - gapCenter)));
                boolean inGap = diff < gapHalf && d > 0.45;
                if (d >= 0.54 && d <= 1.08 && !inGap) {
                    m[r][c] = true;
                } else if (core && d < 0.32) {
                    m[r][c] = true;
                }
            }
        }
    }

    private static void fillChevron(boolean[][] m, int rows, Random rng) {
        int flip = rng.nextInt(2);
        float bandStep = rng.nextFloat() < 0.5f ? 2.0f : 2.5f;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLS; c++) {
                float dx = Math.abs(c - 4f);
                float v = flip == 0 ? (r - dx * 0.75f) : ((rows - 1 - r) - dx * 0.75f);
                float mod = ((v % bandStep) + bandStep) % bandStep;
                if (mod < 1.05f) m[r][c] = true;
            }
        }
    }

    private static void fillNebula(boolean[][] m, int rows, Random rng) {
        float[] cx = new float[3];
        float[] cr = new float[3];
        float[] rad = new float[3];
        cx[0] = 2.2f;
        cr[0] = rng.nextFloat() * (rows - 1);
        rad[0] = 1.5f + rng.nextFloat() * 0.5f;
        cx[1] = 5.8f;
        cr[1] = rng.nextFloat() * (rows - 1);
        rad[1] = 1.5f + rng.nextFloat() * 0.5f;
        cx[2] = 4.0f;
        cr[2] = (rows - 1) * 0.5f;
        rad[2] = 1.3f + rng.nextFloat() * 0.6f;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLS; c++) {
                boolean inside = false;
                for (int k = 0; k < 3; k++) {
                    float dx = (c - cx[k]) * 0.62f;
                    float dz = (r - cr[k]) * 0.85f;
                    if (dx * dx + dz * dz <= rad[k] * rad[k]) {
                        inside = true;
                        break;
                    }
                }
                if (inside) m[r][c] = true;
            }
        }
    }

    private static void hsvToRgb(float h, float s, float v, float[] out) {
        float hh = (h - (float) Math.floor(h)) * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1f - s);
        float q = v * (1f - s * f);
        float t = v * (1f - s * (1f - f));
        switch (i % 6) {
            case 0:
                out[0] = v;
                out[1] = t;
                out[2] = p;
                break;
            case 1:
                out[0] = q;
                out[1] = v;
                out[2] = p;
                break;
            case 2:
                out[0] = p;
                out[1] = v;
                out[2] = t;
                break;
            case 3:
                out[0] = p;
                out[1] = q;
                out[2] = v;
                break;
            case 4:
                out[0] = t;
                out[1] = p;
                out[2] = v;
                break;
            default:
                out[0] = v;
                out[1] = p;
                out[2] = q;
                break;
        }
    }
}
