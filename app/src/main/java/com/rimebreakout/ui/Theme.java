package com.rimebreakout.ui;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 主题系统（v4.3）：三种界面风格（Hyper UI / Clean Material 3 / Inked comic panels）
 * 与 5 个主题强调色（accent）。切换时把整套设计令牌写入 Md3 的静态令牌，
 * 所有界面重建后立即生效；选择持久化到 SharedPreferences。
 */
public final class Theme {
    public static final int STYLE_HYPER = 0;
    public static final int STYLE_MD3 = 1;
    public static final int STYLE_COMIC = 2;

    /** 强调色（深色主题版本）：酒红 / 靛蓝 / 橄榄金 / 青绿 / 墨（米白墨色）。 */
    public static final int[] ACCENTS = {
            0xFFB3574D, // terracotta
            0xFF7C8AF2, // indigo
            0xFFB09B3E, // olive gold
            0xFF2FA3A5, // teal
            0xFFE8E0D0, // ink
    };

    public static final String[] ACCENT_NAMES = {"酒红", "靛蓝", "橄榄金", "青绿", "墨"};
    public static final String[] ACCENT_NAMES_EN = {"Clay", "Indigo", "Olive", "Teal", "Ink"};

    private static final String PREFS = "rime_ui_theme";
    private static final String KEY_STYLE = "ui_style";
    private static final String KEY_ACCENT = "ui_accent";

    private static int style = STYLE_MD3;
    private static int accent = 0;

    private Theme() {
    }

    public static int style() {
        return style;
    }

    public static int accentIndex() {
        return accent;
    }

