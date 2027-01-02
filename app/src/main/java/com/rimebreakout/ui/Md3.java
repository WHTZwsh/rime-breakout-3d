package com.rimebreakout.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

/**
 * 主题化界面组件与令牌（由 {@link Theme} 在运行时按当前风格写入）。
 * 三套风格：0 Hyper UI（Tailwind 浅色）、1 Clean Material 3（浅色 Material You）、
 * 2 Inked comic panels（印刷漫画）。全部组件由令牌驱动，无第三方依赖。
 */
public final class Md3 {
    public static int STYLE = Theme.STYLE_MD3;
    /** 灵动视效开关（由 Theme.apply() 同步）。 */
    public static boolean LIVELY = false;

    // ---- 色彩令牌（由 Theme.apply() 写入） ----
    public static int SURFACE = 0xFFFFFFFF;
    public static int SURFACE_CONTAINER_LOWEST = 0xFFFFFFFF;
    public static int SURFACE_CONTAINER_LOW = 0xFFF7F2F2;
    public static int SURFACE_CONTAINER = 0xFFFDE8E5;
    public static int SURFACE_CONTAINER_HIGH = 0xFFFCEEEB;
    public static int SURFACE_CONTAINER_HIGHEST = 0xFFF8E2DF;
    public static int OUTLINE = 0xFF8A817D;
    public static int OUTLINE_VARIANT = 0xFFD9C4C0;
    public static int ON_SURFACE = 0xFF2A2422;
    public static int ON_SURFACE_VARIANT = 0xFF5D5652;
    public static int PRIMARY = 0xFF8E4A44;
    public static int ON_PRIMARY = 0xFFFFFFFF;
    public static int PRIMARY_CONTAINER = 0xFFF5DDDA;
    public static int ON_PRIMARY_CONTAINER = 0xFF3D1F1C;
    public static int SECONDARY = 0xFF6E6660;
    public static int ON_SECONDARY = 0xFFFFFFFF;
    public static int SECONDARY_CONTAINER = 0xFFF6DAD6;
    public static int ON_SECONDARY_CONTAINER = 0xFF3D2C29;
    public static int TERTIARY = 0xFF7D5260;
    public static int ON_TERTIARY = 0xFFFFFFFF;
    public static int TERTIARY_CONTAINER = 0xFFFFD8E4;
    public static int ON_TERTIARY_CONTAINER = 0xFF31111D;
    public static int ERROR = 0xFFB3261E;
    public static int ON_ERROR = 0xFFFFFFFF;
    public static int ERROR_CONTAINER = 0xFFF9DEDC;
    public static int ON_ERROR_CONTAINER = 0xFF410E0B;

    // ---- HUD ----
    public static int HUD_LABEL_BG = SURFACE_CONTAINER;
    public static int HUD_VALUE_BG = SECONDARY_CONTAINER;
    public static int HUD_SCORE_BG = SURFACE_CONTAINER_HIGHEST;
    public static int HUD_LABEL_FG = ON_SURFACE;
    public static int HUD_VALUE_FG = ON_SECONDARY_CONTAINER;
    public static int HUD_SCORE_FG = ON_SURFACE;
    public static int HUD_BORDER_DP = 0;
    public static int HUD_BORDER_COLOR = 0;
    public static int HUD_SHADOW_DP = 0;

    // ---- 形状与装饰令牌 ----
    public static int RADIUS_CARD = 20;
    public static int RADIUS_CHIP = 20;
    public static int RADIUS_BUTTON = 20;
    public static int RADIUS_DIALOG = 28;
    public static int RADIUS_INPUT = 12;
    public static int RADIUS_PREVIEW = 12;

    public static int CARD_BORDER_DP = 0;
    public static int CARD_BORDER_COLOR = 0;
    public static int CARD_SHADOW_DP = 0;
    public static int CARD_SHADOW_COLOR = 0;

    public static int CHIP_SEL_BG = PRIMARY;
    public static int CHIP_SEL_FG = ON_PRIMARY;
    public static int CHIP_UNSEL_BG = 0xFFF6DAD6;
    public static int CHIP_UNSEL_FG = ON_SURFACE_VARIANT;
    public static int CHIP_BORDER_COLOR = 0;
    public static int CHIP_SEL_BORDER_DP = 0;
    public static int CHIP_UNSEL_BORDER_DP = 0;
    public static int CHIP_SHADOW_DP = 0;

    public static int BUTTON_BORDER_DP = 0;
    public static int BUTTON_BORDER_COLOR = 0;
    public static int BUTTON_SHADOW_DP = 0;

    public static int DIALOG_BORDER_DP = 0;
    public static int DIALOG_BORDER_COLOR = 0;
    public static int DIALOG_SHADOW_DP = 0;

    public static int PAPER_DOT_COLOR = 0;
    public static int PAPER_DOT_PITCH_DP = 9;
    public static boolean HEADER_SLASH = false;
    public static boolean HEADER_UPPER = false;
    public static int HEADER_RULE_COLOR = 0xFFD9C4C0;
    public static float DIALOG_TITLE_SP = 22f;
    public static float SECTION_TITLE_SP = 19f;

    public static final int BUTTON_FILLED = 0;
    public static final int BUTTON_TONAL = 1;
    public static final int BUTTON_OUTLINED = 2;
    public static final int BUTTON_TEXT = 3;

    private static Typeface mediumTypeface;
    private static Typeface displayTypeface;
    private static int cachedDialogStyle = -1;

    private Md3() {
    }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static Typeface medium(Context c) {
        if (mediumTypeface == null) {
            mediumTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        return mediumTypeface;
    }

    /** 漫画展示字体：窄体粗黑（替代 Bangers 的手写感，中文自动回退系统字体）。 */
    public static Typeface display(Context c) {
        if (displayTypeface == null) {
            displayTypeface = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        }
        return displayTypeface;
    }

    public static void noFocusHighlight(View v) {
        if (Build.VERSION.SDK_INT >= 26) {
            v.setDefaultFocusHighlightEnabled(false);
        }
    }

    private static ColorStateList rippleTint() {
        return ColorStateList.valueOf((ON_SURFACE & 0x00FFFFFF) | 0x22000000);
    }

    /** 通用背景：填充 + 圆角 + 描边 + 可选右下硬阴影（LayerDrawable 分层偏移）。 */
    public static Drawable layeredBg(Context c, int fill, int radiusDp, int borderDp, int borderColor,
                                     int shadowDp, int shadowColor) {
        GradientDrawable content = rounded(c, fill, radiusDp, borderDp > 0 ? borderColor : 0, borderDp);
        if (shadowDp <= 0) {
            return content;
        }
        // Comic 墨色强调（#141414）时若阴影也用纯黑，按钮/卡片角部会与粗墨描边糊成黑块；
        // 统一改为半透明墨色硬阴影，保留漫画阴影层次与干净的角部轮廓。
        int shadowFill = (STYLE == Theme.STYLE_COMIC && shadowColor == CARD_SHADOW_COLOR)
                ? 0x99141414 : shadowColor;
        GradientDrawable shadow = rounded(c, shadowFill, radiusDp);
        int s = dp(c, shadowDp);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{shadow, content});
        layers.setLayerInset(0, s, s, 0, 0);
        layers.setLayerInset(1, 0, 0, s, s);
        return layers;
    }

