package com.rimebreakout;

/**
 * 关卡图案常量与名称表。
 * 无尽关卡生成算法与砖块构建已在 v4.0 下沉到 Rust 核心（core-rs/src/level_gen.rs），
 * Java 侧保留本类常量供测试与外部查询使用。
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

    private static final String[] NAMES_ZH = {
            "经典阵列", "棋盘星阵", "菱形棱镜", "对称要塞", "正弦光波", "环形回廊", "箭雨斜列", "星云簇团"
    };
    private static final String[] NAMES_EN = {
            "CLASSIC GRID", "CHECKERFIELD", "PRISM", "FORTRESS", "SINE WAVE", "HALO RING", "CHEVRON", "NEBULA"
    };

    private LevelGenerator() {
    }

    public static String patternName(int archetype, boolean english) {
        int a = ((archetype % PATTERN_COUNT) + PATTERN_COUNT) % PATTERN_COUNT;
        return english ? NAMES_EN[a] : NAMES_ZH[a];
    }
}
