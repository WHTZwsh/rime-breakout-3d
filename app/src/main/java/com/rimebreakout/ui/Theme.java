package com.rimebreakout.ui;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 主题系统：三种完整界面风格（Hyper UI / Clean Material 3 / Inked comic panels）
 * 与 5 个强调色。每种风格拥有独立的配色令牌、圆角、描边、硬阴影与纸张网点，
 * 由 {@link Md3} 全部组件数据驱动。参考：
 * - Hyper UI：Tailwind CSS 组件风格（浅灰底、白卡片、1px 灰边、8px 圆角）
 * - Clean Material 3：浅色 Material You（由 accent 生成粉调表面、大圆角、胶囊按钮）
 * - Inked comic panels：印刷漫画（新闻纸底 + 网点、粗墨描边、硬阴影、红/黄/蓝墨色）
 */
public final class Theme {
    public static final int STYLE_HYPER = 0;
    public static final int STYLE_MD3 = 1;
    public static final int STYLE_COMIC = 2;

    /** 每种风格的 5 个强调色：红 / 蓝 / 金 / 青 / 墨。 */
    private static final int[][] ACCENTS = {
            {0xFFDC2626, 0xFF4F46E5, 0xFFCA8A04, 0xFF0D9488, 0xFF111827}, // Hyper：Tailwind 600 色阶
            {0xFF8E4A44, 0xFF515A8F, 0xFF7D6419, 0xFF2E6F70, 0xFF151515}, // M3：低饱和 tonal spot
            {0xFFD8202A, 0xFF1B4FD6, 0xFFE8A00A, 0xFF7FB8C9, 0xFF141414}, // Comic：油墨红/蓝/琥珀/钢蓝/墨
    };

    public static final String[] ACCENT_NAMES = {"酒红", "靛蓝", "橄榄金", "青绿", "墨"};
    public static final String[] ACCENT_NAMES_EN = {"Clay", "Indigo", "Olive", "Teal", "Ink"};

    private static final String PREFS = "rime_ui_theme";
    private static final String KEY_STYLE = "ui_style";
    private static final String KEY_ACCENT = "ui_accent";
    private static final String KEY_LIVELY = "lively_motion";

    private static int style = STYLE_MD3;
    private static int accent = 0;
    private static boolean lively = false;

    private Theme() {
    }

    public static int style() {
        return style;
    }

    public static int accentIndex() {
        return accent;
    }

    /** 灵动视效开关：开启后启用弹性按压、交错入场、对话框弹出与 HUD 脉冲。 */
    public static boolean livelyMotion() {
        return lively;
    }

    public static int accentsCount() {
        return 5;
    }

    public static int accentColor(int styleIndex, int accentIndex) {
        int s = clampStyle(styleIndex);
        int a = Math.max(0, Math.min(4, accentIndex));
        return ACCENTS[s][a];
    }

    public static int accentColor() {
        return accentColor(style, accent);
    }

    public static void load(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        style = clampStyle(p.getInt(KEY_STYLE, STYLE_MD3));
        int a = p.getInt(KEY_ACCENT, 0);
        accent = (a >= 0 && a < 5) ? a : 0;
        lively = p.getBoolean(KEY_LIVELY, false);
        apply();
    }