    public static GradientDrawable rounded(Context c, int color, int radiusDp) {
        return rounded(c, color, radiusDp, 0, 0);
    }

    public static GradientDrawable rounded(Context c, int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(c, radiusDp));
        g.setColor(color);
        if (strokeDp > 0) g.setStroke(dp(c, strokeDp), strokeColor);
        return g;
    }

    private static GradientDrawable oval(Context c, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    public static void applyRippleBg(View v, Drawable content, int radiusDp) {
        Drawable mask = rounded(v.getContext(), Color.WHITE, radiusDp);
        v.setBackground(new RippleDrawable(rippleTint(), content, mask));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    public static void applyRoundedRipple(View v, int bgColor, int strokeColor, int strokeDp, int radiusDp) {
        applyRippleBg(v, rounded(v.getContext(), bgColor, radiusDp, strokeColor, strokeDp), radiusDp);
    }

    public static void applyCircleRipple(View v, int bgColor, int strokeColor, float strokePx) {
        Context c = v.getContext();
        GradientDrawable content = oval(c, bgColor);
        if (strokePx > 0f) content.setStroke(Math.round(strokePx), strokeColor);
        GradientDrawable mask = oval(c, Color.WHITE);
        v.setBackground(new RippleDrawable(rippleTint(), content, mask));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    public static void applyRipple(View v) {
        v.setBackground(new RippleDrawable(rippleTint(), null, rounded(v.getContext(), Color.WHITE, 20)));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    public static int dialogTheme(Context c) {
        if (cachedDialogStyle <= 0) {
            int id = c.getResources().getIdentifier("RimeDialog", "style", c.getPackageName());
            cachedDialogStyle = id > 0 ? id : android.R.style.Theme_Material_Dialog_NoActionBar;
        }
        return cachedDialogStyle;
    }

    /** 窗口/对话框壳背景：M3 圆角浅色表面；Hyper 白卡片 + 1px 灰边；Comic 纸张 + 网点 + 墨线 + 硬阴影。 */
    public static Drawable shellBackground(Context c) {
        if (STYLE == Theme.STYLE_COMIC) {
            PaperDrawable content = new PaperDrawable(SURFACE, PAPER_DOT_COLOR, dp(c, RADIUS_DIALOG),
                    dp(c, PAPER_DOT_PITCH_DP), false, dp(c, DIALOG_BORDER_DP), DIALOG_BORDER_COLOR);
            GradientDrawable shadow = rounded(c, CARD_SHADOW_COLOR, RADIUS_DIALOG);
            int s = dp(c, DIALOG_SHADOW_DP);
            LayerDrawable layers = new LayerDrawable(new Drawable[]{shadow, content});
            layers.setLayerInset(0, s, s, 0, 0);
            layers.setLayerInset(1, 0, 0, s, s);
            return layers;
        }
        return layeredBg(c, SURFACE, RADIUS_DIALOG, DIALOG_BORDER_DP, DIALOG_BORDER_COLOR,
                DIALOG_SHADOW_DP, CARD_SHADOW_COLOR);
    }

    public static int dialogShadowPadPx(Context c) {
        return dp(c, DIALOG_SHADOW_DP);
    }

    public static Drawable hudBg(Context c, int bgColor) {
        return layeredBg(c, bgColor, RADIUS_CARD, HUD_BORDER_DP, HUD_BORDER_COLOR, HUD_SHADOW_DP, CARD_SHADOW_COLOR);
    }

    public static int hudShadowPadPx(Context c) {
        return dp(c, HUD_SHADOW_DP);
    }

    /** 测量高度上限容器，同时尊重父级传入的 AT_MOST 约束，避免撑破对话框窗口。 */
    private static int boundedHeightSpec(int heightMeasureSpec, int maxHeightPx) {
        int mode = View.MeasureSpec.getMode(heightMeasureSpec);
        int parentMax = (mode == View.MeasureSpec.AT_MOST || mode == View.MeasureSpec.EXACTLY)
                ? View.MeasureSpec.getSize(heightMeasureSpec) : Integer.MAX_VALUE;
        int limit = maxHeightPx > 0 ? Math.min(maxHeightPx, parentMax) : parentMax;
        return limit < Integer.MAX_VALUE
                ? View.MeasureSpec.makeMeasureSpec(limit, mode == View.MeasureSpec.EXACTLY
                        ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST)
                : heightMeasureSpec;
    }

    public static final class MaxHeightScrollView extends ScrollView {
        private int maxHeightPx;

        public MaxHeightScrollView(Context c) {
            super(c);
        }

        public void setMaxHeightPx(int px) {
            maxHeightPx = px;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, boundedHeightSpec(heightMeasureSpec, maxHeightPx));
        }
    }

    public static final class MaxHeightLinearLayout extends LinearLayout {
        private int maxHeightPx;

        public MaxHeightLinearLayout(Context c) {
            super(c);
        }

        public void setMaxHeightPx(int px) {
            maxHeightPx = px;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, boundedHeightSpec(heightMeasureSpec, maxHeightPx));
        }
    }

    /** 应用对话框窗口尺寸（不调用 show）。 */
    public static void updateDialogLayout(Context c, Dialog d, int widthDp, float widthFraction) {
        Window w = d.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = STYLE == Theme.STYLE_COMIC ? 0.45f : 0.32f;
        lp.gravity = Gravity.CENTER;
        lp.width = Math.min(dp(c, widthDp),
                (int) (c.getResources().getDisplayMetrics().widthPixels * widthFraction));
        lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING;
        w.setAttributes(lp);
        w.setLayout(lp.width, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    public static void showDialog(Context c, Dialog d, int widthDp, float widthFraction) {
        d.setCanceledOnTouchOutside(true);
        d.show();
        updateDialogLayout(c, d, widthDp, widthFraction);
        if (Motion.enabled()) Motion.revealDialog(dialogShell(d));
    }

    /** 取得 Dialog 内容视图根节点，用于入场弹性动画。 */
    public static View dialogShell(Dialog d) {
        if (d == null || d.getWindow() == null) return null;
        View decor = d.getWindow().getDecorView();
        View content = decor.findViewById(android.R.id.content);
        if (content instanceof android.view.ViewGroup && ((android.view.ViewGroup) content).getChildCount() > 0) {
            return ((android.view.ViewGroup) content).getChildAt(0);
        }
        return decor;
    }

    public static void finishDialog(Context c, Dialog d, View shell, int widthDp, float widthFraction) {
        d.setContentView(shell);
        showDialog(c, d, widthDp, widthFraction);
    }

    public static TextView label(Context c, String text, float sp, int color, boolean medium) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (medium) {
            v.setTypeface(medium(c));
        } else if (STYLE == Theme.STYLE_COMIC) {
            v.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        } else {
            v.setTypeface(Typeface.DEFAULT);
        }
        v.setIncludeFontPadding(false);
        v.setFocusable(false);
        return v;
    }

    public static String headerText(String s) {
        return HEADER_UPPER && s != null ? s.toUpperCase(Locale.getDefault()) : (s == null ? "" : s);
    }

    public static TextView sectionTitle(Context c) {
        TextView v = label(c, "", SECTION_TITLE_SP, ON_SURFACE, true);
        if (STYLE == Theme.STYLE_COMIC) {
            v.setTypeface(display(c));
            v.setLetterSpacing(0.02f);
        } else if (STYLE == Theme.STYLE_HYPER) {
            v.setTypeface(medium(c));
            v.setLetterSpacing(-0.01f);
        } else {
            v.setTypeface(medium(c));
        }
        return v;
    }

    /** 分区标题行：左侧可选漫画 "//" 前缀，右侧延伸横线（M3 / Comic）。 */
    public static LinearLayout sectionHeader(Context c, TextView title) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (HEADER_SLASH) {
            TextView slash = label(c, "//", SECTION_TITLE_SP + 1f, PRIMARY, true);
            slash.setTypeface(display(c));
            slash.setLetterSpacing(-0.04f);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.rightMargin = dp(c, 8);
            row.addView(slash, slp);
        }
        row.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        View rule = new View(c);
        rule.setBackgroundColor(HEADER_RULE_COLOR);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                0, Math.max(dp(c, 1), 1), 1f);
        rlp.leftMargin = dp(c, 12);
        rule.setLayoutParams(rlp);
        row.addView(rule);
        return row;
    }

    public static LinearLayout.LayoutParams headerLp(Context c, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, topDp);
        lp.bottomMargin = dp(c, 2);
        return lp;
    }

    /** 卡片内容器（按风格填充 / 描边 / 硬阴影）。 */
    public static LinearLayout card(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(layeredBg(c, SURFACE_CONTAINER, RADIUS_CARD, CARD_BORDER_DP, CARD_BORDER_COLOR,
                CARD_SHADOW_DP, CARD_SHADOW_COLOR));
        int s = dp(c, CARD_SHADOW_DP);
        card.setPadding(dp(c, 16), dp(c, 14), dp(c, 16) + s, dp(c, 16) + s);
        return card;
    }

    public static LinearLayout.LayoutParams cardLp(Context c, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, topDp);
        return lp;
    }

    public static LinearLayout row(Context c, TextView name, View control) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(c, STYLE == Theme.STYLE_HYPER ? 44 : 48));
        name.setMinWidth(dp(c, 56));
        row.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = dp(c, 12);
        row.addView(control, clp);
        return row;
    }

    /** 标签 + 开关行：点击标签或空白区域也能切换开关，符合 Material 3 设置行规范。 */
    public static LinearLayout rowToggle(Context c, TextView name, final Switch sw) {
        LinearLayout row = row(c, name, sw);
        row.setClickable(true);
        row.setFocusable(true);
        noFocusHighlight(row);
        row.setBackground(new RippleDrawable(rippleTint(), null, null));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.performClick();
            }
        });
        return row;
    }

    /** 标签 + 横向可滚动选项行：固定比例分配宽度，避免滚动容器把标签挤成竖排。 */
    public static LinearLayout rowScrollable(Context c, TextView name, View control) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(c, STYLE == Theme.STYLE_HYPER ? 44 : 48));
        name.setMinWidth(dp(c, 64));
        row.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0.85f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        clp.leftMargin = dp(c, 8);
        row.addView(control, clp);
        return row;
    }

    /** 小字段标签（Personality / Accent 等）。 */
    public static TextView fieldLabel(Context c) {
        TextView v = label(c, "", STYLE == Theme.STYLE_MD3 ? 13f : 12.5f, ON_SURFACE_VARIANT, true);
        if (STYLE == Theme.STYLE_COMIC) {
            v.setTypeface(display(c));
            v.setLetterSpacing(0.05f);
        } else if (STYLE == Theme.STYLE_HYPER) {
            v.setTypeface(medium(c));
        } else {
            v.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        }
        return v;
    }

    /** 可点击文本控件：在 dispatchTouchEvent 注入弹性按压，不占用 setOnTouchListener。 */
    public static class PressTextView extends TextView {
        public PressTextView(Context c) {
            super(c);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            Motion.onTouch(this, ev);
            return super.dispatchTouchEvent(ev);
        }
    }

    /** 可点击布局容器：用于双栏设置左侧导航项，按压动效与 PressTextView 一致。 */
    public static class PressLinearLayout extends LinearLayout {
        public PressLinearLayout(Context c) {
            super(c);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            Motion.onTouch(this, ev);
            return super.dispatchTouchEvent(ev);
        }
    }

    /** 双栏设置左侧导航区背景：Comic 透明以共享外壳纸张网点，避免底纹断层与硬边。 */
    public static Drawable navPanelBg(Context c) {
        if (STYLE == Theme.STYLE_COMIC) return new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT);
        if (STYLE == Theme.STYLE_HYPER) return rounded(c, SURFACE_CONTAINER_HIGHEST, 0);
        return rounded(c, SURFACE_CONTAINER_LOW, 0);
    }

    /** Comic 风格左侧导航不额外显示竖条，选中态由漫画黄底 + 墨线描边表达。 */
    public static boolean navShowSelectionBar() {
        return STYLE != Theme.STYLE_COMIC;
    }

    /** 双栏设置中缝分隔线颜色与宽度（Comic 为粗墨线）。 */
    public static int navDividerColor() {
        return STYLE == Theme.STYLE_COMIC ? OUTLINE : OUTLINE_VARIANT;
    }

    public static int navDividerDp(Context c) {
        return dp(c, STYLE == Theme.STYLE_COMIC ? 3 : 1);
    }

    /** 左侧导航项选中背景：浅色强调表面（保证深色文字可读），Comic 用漫画黄底。 */
    public static int navSelectedBg() {
        if (STYLE == Theme.STYLE_COMIC) return PRIMARY_CONTAINER;
        if (STYLE == Theme.STYLE_HYPER) return Theme.mix(SURFACE_CONTAINER_LOWEST, PRIMARY, 0.13f);
        return Theme.mix(SURFACE, PRIMARY, 0.22f);
    }

    /** 左侧导航项选中文字颜色，与 navSelectedBg() 配对保证高对比度。 */
    public static int navSelectedTextColor() {
        return STYLE == Theme.STYLE_COMIC ? ON_PRIMARY_CONTAINER : ON_SURFACE;
    }

    /** 左侧导航项背景：选中态按风格给出主色容器 / 墨线 / 硬阴影。 */
    public static Drawable navItemBg(Context c, boolean selected) {
        int radius = STYLE == Theme.STYLE_COMIC ? 2 : (STYLE == Theme.STYLE_HYPER ? 8 : 20);
        if (!selected) {
            return STYLE == Theme.STYLE_COMIC
                    ? rounded(c, SURFACE_CONTAINER_LOW, radius)
                    : rounded(c, Color.TRANSPARENT, radius);
        }
        int stroke = STYLE == Theme.STYLE_COMIC ? 2 : 0;
        int shadow = STYLE == Theme.STYLE_COMIC ? 2 : 0;
        return layeredBg(c, navSelectedBg(), radius, stroke, OUTLINE, shadow, CARD_SHADOW_COLOR);
    }

    /** 风格选择卡片背景（选中：主色描边；Comic 带硬阴影）。 */
    public static Drawable optionCardBg(Context c, boolean selected) {
        int fill = SURFACE_CONTAINER_LOWEST;
        int bd = selected ? 2 : 1;
        int borderColor = selected ? PRIMARY : OUTLINE_VARIANT;
        int shadow = 0;
        if (STYLE == Theme.STYLE_COMIC) {
            fill = SURFACE_CONTAINER_LOW;
            bd = selected ? 3 : 2;
            borderColor = selected ? PRIMARY : 0xFFB8B0A0;
            shadow = selected ? 4 : 2;
        }
        return layeredBg(c, fill, optionCardRadiusDp(), bd, borderColor, shadow, CARD_SHADOW_COLOR);
    }

    /** 风格选项卡片圆角：按三套 UI 规范收敛，避免大圆角裁切内部预览缩略图。 */
    public static int optionCardRadiusDp() {
        if (STYLE == Theme.STYLE_COMIC) return 2;
        if (STYLE == Theme.STYLE_HYPER) return 10;
        return 16;
    }

    public static int optionCardShadowPadPx(Context c) {
        return STYLE == Theme.STYLE_COMIC ? dp(c, 4) : 0;
    }

    public static TextView chip(Context c, String text, boolean selected, float sp) {
        TextView v = new PressTextView(c);
        v.setText(text);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setClickable(true);
        v.setFocusable(true);
        int sh = dp(c, CHIP_SHADOW_DP);
        if (STYLE == Theme.STYLE_HYPER) {
            v.setMinHeight(dp(c, 32));
            v.setPadding(dp(c, 12), dp(c, 6), dp(c, 12) + sh, dp(c, 6) + sh);
        } else if (STYLE == Theme.STYLE_COMIC) {
            v.setMinHeight(dp(c, 36));
            v.setPadding(dp(c, 14), dp(c, 7), dp(c, 14) + sh, dp(c, 7) + sh);
        } else {
            v.setMinHeight(dp(c, 40));
            v.setPadding(dp(c, 18), dp(c, 9), dp(c, 18) + sh, dp(c, 9) + sh);
        }
        styleChip(v, selected, sp);
        return v;
    }

    private static Drawable.ConstantState[] chipBgStates;
    private static Context chipStateContext;
    private static int chipStateSignature;

    private static int chipSignature() {
        return ((STYLE * 31 + CHIP_SEL_BG) * 31 + CHIP_UNSEL_BG) * 31 + CHIP_SHADOW_DP;
    }

    private static Drawable chipBackground(Context c, boolean selected) {
        int sig = chipSignature();
        if (chipBgStates == null || chipStateContext != c || chipStateSignature != sig) {
            Drawable.ConstantState[] states = new Drawable.ConstantState[2];
            for (int i = 0; i < 2; i++) {
                boolean sel = i == 1;
                int fill = sel ? CHIP_SEL_BG : CHIP_UNSEL_BG;
                int bd = sel ? CHIP_SEL_BORDER_DP : CHIP_UNSEL_BORDER_DP;
                Drawable d = layeredBg(c, fill, RADIUS_CHIP, bd, CHIP_BORDER_COLOR, CHIP_SHADOW_DP, CARD_SHADOW_COLOR);
                states[i] = d == null ? null : d.getConstantState();
            }
            chipBgStates = states;
            chipStateContext = c;
            chipStateSignature = sig;
        }
        Drawable.ConstantState st = chipBgStates[selected ? 1 : 0];
        if (st == null) {
            int fill = selected ? CHIP_SEL_BG : CHIP_UNSEL_BG;
            int bd = selected ? CHIP_SEL_BORDER_DP : CHIP_UNSEL_BORDER_DP;
            return layeredBg(c, fill, RADIUS_CHIP, bd, CHIP_BORDER_COLOR, CHIP_SHADOW_DP, CARD_SHADOW_COLOR);
        }
        Drawable bg = st.newDrawable(c.getResources());
        if (bg == null) return null;
        return bg.mutate();
    }

    public static void styleChip(TextView v, boolean selected, float sp) {
        if (v == null) return;
        Context c = v.getContext();
        int fill = selected ? CHIP_SEL_BG : CHIP_UNSEL_BG;
        int fg = selected ? CHIP_SEL_FG : CHIP_UNSEL_FG;
        int bd = selected ? CHIP_SEL_BORDER_DP : CHIP_UNSEL_BORDER_DP;
        Drawable bg = chipBackground(c, selected);
        if (bg == null) bg = layeredBg(c, fill, RADIUS_CHIP, bd, CHIP_BORDER_COLOR, CHIP_SHADOW_DP, CARD_SHADOW_COLOR);
        applyRippleBg(v, bg, RADIUS_CHIP);
        v.setTextColor(fg);
        if (STYLE == Theme.STYLE_COMIC) {
            v.setTypeface(display(c));
            v.setAllCaps(true);
            v.setLetterSpacing(0.03f);
        } else {
            v.setTypeface(medium(c));
            v.setAllCaps(false);
            v.setLetterSpacing(0f);
        }
        v.setTextSize(sp);
    }

    public static TextView button(Context c, String text, int style, float sp) {
        TextView v = new PressTextView(c);
        v.setText(text);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setClickable(true);
        v.setFocusable(true);
        int sh = dp(c, BUTTON_SHADOW_DP);
        if (STYLE == Theme.STYLE_HYPER) {
            v.setMinHeight(dp(c, 36));
            v.setPadding(dp(c, 14), dp(c, 8), dp(c, 14) + sh, dp(c, 8) + sh);
        } else if (STYLE == Theme.STYLE_COMIC) {
            v.setMinHeight(dp(c, 38));
            v.setPadding(dp(c, 16), dp(c, 9), dp(c, 16) + sh, dp(c, 9) + sh);
        } else {
            v.setMinHeight(dp(c, 40));
            v.setPadding(dp(c, 22), dp(c, 10), dp(c, 22) + sh, dp(c, 10) + sh);
        }
        styleButton(v, style, sp);
        return v;
    }

    public static void styleButton(TextView v, int style, float sp) {
        if (v == null) return;
        Context c = v.getContext();
        int fill;
        int fg;
        int bd = 0;
        int sh = 0;
        int borderColor = BUTTON_BORDER_COLOR;
        if (style == BUTTON_FILLED) {
            fill = PRIMARY;
            fg = ON_PRIMARY;
            if (STYLE == Theme.STYLE_COMIC) {
                bd = BUTTON_BORDER_DP;
                sh = BUTTON_SHADOW_DP;
            }
        } else if (style == BUTTON_TONAL) {
            fill = SECONDARY_CONTAINER;
            fg = ON_SECONDARY_CONTAINER;
            if (STYLE == Theme.STYLE_COMIC) {
                bd = BUTTON_BORDER_DP;
                sh = BUTTON_SHADOW_DP;
            }
        } else if (style == BUTTON_OUTLINED) {
            fill = STYLE == Theme.STYLE_HYPER ? 0xFFFFFFFF : Color.TRANSPARENT;
            fg = STYLE == Theme.STYLE_COMIC ? ON_SURFACE : PRIMARY;
            bd = STYLE == Theme.STYLE_COMIC ? BUTTON_BORDER_DP : 1;
            sh = STYLE == Theme.STYLE_COMIC ? BUTTON_SHADOW_DP : 0;
        } else {
            fill = Color.TRANSPARENT;
            fg = PRIMARY;
        }
        Drawable bg;
        if (bd == 0 && sh == 0 && fill == Color.TRANSPARENT) {
            bg = null;
        } else {
            bg = layeredBg(c, fill, RADIUS_BUTTON, bd, borderColor, sh, CARD_SHADOW_COLOR);
        }
        applyRippleBg(v, bg, RADIUS_BUTTON);
        v.setTextColor(fg);
        if (STYLE == Theme.STYLE_COMIC) {
            v.setTypeface(display(c));
            v.setAllCaps(true);
            v.setLetterSpacing(0.04f);
        } else {
            v.setTypeface(medium(c));
            v.setAllCaps(false);
            v.setLetterSpacing(0f);
        }
        v.setTextSize(sp);
    }

    public static Drawable editTextBg(Context c) {
        StateListDrawable s = new StateListDrawable();
        int bd = STYLE == Theme.STYLE_MD3 ? 0 : 1;
        s.addState(new int[]{android.R.attr.state_focused},
                layeredBg(c, SURFACE_CONTAINER_LOWEST, RADIUS_INPUT, 2, PRIMARY, 0, 0));
        s.addState(new int[]{},
                layeredBg(c, STYLE == Theme.STYLE_MD3 ? SURFACE_CONTAINER_HIGHEST : SURFACE_CONTAINER_LOWEST,
                        RADIUS_INPUT, bd, OUTLINE_VARIANT, 0, 0));
        return s;
    }

    public static SeekBar slider(Context c, int max, int progress) {
        SeekBar bar = new SeekBar(c);
        bar.setMax(max);
        bar.setSplitTrack(false);
        int trackColor = STYLE == Theme.STYLE_HYPER ? 0xFFE5E7EB : OUTLINE_VARIANT;
        GradientDrawable trackBg = rounded(c, trackColor, 2);
        GradientDrawable trackFill = rounded(c, PRIMARY, 2);
        ClipDrawable clip = new ClipDrawable(trackFill, Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{trackBg, clip});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        int insetV = dp(c, 8);
        layers.setLayerInset(0, 0, insetV, 0, insetV);
        layers.setLayerInset(1, 0, insetV, 0, insetV);
        bar.setProgressDrawable(layers);
        int thumbSize;
        GradientDrawable thumb;
        if (STYLE == Theme.STYLE_COMIC) {
            thumbSize = 18;
            thumb = rounded(c, SURFACE_CONTAINER_LOWEST, 1, OUTLINE, 2);
        } else if (STYLE == Theme.STYLE_HYPER) {
            thumbSize = 18;
            thumb = oval(c, 0xFFFFFFFF);
            thumb.setStroke(dp(c, 2), PRIMARY);
        } else {
            thumbSize = 20;
            thumb = oval(c, PRIMARY);
        }
        thumb.setSize(dp(c, thumbSize), dp(c, thumbSize));
        bar.setThumb(thumb);
        bar.setThumbOffset(-dp(c, thumbSize / 2));
        bar.setProgress(progress);
        bar.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        noFocusHighlight(bar);
        return bar;
    }

    // ------------------------------------------------------------------ 自绘控件

    public static final class CloseIconView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        public CloseIconView(Context c) {
            super(c);
            setClickable(true);
            setFocusable(true);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(c, STYLE == Theme.STYLE_COMIC ? 2.5f : 2f));
            p.setColor(STYLE == Theme.STYLE_COMIC ? ON_SURFACE : ON_SURFACE_VARIANT);
            if (STYLE == Theme.STYLE_COMIC) {
                setBackground(layeredBg(c, SURFACE_CONTAINER, RADIUS_CHIP, 2, OUTLINE, 2, CARD_SHADOW_COLOR));
                setPadding(0, 0, dp(c, 2), dp(c, 2));
            } else {
                applyCircleRipple(this, 0x00000000, 0, 0f);
            }
            setContentDescription("Close");
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            Motion.onTouch(this, ev);
            return super.dispatchTouchEvent(ev);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float sh = STYLE == Theme.STYLE_COMIC ? dp(getContext(), 2) : 0;
            float cx = (getWidth() - sh) * 0.5f;
            float cy = (getHeight() - sh) * 0.5f;
            float r = dp(getContext(), 8);
            canvas.drawLine(cx - r, cy - r, cx + r, cy + r, p);
            canvas.drawLine(cx - r, cy + r, cx + r, cy - r, p);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            if (STYLE != Theme.STYLE_COMIC) {
                p.setColor(isPressed() ? ON_SURFACE : ON_SURFACE_VARIANT);
                invalidate();
            }
        }
    }

    /** 三种风格各自的开关：M3 胶囊 / Hyper Tailwind 小开关 / Comic 墨线方开关（带硬阴影）。 */
    public static final class Switch extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pressBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint check = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path trackPath = new Path();
        private final RectF trackRect = new RectF();
        private boolean checked;
        private float anim;
        private ValueAnimator animator;
        private OnCheckedChangeListener listener;

        public interface OnCheckedChangeListener {
            void onCheckedChanged(Switch view, boolean isChecked);
        }

        public Switch(Context c, boolean checked) {
            super(c);
            this.checked = checked;
            this.anim = checked ? 1f : 0f;
            setClickable(true);
            setFocusable(true);
            pressBg.setColor(0);
            stroke.setStyle(Paint.Style.STROKE);
            check.setStyle(Paint.Style.STROKE);
            check.setStrokeCap(Paint.Cap.ROUND);
            check.setStrokeWidth(dp(c, 1.8f));
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    setChecked(!Switch.this.checked);
                }
            });
            noFocusHighlight(this);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            Motion.onTouch(this, ev);
            return super.dispatchTouchEvent(ev);
        }

        public Switch(Context c, AttributeSet attrs) {
            this(c, false);
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean value) {
            if (checked == value) return;
            checked = value;
            animateTo(value ? 1f : 0f);
            if (listener != null) listener.onCheckedChanged(this, checked);
        }

        public void setCheckedSilently(boolean value) {
            if (checked == value) return;
            checked = value;
            if (animator != null) animator.cancel();
            anim = checked ? 1f : 0f;
            invalidate();
        }

        public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            listener = l;
        }

        private void animateTo(float target) {
            float start = anim;
            if (animator != null) animator.cancel();
            anim = start;
            // 开关滑动是基础交互反馈，不受「灵动视效」开关影响；未布局时直接落位。
            if (!isLaidOut()) {
                anim = target;
                invalidate();
                return;
            }
            animator = ValueAnimator.ofFloat(start, target);
            animator.setDuration(210L);
            animator.setInterpolator(new DecelerateInterpolator(1.25f));
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    anim = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator a) {
                    anim = target;
                    invalidate();
                }

                @Override
                public void onAnimationCancel(Animator a) {
                    anim = target;
                    invalidate();
                }
            });
            animator.start();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            Context c = getContext();
            // 视觉轨道保持规范尺寸，View 扩展到 48dp 最小触摸目标。
            if (STYLE == Theme.STYLE_HYPER) {
                setMeasuredDimension(dp(c, 52), dp(c, 48));
            } else if (STYLE == Theme.STYLE_COMIC) {
                setMeasuredDimension(dp(c, 60), dp(c, 48));
            } else {
                setMeasuredDimension(dp(c, 56), dp(c, 48));
            }
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Context c = getContext();
            float w = getWidth();
            float h = getHeight();
            float t = Math.max(0f, Math.min(1f, anim));
            if (STYLE == Theme.STYLE_HYPER) {
                float tw = dp(c, 44);
                float th = dp(c, 24);
                float left = (w - tw) * 0.5f;
                float top = (h - th) * 0.5f;
                float r = th * 0.5f;
                float cx = left + dp(c, 12) + dp(c, 20) * t;
                trackRect.set(left, top, left + tw, top + th);
                trackPath.reset();
                trackPath.addRoundRect(trackRect, r, r, Path.Direction.CW);
                track.setColor(Theme.mix(0xFFE5E7EB, PRIMARY, t));
                canvas.drawPath(trackPath, track);
                stroke.setStrokeWidth(dp(c, 1));
                stroke.setColor((OUTLINE_VARIANT & 0x00FFFFFF) | 0x38000000);
                canvas.drawPath(trackPath, stroke);
                if (isPressed()) {
                    // 以 thumb 为中心的柔和态层，裁剪在 View 内，不越界、不染灰 thumb。
                    pressBg.setColor((PRIMARY & 0x00FFFFFF) | 0x1F000000);
                    canvas.save();
                    canvas.clipRect(0, 0, w, h);
                    canvas.drawCircle(cx, top + r, dp(c, 16), pressBg);
                    canvas.restore();
                }
                thumb.setColor(0xFFFFFFFF);
                canvas.drawCircle(cx, top + r, dp(c, 10), thumb);
                stroke.setStrokeWidth(dp(c, 1));
                stroke.setColor(0x2B000000);
                canvas.drawCircle(cx, top + r, dp(c, 10), stroke);
                return;
            }
            if (STYLE == Theme.STYLE_COMIC) {
                float tw = dp(c, 50);
                float th = dp(c, 28);
                float sh = dp(c, 3);
                float left = (w - tw - sh) * 0.5f;
                float top = (h - th - sh) * 0.5f;
                // 硬阴影
                track.setColor(CARD_SHADOW_COLOR);
                canvas.drawRect(left + sh, top + sh, left + tw + sh, top + th + sh, track);
                // 轨道：整体颜色插值，无中途跳变
                int trackColor = Theme.mix(SURFACE_CONTAINER_LOWEST, PRIMARY, t);
                track.setColor(trackColor);
                canvas.drawRect(left, top, left + tw, top + th, track);
                stroke.setStrokeWidth(dp(c, 2.2f));
                stroke.setColor(ON_SURFACE);
                canvas.drawRect(left, top, left + tw, top + th, stroke);
                // 方形滑块
                float ks = dp(c, 18);
                float kx = left + dp(c, 4) + (tw - dp(c, 8) - ks) * t;
                float ky = top + (th - ks) * 0.5f;
                thumb.setColor(Theme.mix(SURFACE_CONTAINER, 0xFFFFFFFF, t));
                canvas.drawRect(kx, ky, kx + ks, ky + ks, thumb);
                stroke.setStrokeWidth(dp(c, 2f));
                stroke.setColor(ON_SURFACE);
                canvas.drawRect(kx, ky, kx + ks, ky + ks, stroke);
                if (t > 0.5f) {
                    check.setColor((ON_SURFACE & 0x00FFFFFF)
                            | (((int) ((t - 0.5f) * 2f * 255)) << 24));
                    canvas.drawLine(kx + ks * 0.26f, ky + ks * 0.52f, kx + ks * 0.44f, ky + ks * 0.70f, check);
                    canvas.drawLine(kx + ks * 0.44f, ky + ks * 0.70f, kx + ks * 0.76f, ky + ks * 0.30f, check);
                }
                return;
            }
            // Material 3：52×32 规范轨道、24→28 thumb；开态无描边，关态 1dp outline 平滑淡出
            float tw = dp(c, 52);
            float th = dp(c, 32);
            float left = (w - tw) * 0.5f;
            float cy = h * 0.5f;
            float r = th * 0.5f;
            float top = cy - r;
            float tx = left + dp(c, 16) + dp(c, 20) * t;
            trackRect.set(left, top, left + tw, top + th);
            trackPath.reset();
            trackPath.addRoundRect(trackRect, r, r, Path.Direction.CW);
            track.setColor(Theme.mix(SURFACE_CONTAINER_HIGHEST, PRIMARY, t));
            canvas.drawPath(trackPath, track);
            if (t < 0.999f) {
                stroke.setStrokeWidth(dp(c, 1));
                stroke.setColor((OUTLINE & 0x00FFFFFF) | (((int) ((1f - t) * 255)) << 24));
                canvas.drawPath(trackPath, stroke);
            }
            if (isPressed()) {
                // M3 state layer：以 thumb 为中心的 40dp 圆，裁剪在 View 内、位于 thumb 下方。
                pressBg.setColor((PRIMARY & 0x00FFFFFF) | 0x1F000000);
                canvas.save();
                canvas.clipRect(0, 0, w, h);
                canvas.drawCircle(tx, cy, dp(c, 20), pressBg);
                canvas.restore();
            }
            float td = dp(c, 24) + dp(c, 4) * t;
            thumb.setColor(Theme.mix(OUTLINE, ON_PRIMARY, t));
            // M3 规范 thumb 1dp elevation，让白色滑块温和浮起而非硬贴在轨道上。
            if (t > 0.5f) {
                thumb.setShadowLayer(dp(c, 1.4f), 0, dp(c, 0.6f),
                        (ON_SURFACE & 0x00FFFFFF) | 0x2E000000);
            } else {
                thumb.setShadowLayer(0, 0, 0, 0);
            }
            canvas.drawCircle(tx, cy, td * 0.5f, thumb);
            thumb.setShadowLayer(0, 0, 0, 0);
        }
    }

    /** 选中卡片左上角角标：M3 圆形 / Comic 红方章（墨线 + 硬阴影）/ Hyper 圆形。 */
    public static final class CheckBadgeView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);

        public CheckBadgeView(Context c) {
            super(c);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            mark.setStyle(Paint.Style.STROKE);
            mark.setStrokeCap(Paint.Cap.ROUND);
        }

        private float d(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            if (STYLE == Theme.STYLE_COMIC) {
                setMeasuredDimension(Math.round(d(28)), Math.round(d(28)));
            } else {
                setMeasuredDimension(Math.round(d(26)), Math.round(d(26)));
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float cx = w * 0.5f;
            float cy = w * 0.5f;
            int accent = PRIMARY;
            int fg = ON_PRIMARY;
            if (STYLE == Theme.STYLE_COMIC) {
                float s = d(20);
                float sh = d(3);
                float left = d(1);
                float top = d(1);
                fill.setColor(0xFF141414);
                canvas.drawRect(left + sh, top + sh, left + s + sh, top + s + sh, fill);
                fill.setColor(accent);
                canvas.drawRect(left, top, left + s, top + s, fill);
                stroke.setColor(0xFF141414);
                stroke.setStrokeWidth(d(2));
                canvas.drawRect(left, top, left + s, top + s, stroke);
                mark.setColor(fg);
                mark.setStrokeWidth(d(2));
                cx = left + s * 0.5f;
                cy = top + s * 0.5f;
            } else {
                fill.setColor(accent);
                canvas.drawCircle(cx, cy, d(12), fill);
                if (STYLE == Theme.STYLE_HYPER) {
                    stroke.setColor(0xFFFFFFFF);
                    stroke.setStrokeWidth(d(2));
                    canvas.drawCircle(cx, cy, d(12), stroke);
                }
                mark.setColor(fg);
                mark.setStrokeWidth(d(2));
            }
            canvas.drawLine(cx - d(4.5f), cy, cx - d(1.2f), cy + d(3.2f), mark);
            canvas.drawLine(cx - d(1.2f), cy + d(3.2f), cx + d(4.5f), cy - d(3.2f), mark);
        }
    }

    /** 强调色选择：M3 圆形色球 / Hyper 小圆点 / Comic 方块（墨线 + 硬阴影，墨色为斜切半黑）。 */
    public static final class AccentDotView extends View {
        private final int color;
        private final boolean selected;
        private float sizeDp = -1f;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public AccentDotView(Context c, int color, boolean selected) {
            super(c);
            this.color = color;
            this.selected = selected;
            setClickable(true);
            setFocusable(true);
            stroke.setStyle(Paint.Style.STROKE);
            mark.setStyle(Paint.Style.STROKE);
            mark.setStrokeCap(Paint.Cap.ROUND);
            mark.setStrokeWidth(d(2.2f));
            noFocusHighlight(this);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            Motion.onTouch(this, ev);
            return super.dispatchTouchEvent(ev);
        }

        private float d(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        public void setSizeDp(float v) {
            sizeDp = v;
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int sx = sizeDp > 0f ? Math.round(sizeDp)
                    : (STYLE == Theme.STYLE_COMIC ? 48 : (STYLE == Theme.STYLE_HYPER ? 40 : 46));
            setMeasuredDimension(Math.round(d(sx)), Math.round(d(sx)));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            if (STYLE == Theme.STYLE_COMIC) {
                float s = Math.max(d(16), w - d(7));
                float left = d(1);
                float top = d(1);
                float sh = d(4);
                fill.setColor(0xFF141414);
                canvas.drawRect(left + sh, top + sh, left + s + sh, top + s + sh, fill);
                boolean ink = color == 0xFF141414;
                if (ink) {
                    fill.setColor(0xFFFDF9EF);
                    canvas.drawRect(left, top, left + s, top + s, fill);
                    fill.setColor(0xFF141414);
                    path.reset();
                    path.moveTo(left, top);
                    path.lineTo(left + s, top);
                    path.lineTo(left, top + s);
                    path.close();
                    canvas.drawPath(path, fill);
                } else {
                    fill.setColor(color);
                    canvas.drawRect(left, top, left + s, top + s, fill);
                }
                stroke.setColor(0xFF141414);
                stroke.setStrokeWidth(d(2.5f));
                canvas.drawRect(left, top, left + s, top + s, stroke);
                if (selected) {
                    float cx = left + s * 0.5f;
                    float cy = top + s * 0.5f;
                    if (ink) {
                        // 半黑半纸底：先画墨色光晕再画白色对勾，保证两半都清晰
                        mark.setColor(0xFF141414);
                        mark.setStrokeWidth(d(4.6f));
                        canvas.drawLine(cx - d(6), cy, cx - d(1.5f), cy + d(4.5f), mark);
                        canvas.drawLine(cx - d(1.5f), cy + d(4.5f), cx + d(6.5f), cy - d(4.5f), mark);
                    }
                    mark.setColor(ink ? 0xFFFFFFFF : Theme.contrastOn(color));
                    mark.setStrokeWidth(d(2.2f));
                    canvas.drawLine(cx - d(6), cy, cx - d(1.5f), cy + d(4.5f), mark);
                    canvas.drawLine(cx - d(1.5f), cy + d(4.5f), cx + d(6.5f), cy - d(4.5f), mark);
                }
                return;
            }
            float cx = w * 0.5f;
            float cy = w * 0.5f;
            float r = Math.max(d(8), w * 0.5f - d(1.5f));
            fill.setColor(color);
            canvas.drawCircle(cx, cy, r, fill);
            stroke.setStrokeWidth(d(1.5f));
            stroke.setColor(Theme.mix(color, 0xFF000000, 0.35f));
            canvas.drawCircle(cx, cy, r, stroke);
            if (selected) {
                mark.setColor(Theme.contrastOn(color));
                canvas.drawLine(cx - d(6), cy, cx - d(1.5f), cy + d(4.5f), mark);
                canvas.drawLine(cx - d(1.5f), cy + d(4.5f), cx + d(6.5f), cy - d(4.5f), mark);
            }
        }
    }

    /**
     * 风格预览缩略图（按参考图重绘）：
     * - Classic / Clean Material 3：浅蓝底 + 白色圆角卡片（柔阴影）+ 蓝色方块 + 深蓝 / 灰蓝条
     * - Manga / Inked comic panels：米色方格纸 + 墨线粗框面板（黑硬阴影）+ 砖红方块 + 黑/灰条 + 红色 /// 笔触
     * - Hyper UI：浅灰底 + 白色细边卡片 + accent 方块 + 深灰/浅灰条 + accent 小按钮
     */
    public static final class StylePreviewView extends View {
        private final int style;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path clip = new Path();

        public StylePreviewView(Context c, int style) {
            super(c);
            this.style = style;
            setFocusable(false);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            final float radiusPx = dp(c, STYLE == Theme.STYLE_COMIC ? 2
                    : (STYLE == Theme.STYLE_HYPER ? 8 : 10));
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    int w = view.getWidth(), h = view.getHeight();
                    if (w > 0 && h > 0) outline.setRoundRect(0, 0, w, h, radiusPx);
                    else outline.setEmpty();
                }
            });
            setClipToOutline(true);
        }

        private float d(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            rect.set(0, 0, w, h);
            clip.reset();
            clip.addRect(rect, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            if (style == Theme.STYLE_COMIC) {
                drawComic(canvas, w, h);
            } else if (style == Theme.STYLE_HYPER) {
                drawHyper(canvas, w, h);
            } else {
                drawMaterial(canvas, w, h);
            }
            canvas.restore();
        }

        private void drawMaterial(Canvas canvas, int w, int h) {
            fill.setColor(0xFFE6EDF5);
            canvas.drawRect(0, 0, w, h, fill);
            float l = w * 0.13f, r = w * 0.87f;
            float t = h * 0.20f, b = h * 0.72f;
            float rad = d(10);
            // 柔阴影（两层半透明圆角矩形）
            soft.setColor(0x140F172A);
            canvas.drawRoundRect(l, t + d(1), r, b + d(3), rad, rad, soft);
            soft.setColor(0x1F0F172A);
            canvas.drawRoundRect(l + d(1), t + d(2), r - d(1), b + d(2), rad, rad, soft);
            fill.setColor(0xFFFFFFFF);
            canvas.drawRoundRect(l, t, r, b, rad, rad, fill);
            float sq = Math.min(w * 0.19f, h * 0.34f);
            float sx = l + w * 0.07f;
            float sy = t + (b - t - sq) * 0.5f;
            fill.setColor(0xFF5B7CFA);
            canvas.drawRoundRect(sx, sy, sx + sq, sy + sq, d(4), d(4), fill);
            float bx = sx + sq + w * 0.06f;
            float bw = r - w * 0.06f - bx;
            float by = t + (b - t) * 0.34f;
            fill.setColor(0xFF28324A);
            canvas.drawRoundRect(bx, by, bx + bw, by + d(4.5f), d(2), d(2), fill);
            fill.setColor(0xFFA9B6D3);
            canvas.drawRoundRect(bx, by + d(9), bx + bw * 0.78f, by + d(12.5f), d(2), d(2), fill);
        }

        private void drawComic(Canvas canvas, int w, int h) {
            fill.setColor(0xFFF6F0E3);
            canvas.drawRect(0, 0, w, h, fill);
            // 方格纸
            stroke.setColor(0xFFE8DFCB);
            stroke.setStrokeWidth(Math.max(1f, d(0.6f)));
            float step = d(9);
            for (float x = step; x < w; x += step) {
                canvas.drawLine(x, 0, x, h, stroke);
            }
            for (float y = step; y < h; y += step) {
                canvas.drawLine(0, y, w, y, stroke);
            }
            float l = w * 0.11f, r = w * 0.89f;
            float t = h * 0.18f, b = h * 0.70f;
            float off = d(3);
            // 硬阴影
            fill.setColor(0xFF141414);
            canvas.drawRect(l + off, t + off, r + off, b + off, fill);
            // 纸面板
            fill.setColor(0xFFFFFDF6);
            canvas.drawRect(l, t, r, b, fill);
            stroke.setColor(0xFF141414);
            stroke.setStrokeWidth(d(2.4f));
            canvas.drawRect(l, t, r, b, stroke);
            // 砖红方块（墨线）
            float sq = Math.min(w * 0.17f, h * 0.30f);
            float sx = l + d(8);
            float sy = t + d(8);
            fill.setColor(0xFF9C4B45);
            canvas.drawRect(sx, sy, sx + sq, sy + sq, fill);
            stroke.setStrokeWidth(d(1.8f));
            stroke.setColor(0xFF141414);
            canvas.drawRect(sx, sy, sx + sq, sy + sq, stroke);
            // 黑条 / 灰条
            float bx = sx + sq + d(7);
            float bw = Math.max(d(10), r - d(8) - bx);
            fill.setColor(0xFF141414);
            canvas.drawRect(bx, sy + d(2), bx + bw, sy + d(6.5f), fill);
            fill.setColor(0xFF8E8E8E);
            canvas.drawRect(bx, sy + d(11), bx + bw * 0.82f, sy + d(14.5f), fill);
            // 红色 /// 笔触
            stroke.setColor(0xFFD8202A);
            stroke.setStrokeWidth(d(1.8f));
            float mx = r - d(16);
            float my = t + d(4);
            for (int i = 0; i < 3; i++) {
                float ox = mx + i * d(4);
                canvas.drawLine(ox, my + d(5), ox + d(3.5f), my, stroke);
            }
        }

        private void drawHyper(Canvas canvas, int w, int h) {
            fill.setColor(0xFFF3F4F6);
            canvas.drawRect(0, 0, w, h, fill);
            float l = w * 0.12f, r = w * 0.88f;
            float t = h * 0.16f, b = h * 0.78f;
            soft.setColor(0x14000000);
            canvas.drawRoundRect(l, t + d(1.5f), r, b + d(2), d(6), d(6), soft);
            fill.setColor(0xFFFFFFFF);
            canvas.drawRoundRect(l, t, r, b, d(6), d(6), fill);
            stroke.setColor(0xFFE5E7EB);
            stroke.setStrokeWidth(d(1));
            canvas.drawRoundRect(l, t, r, b, d(6), d(6), stroke);
            float sq = Math.min(w * 0.17f, h * 0.28f);
            float sx = l + d(8);
            float sy = t + d(7);
            fill.setColor(accentOfHyper());
            canvas.drawRoundRect(sx, sy, sx + sq, sy + sq, d(4), d(4), fill);
            float bx = sx + sq + d(7);
            float bw = Math.max(d(10), r - d(8) - bx);
            fill.setColor(0xFF111827);
            canvas.drawRoundRect(bx, sy + d(2), bx + bw, sy + d(6), d(1.5f), d(1.5f), fill);
            fill.setColor(0xFF9CA3AF);
            canvas.drawRoundRect(bx, sy + d(10), bx + bw * 0.8f, sy + d(13.5f), d(1.5f), d(1.5f), fill);
            // 底部按钮条
            float by = b - d(14);
            fill.setColor(accentOfHyper());
            canvas.drawRoundRect(l + d(7), by, l + d(7) + w * 0.26f, by + d(8), d(4), d(4), fill);
            stroke.setColor(0xFFD1D5DB);
            stroke.setStrokeWidth(d(1));
            canvas.drawRoundRect(l + d(7) + w * 0.26f + d(5), by, l + d(7) + w * 0.42f, by + d(8), d(4), d(4), stroke);
        }

        private int accentOfHyper() {
            return Theme.accentColor(Theme.STYLE_HYPER, Theme.accentIndex());
        }
    }

    /** 纸张 Drawable：底色 + 网点（halftone）/ 方格 + 圆角裁剪 + 可叠加描边。 */
    public static final class PaperDrawable extends Drawable {
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float radius;
        private final float pitch;
        private final float borderWidth;
        private final int bgColor;
        private final int dotColor;
        private final int borderColor;
        private final boolean grid;
        private final Path path = new Path();
        private final RectF rect = new RectF();

        public PaperDrawable(int bgColor, int dotColor, float radiusPx, float pitchPx, boolean grid,
                             float borderWidth, int borderColor) {
            this.bgColor = bgColor;
            this.dotColor = dotColor;
            this.radius = radiusPx;
            this.pitch = pitchPx;
            this.grid = grid;
            this.borderWidth = borderWidth;
            this.borderColor = borderColor;
            border.setStyle(Paint.Style.STROKE);
        }

        @Override
        public void draw(Canvas canvas) {
            rect.set(getBounds());
            path.reset();
            path.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(path);
            bg.setColor(bgColor);
            canvas.drawRect(rect, bg);
            if (dotColor != 0 && pitch > 0f) {
                dot.setColor(dotColor);
                if (grid) {
                    dot.setStyle(Paint.Style.STROKE);
                    dot.setStrokeWidth(Math.max(1f, pitch * 0.06f));
                    for (float x = pitch; x < rect.width(); x += pitch) {
                        canvas.drawLine(rect.left + x, rect.top, rect.left + x, rect.bottom, dot);
                    }
                    for (float y = pitch; y < rect.height(); y += pitch) {
                        canvas.drawLine(rect.left, rect.top + y, rect.right, rect.top + y, dot);
                    }
                } else {
                    dot.setStyle(Paint.Style.FILL);
                    float r = Math.max(1f, pitch * 0.09f);
                    int row = 0;
                    for (float y = pitch * 0.5f; y < rect.height(); y += pitch, row++) {
                        float x0 = pitch * 0.5f + ((row % 2 == 0) ? 0f : pitch * 0.5f);
                        for (float x = x0; x < rect.width(); x += pitch) {
                            canvas.drawCircle(rect.left + x, rect.top + y, r, dot);
                        }
                    }
                }
            }
            canvas.restore();
            if (borderWidth > 0f) {
                border.setColor(borderColor);
                border.setStrokeWidth(borderWidth);
                canvas.drawRoundRect(rect, radius, radius, border);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            bg.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            bg.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