    public static int accentColor() {
        return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, accent))];
    }

    public static void load(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int s = p.getInt(KEY_STYLE, STYLE_MD3);
        style = (s >= STYLE_HYPER && s <= STYLE_COMIC) ? s : STYLE_MD3;
        int a = p.getInt(KEY_ACCENT, 0);
        accent = (a >= 0 && a < ACCENTS.length) ? a : 0;
        apply();
    }

    public static void setStyle(Context c, int s) {
        style = (s >= STYLE_HYPER && s <= STYLE_COMIC) ? s : STYLE_MD3;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_STYLE, style).apply();
        apply();
    }

    public static void setAccent(Context c, int a) {
        accent = (a >= 0 && a < ACCENTS.length) ? a : 0;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_ACCENT, accent).apply();
        apply();
    }

    /** 把当前风格 + 强调色的完整设计令牌写入 Md3。 */
    public static void apply() {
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

    // ------------------------------------------------------------------ Clean Material 3（深色基线，accent 只换主色系）

    private static void applyMd3() {
        int accent = accentColor();
        boolean ink = accent == 0xFFE8E0D0;
        Md3.SURFACE = 0xFF141218;
        Md3.SURFACE_CONTAINER_LOWEST = 0xFF0F0D13;
        Md3.SURFACE_CONTAINER_LOW = 0xFF1D1B20;
        Md3.SURFACE_CONTAINER = 0xFF211F26;
        Md3.SURFACE_CONTAINER_HIGH = 0xFF2B2930;
        Md3.SURFACE_CONTAINER_HIGHEST = 0xFF36343B;
        Md3.OUTLINE = 0xFF938F99;
        Md3.OUTLINE_VARIANT = 0xFF49454F;
        Md3.ON_SURFACE = 0xFFE6E0E9;
        Md3.ON_SURFACE_VARIANT = 0xFFCAC4D0;
        Md3.PRIMARY = accent;
        Md3.ON_PRIMARY = ink ? 0xFF1C1917 : onFor(accent);
        Md3.PRIMARY_CONTAINER = mix(accent, 0xFF141218, 0.62f);
        Md3.ON_PRIMARY_CONTAINER = mix(accent, 0xFFFFFFFF, 0.55f);
        Md3.SECONDARY = 0xFFCCC2DC;
        Md3.ON_SECONDARY = 0xFF332D41;
        Md3.SECONDARY_CONTAINER = 0xFF4A4458;
        Md3.ON_SECONDARY_CONTAINER = 0xFFE8DEF8;
        Md3.TERTIARY = 0xFFEFB8C8;
        Md3.ON_TERTIARY = 0xFF492532;
        Md3.TERTIARY_CONTAINER = 0xFF633B48;
        Md3.ON_TERTIARY_CONTAINER = 0xFFFFD8E4;
        Md3.ERROR = 0xFFF2B8B5;
        Md3.ON_ERROR = 0xFF601410;
        Md3.ERROR_CONTAINER = 0xFF8C1D18;
        Md3.ON_ERROR_CONTAINER = 0xFFF9DEDC;
        Md3.HUD_LABEL_BG = Md3.SURFACE_CONTAINER;
        Md3.HUD_VALUE_BG = Md3.SECONDARY_CONTAINER;
        Md3.HUD_SCORE_BG = Md3.SURFACE_CONTAINER_HIGHEST;
        Md3.RADIUS_CARD = 16;
        Md3.RADIUS_CHIP = 8;
        Md3.RADIUS_BUTTON = 20;
        Md3.RADIUS_DIALOG = 28;
        Md3.RADIUS_INPUT = 8;
        Md3.RADIUS_PREVIEW = 12;
        Md3.CARD_STROKE_DP = 0;
        Md3.CARD_STROKE_COLOR = 0;
        Md3.CARD_SHADOW_DP = 0;
        Md3.CARD_SHADOW_COLOR = 0;
        Md3.TITLE_UPPERCASE = false;
        Md3.CHIP_SELECTED_STROKE_DP = 0;
    }

    // ------------------------------------------------------------------ Hyper UI（扁平高对比、锐利小圆角、紧凑）

    private static void applyHyper() {
        int accent = accentColor();
        Md3.SURFACE = 0xFF0B0F1A;
        Md3.SURFACE_CONTAINER_LOWEST = 0xFF070A11;
        Md3.SURFACE_CONTAINER_LOW = 0xFF111827;
        Md3.SURFACE_CONTAINER = 0xFF151C2C;
        Md3.SURFACE_CONTAINER_HIGH = 0xFF1D2536;
        Md3.SURFACE_CONTAINER_HIGHEST = 0xFF273044;
        Md3.OUTLINE = 0xFF64748B;
        Md3.OUTLINE_VARIANT = 0xFF334155;
        Md3.ON_SURFACE = 0xFFF8FAFC;
        Md3.ON_SURFACE_VARIANT = 0xFF94A3B8;
        Md3.PRIMARY = accent;
        Md3.ON_PRIMARY = onFor(accent);
        Md3.PRIMARY_CONTAINER = mix(accent, 0xFF0B0F1A, 0.72f);
        Md3.ON_PRIMARY_CONTAINER = mix(accent, 0xFFFFFFFF, 0.72f);
        Md3.SECONDARY = 0xFFA8B6C8;
        Md3.ON_SECONDARY = 0xFF0F172A;
        Md3.SECONDARY_CONTAINER = 0xFF253146;
        Md3.ON_SECONDARY_CONTAINER = 0xFFE2E8F0;
        Md3.TERTIARY = 0xFFF0ABFC;
        Md3.ON_TERTIARY = 0xFF3B0764;
        Md3.TERTIARY_CONTAINER = 0xFF4A1D6F;
        Md3.ON_TERTIARY_CONTAINER = 0xFFF5D0FE;
        Md3.ERROR = 0xFFFCA5A5;
        Md3.ON_ERROR = 0xFF450A0A;
        Md3.ERROR_CONTAINER = 0xFF7F1D1D;
        Md3.ON_ERROR_CONTAINER = 0xFFFEE2E2;
        Md3.HUD_LABEL_BG = Md3.SURFACE_CONTAINER;
        Md3.HUD_VALUE_BG = Md3.SECONDARY_CONTAINER;
        Md3.HUD_SCORE_BG = Md3.SURFACE_CONTAINER_HIGHEST;
        Md3.RADIUS_CARD = 6;
        Md3.RADIUS_CHIP = 5;
        Md3.RADIUS_BUTTON = 6;
        Md3.RADIUS_DIALOG = 10;
        Md3.RADIUS_INPUT = 6;
        Md3.RADIUS_PREVIEW = 6;
        Md3.CARD_STROKE_DP = 1;
        Md3.CARD_STROKE_COLOR = Md3.OUTLINE_VARIANT;
        Md3.CARD_SHADOW_DP = 0;
        Md3.CARD_SHADOW_COLOR = 0;
        Md3.TITLE_UPPERCASE = true;
        Md3.CHIP_SELECTED_STROKE_DP = 1;
    }

    // ------------------------------------------------------------------ Inked comic panels（纸底、粗墨描边、硬阴影）

    private static void applyComic() {
        int accent = accentColor();
        boolean ink = accent == 0xFFE8E0D0;
        Md3.SURFACE = 0xFF191512;
        Md3.SURFACE_CONTAINER_LOWEST = 0xFF12100D;
        Md3.SURFACE_CONTAINER_LOW = 0xFF241F19;
        Md3.SURFACE_CONTAINER = 0xFF2A241D;
        Md3.SURFACE_CONTAINER_HIGH = 0xFF352D24;
        Md3.SURFACE_CONTAINER_HIGHEST = 0xFF413830;
        Md3.OUTLINE = 0xFFC9B99C;
        Md3.OUTLINE_VARIANT = 0xFF5C5142;
        Md3.ON_SURFACE = 0xFFF2EDE4;
        Md3.ON_SURFACE_VARIANT = 0xFFD6CBB6;
        Md3.PRIMARY = accent;
        Md3.ON_PRIMARY = ink ? 0xFF191512 : onFor(accent);
        Md3.PRIMARY_CONTAINER = mix(accent, 0xFF191512, 0.55f);
        Md3.ON_PRIMARY_CONTAINER = 0xFFF2EDE4;
        Md3.SECONDARY = 0xFFE3D7BF;
        Md3.ON_SECONDARY = 0xFF2A241D;
        Md3.SECONDARY_CONTAINER = 0xFF4A4033;
        Md3.ON_SECONDARY_CONTAINER = 0xFFF2EDE4;
        Md3.TERTIARY = 0xFFF0C389;
        Md3.ON_TERTIARY = 0xFF3A2A10;
        Md3.TERTIARY_CONTAINER = 0xFF5C4520;
        Md3.ON_TERTIARY_CONTAINER = 0xFFFFE8C2;
        Md3.ERROR = 0xFFE5A397;
        Md3.ON_ERROR = 0xFF3A0E08;
        Md3.ERROR_CONTAINER = 0xFF7A2A1D;
        Md3.ON_ERROR_CONTAINER = 0xFFF9DCD6;
        Md3.HUD_LABEL_BG = Md3.SURFACE_CONTAINER;
        Md3.HUD_VALUE_BG = Md3.SECONDARY_CONTAINER;
        Md3.HUD_SCORE_BG = Md3.SURFACE_CONTAINER_HIGHEST;
        Md3.RADIUS_CARD = 6;
        Md3.RADIUS_CHIP = 4;
        Md3.RADIUS_BUTTON = 6;
        Md3.RADIUS_DIALOG = 8;
        Md3.RADIUS_INPUT = 5;
        Md3.RADIUS_PREVIEW = 6;
        Md3.CARD_STROKE_DP = 2;
        Md3.CARD_STROKE_COLOR = 0xFFF2EDE4;
        Md3.CARD_SHADOW_DP = 3;
        Md3.CARD_SHADOW_COLOR = 0xE60F0C09;
        Md3.TITLE_UPPERCASE = false;
        Md3.CHIP_SELECTED_STROKE_DP = 2;
    }

    // ------------------------------------------------------------------ 颜色工具

    private static int onFor(int accent) {
        // 亮 accent（橄榄金 / 青绿 / 墨等）配深色文字，深 accent（酒红 / 靛蓝）配白色文字。
        float lum = luminance(accent);
        return lum > 0.42f ? 0xFF16130E : 0xFFFFFFFF;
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