    public static void setStyle(Context c, int s) {
        style = clampStyle(s);
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_STYLE, style).apply();
        apply();
    }

    public static void setAccent(Context c, int a) {
        accent = (a >= 0 && a < 5) ? a : 0;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_ACCENT, accent).apply();
        apply();
    }

    public static void setLivelyMotion(Context c, boolean on) {
        lively = on;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_LIVELY, lively).apply();
        apply();
    }

    private static int clampStyle(int s) {
        return (s >= STYLE_HYPER && s <= STYLE_COMIC) ? s : STYLE_MD3;
    }

    /** 把当前风格 + 强调色 + 灵动视效状态的完整设计令牌写入 Md3 / Motion。 */
    public static void apply() {
        Md3.LIVELY = lively;
        Motion.setEnabled(lively);
        switch (style) {
            case STYLE_HYPER:
                applyHyper();
                break;
            case STYLE_COMIC:
                applyComic();
                break;
            default:
                applyMd3();
                break;
        }
    }

    // ------------------------------------------------------------------ Clean Material 3（浅色 Material You，按 accent 生成粉调表面）

    private static void applyMd3() {
        int seed = accentColor();
        Md3.STYLE = STYLE_MD3;
        Md3.SURFACE = mix(0xFFFFFFFF, seed, 0.055f);
        Md3.SURFACE_CONTAINER_LOWEST = mix(0xFFFFFFFF, seed, 0.015f);
        Md3.SURFACE_CONTAINER_LOW = mix(0xFFFFFFFF, seed, 0.075f);
        Md3.SURFACE_CONTAINER = mix(0xFFFFFFFF, seed, 0.125f);
        Md3.SURFACE_CONTAINER_HIGH = mix(0xFFFFFFFF, seed, 0.18f);
        Md3.SURFACE_CONTAINER_HIGHEST = mix(0xFFFFFFFF, seed, 0.24f);
        Md3.ON_SURFACE = mix(0xFF231F1E, seed, 0.10f);
        Md3.ON_SURFACE_VARIANT = mix(0xFF5D5652, seed, 0.12f);
        Md3.OUTLINE = mix(0xFF8A817D, seed, 0.12f);
        Md3.OUTLINE_VARIANT = mix(0xFFFFFFFF, seed, 0.42f);
        Md3.PRIMARY = seed;
        Md3.ON_PRIMARY = contrastOn(seed);
        Md3.PRIMARY_CONTAINER = mix(0xFFFFFFFF, seed, 0.78f);
        Md3.ON_PRIMARY_CONTAINER = mix(seed, 0xFF000000, 0.25f);
        Md3.SECONDARY = mix(seed, 0xFF6E6660, 0.55f);
        Md3.ON_SECONDARY = 0xFFFFFFFF;
        Md3.SECONDARY_CONTAINER = mix(0xFFFFFFFF, seed, 0.20f);
        Md3.ON_SECONDARY_CONTAINER = mix(seed, 0xFF231F1E, 0.78f);
        Md3.TERTIARY = 0xFF7D5260;
        Md3.ON_TERTIARY = 0xFFFFFFFF;
        Md3.TERTIARY_CONTAINER = 0xFFFFD8E4;
        Md3.ON_TERTIARY_CONTAINER = 0xFF31111D;
        Md3.ERROR = 0xFFB3261E;
        Md3.ON_ERROR = 0xFFFFFFFF;
        Md3.ERROR_CONTAINER = 0xFFF9DEDC;
        Md3.ON_ERROR_CONTAINER = 0xFF410E0B;

        Md3.HUD_LABEL_BG = Md3.SURFACE_CONTAINER;
        Md3.HUD_VALUE_BG = Md3.SECONDARY_CONTAINER;
        Md3.HUD_SCORE_BG = Md3.SURFACE_CONTAINER_HIGHEST;
        Md3.HUD_LABEL_FG = Md3.ON_SURFACE;
        Md3.HUD_VALUE_FG = Md3.ON_SECONDARY_CONTAINER;
        Md3.HUD_SCORE_FG = Md3.ON_SURFACE;
        Md3.HUD_BORDER_DP = 0;
        Md3.HUD_SHADOW_DP = 0;

        Md3.RADIUS_CARD = 20;
        Md3.RADIUS_CHIP = 20;
        Md3.RADIUS_BUTTON = 20;
        Md3.RADIUS_DIALOG = 28;
        Md3.RADIUS_INPUT = 12;
        Md3.RADIUS_PREVIEW = 12;

        Md3.CARD_BORDER_DP = 0;
        Md3.CARD_BORDER_COLOR = 0;
        Md3.CARD_SHADOW_DP = 0;
        Md3.CARD_SHADOW_COLOR = 0;
        Md3.CHIP_BORDER_COLOR = 0;
        Md3.CHIP_SHADOW_DP = 0;
        Md3.CHIP_SEL_BORDER_DP = 0;
        Md3.CHIP_UNSEL_BORDER_DP = 0;
        Md3.CHIP_SEL_BG = Md3.PRIMARY;
        Md3.CHIP_SEL_FG = Md3.ON_PRIMARY;
        Md3.CHIP_UNSEL_BG = mix(0xFFFFFFFF, seed, 0.19f);
        Md3.CHIP_UNSEL_FG = Md3.ON_SURFACE_VARIANT;
        Md3.BUTTON_BORDER_DP = 0;
        Md3.BUTTON_BORDER_COLOR = 0;
        Md3.BUTTON_SHADOW_DP = 0;
        Md3.DIALOG_BORDER_DP = 0;
        Md3.DIALOG_BORDER_COLOR = 0;
        Md3.DIALOG_SHADOW_DP = 0;
        Md3.PAPER_DOT_COLOR = 0;
        Md3.PAPER_DOT_PITCH_DP = 9;
        Md3.HEADER_SLASH = false;
        Md3.HEADER_UPPER = false;
        Md3.HEADER_RULE_COLOR = mix(seed, 0xFFB9ADA8, 0.25f);
        Md3.DIALOG_TITLE_SP = 22f;
        Md3.SECTION_TITLE_SP = 19f;
    }

    // ------------------------------------------------------------------ Hyper UI（Tailwind 风格：浅灰底、白卡片、1px 描边、8px 圆角）

    private static void applyHyper() {
        int accent = accentColor();
        Md3.STYLE = STYLE_HYPER;
        Md3.SURFACE = 0xFFF9FAFB;            // gray-50
        Md3.SURFACE_CONTAINER_LOWEST = 0xFFFFFFFF;
        Md3.SURFACE_CONTAINER_LOW = 0xFFF9FAFB;
        Md3.SURFACE_CONTAINER = 0xFFFFFFFF;  // cards
        Md3.SURFACE_CONTAINER_HIGH = 0xFFFFFFFF;
        Md3.SURFACE_CONTAINER_HIGHEST = 0xFFF3F4F6; // gray-100
        Md3.ON_SURFACE = 0xFF111827;         // gray-900
        Md3.ON_SURFACE_VARIANT = 0xFF6B7280; // gray-500
        Md3.OUTLINE = 0xFF9CA3AF;            // gray-400
        Md3.OUTLINE_VARIANT = 0xFFE5E7EB;    // gray-200
        Md3.PRIMARY = accent;
        Md3.ON_PRIMARY = contrastOn(accent);
        Md3.PRIMARY_CONTAINER = mix(0xFFFFFFFF, accent, 0.16f);
        Md3.ON_PRIMARY_CONTAINER = mix(accent, 0xFF000000, 0.30f);
        Md3.SECONDARY = 0xFF374151;
        Md3.ON_SECONDARY = 0xFFFFFFFF;
        Md3.SECONDARY_CONTAINER = 0xFFF3F4F6;
        Md3.ON_SECONDARY_CONTAINER = 0xFF374151;
        Md3.TERTIARY = 0xFF6B7280;
        Md3.ON_TERTIARY = 0xFFFFFFFF;
        Md3.TERTIARY_CONTAINER = 0xFFF3F4F6;
        Md3.ON_TERTIARY_CONTAINER = 0xFF374151;
        Md3.ERROR = 0xFFDC2626;
        Md3.ON_ERROR = 0xFFFFFFFF;
        Md3.ERROR_CONTAINER = 0xFFFEE2E2;
        Md3.ON_ERROR_CONTAINER = 0xFF991B1B;

        Md3.HUD_LABEL_BG = 0xFFFFFFFF;
        Md3.HUD_VALUE_BG = 0xFFF3F4F6;
        Md3.HUD_SCORE_BG = 0xFFFFFFFF;
        Md3.HUD_LABEL_FG = Md3.ON_SURFACE;
        Md3.HUD_VALUE_FG = 0xFF374151;
        Md3.HUD_SCORE_FG = Md3.ON_SURFACE;
        Md3.HUD_BORDER_DP = 1;
        Md3.HUD_BORDER_COLOR = Md3.OUTLINE_VARIANT;
        Md3.HUD_SHADOW_DP = 0;

        Md3.RADIUS_CARD = 12;
        Md3.RADIUS_CHIP = 8;
        Md3.RADIUS_BUTTON = 8;
        Md3.RADIUS_DIALOG = 16;
        Md3.RADIUS_INPUT = 8;
        Md3.RADIUS_PREVIEW = 8;

        Md3.CARD_BORDER_DP = 1;
        Md3.CARD_BORDER_COLOR = Md3.OUTLINE_VARIANT;
        Md3.CARD_SHADOW_DP = 0;
        Md3.CARD_SHADOW_COLOR = 0;
        Md3.CHIP_BORDER_COLOR = 0xFFD1D5DB; // gray-300
        Md3.CHIP_SHADOW_DP = 0;
        Md3.CHIP_SEL_BORDER_DP = 0;
        Md3.CHIP_UNSEL_BORDER_DP = 1;
        Md3.CHIP_SEL_BG = Md3.PRIMARY;
        Md3.CHIP_SEL_FG = Md3.ON_PRIMARY;
        Md3.CHIP_UNSEL_BG = 0xFFFFFFFF;
        Md3.CHIP_UNSEL_FG = 0xFF374151;
        Md3.BUTTON_BORDER_DP = 1;
        Md3.BUTTON_BORDER_COLOR = 0xFFD1D5DB;
        Md3.BUTTON_SHADOW_DP = 0;
        Md3.DIALOG_BORDER_DP = 1;
        Md3.DIALOG_BORDER_COLOR = Md3.OUTLINE_VARIANT;
        Md3.DIALOG_SHADOW_DP = 0;
        Md3.PAPER_DOT_COLOR = 0;
        Md3.PAPER_DOT_PITCH_DP = 9;
        Md3.HEADER_SLASH = false;
        Md3.HEADER_UPPER = false;
        Md3.HEADER_RULE_COLOR = Md3.OUTLINE_VARIANT;
        Md3.DIALOG_TITLE_SP = 18f;
        Md3.SECTION_TITLE_SP = 16f;
    }

    // ------------------------------------------------------------------ Inked comic panels（印刷漫画：新闻纸 + 网点 + 粗墨描边 + 硬阴影）

    private static void applyComic() {
        int accent = accentColor();
        Md3.STYLE = STYLE_COMIC;
        Md3.SURFACE = 0xFFEDE7DA;              // 新闻纸
        Md3.SURFACE_CONTAINER_LOWEST = 0xFFFFFDF7;
        Md3.SURFACE_CONTAINER_LOW = 0xFFFBF6EA;
        Md3.SURFACE_CONTAINER = 0xFFFDF9EF;    // 奶油纸面板
        Md3.SURFACE_CONTAINER_HIGH = 0xFFF7F1E3;
        Md3.SURFACE_CONTAINER_HIGHEST = 0xFFF0E8D8;
        Md3.ON_SURFACE = 0xFF141414;           // 墨黑
        Md3.ON_SURFACE_VARIANT = 0xFF5A5148;
        Md3.OUTLINE = 0xFF141414;
        Md3.OUTLINE_VARIANT = 0xFF9B9385;
        Md3.PRIMARY = accent;
        Md3.ON_PRIMARY = contrastOn(accent);
        Md3.PRIMARY_CONTAINER = 0xFFFFE066;    // 漫画黄
        Md3.ON_PRIMARY_CONTAINER = 0xFF141414;
        Md3.SECONDARY = 0xFF141414;
        Md3.ON_SECONDARY = 0xFFFFFFFF;
        Md3.SECONDARY_CONTAINER = 0xFFFFE066;
        Md3.ON_SECONDARY_CONTAINER = 0xFF141414;
        Md3.TERTIARY = 0xFFFFE066;
        Md3.ON_TERTIARY = 0xFF141414;
        Md3.TERTIARY_CONTAINER = 0xFFFFE066;
        Md3.ON_TERTIARY_CONTAINER = 0xFF141414;
        Md3.ERROR = 0xFFC62828;
        Md3.ON_ERROR = 0xFFFFFFFF;
        Md3.ERROR_CONTAINER = 0xFFFFCDD2;
        Md3.ON_ERROR_CONTAINER = 0xFF5F1414;

        Md3.HUD_LABEL_BG = 0xFFFDF9EF;
        Md3.HUD_VALUE_BG = 0xFFFFE066;
        Md3.HUD_SCORE_BG = 0xFFFDF9EF;
        Md3.HUD_LABEL_FG = 0xFF141414;
        Md3.HUD_VALUE_FG = 0xFF141414;
        Md3.HUD_SCORE_FG = 0xFF141414;
        Md3.HUD_BORDER_DP = 2;
        Md3.HUD_BORDER_COLOR = 0xFF141414;
        Md3.HUD_SHADOW_DP = 3;

        Md3.RADIUS_CARD = 2;
        Md3.RADIUS_CHIP = 2;
        Md3.RADIUS_BUTTON = 2;
        Md3.RADIUS_DIALOG = 4;
        Md3.RADIUS_INPUT = 2;
        Md3.RADIUS_PREVIEW = 2;

        Md3.CARD_BORDER_DP = 3;
        Md3.CARD_BORDER_COLOR = 0xFF141414;
        Md3.CARD_SHADOW_DP = 5;
        Md3.CARD_SHADOW_COLOR = 0xFF141414;
        Md3.CHIP_BORDER_COLOR = 0xFF141414;
        Md3.CHIP_SHADOW_DP = 2;
        Md3.CHIP_SEL_BORDER_DP = 2;
        Md3.CHIP_UNSEL_BORDER_DP = 2;
        Md3.CHIP_SEL_BG = Md3.PRIMARY;
        Md3.CHIP_SEL_FG = Md3.ON_PRIMARY;
        Md3.CHIP_UNSEL_BG = Md3.SURFACE_CONTAINER;
        Md3.CHIP_UNSEL_FG = Md3.ON_SURFACE;
        Md3.BUTTON_BORDER_DP = 2;
        Md3.BUTTON_BORDER_COLOR = 0xFF141414;
        Md3.BUTTON_SHADOW_DP = 3;
        Md3.DIALOG_BORDER_DP = 3;
        Md3.DIALOG_BORDER_COLOR = 0xFF141414;
        Md3.DIALOG_SHADOW_DP = 6;
        Md3.PAPER_DOT_COLOR = 0xFFD9CFBF;
        Md3.PAPER_DOT_PITCH_DP = 9;
        Md3.HEADER_SLASH = true;
        Md3.HEADER_UPPER = true;
        Md3.HEADER_RULE_COLOR = 0xFF141414;
        Md3.DIALOG_TITLE_SP = 22f;
        Md3.SECTION_TITLE_SP = 20f;
    }

    // ------------------------------------------------------------------ 颜色工具

    public static int contrastOn(int bg) {
        return luminance(bg) > 0.42f ? 0xFF141414 : 0xFFFFFFFF;
    }

    public static float luminance(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        return 0.2126f * r + 0.7152f * g + 0.0722f * b;
    }

    public static int mix(int a, int b, float t) {
        float ar = ((a >> 16) & 0xFF) / 255f;
        float ag = ((a >> 8) & 0xFF) / 255f;
        float ab = (a & 0xFF) / 255f;
        float br = ((b >> 16) & 0xFF) / 255f;
        float bg = ((b >> 8) & 0xFF) / 255f;
        float bb = (b & 0xFF) / 255f;
        int r = Math.round((ar + (br - ar) * t) * 255f);
        int g = Math.round((ag + (bg - ag) * t) * 255f);
        int bl = Math.round((ab + (bb - ab) * t) * 255f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
