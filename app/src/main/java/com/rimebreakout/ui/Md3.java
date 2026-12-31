package com.rimebreakout.ui;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.AttributeSet;import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * 界面设计令牌与原生组件。v4.3 起令牌由 {@link Theme} 按当前风格
 * （Hyper UI / Clean Material 3 / Inked comic panels）与强调色在运行时写入，
 * 组件全部数据驱动；无第三方依赖，API 24+。
 */
public final class Md3 {
    // ---- 色彩令牌（由 Theme.apply() 写入） ----
    public static int SURFACE = 0xFF141218;
    public static int SURFACE_CONTAINER_LOWEST = 0xFF0F0D13;
    public static int SURFACE_CONTAINER_LOW = 0xFF1D1B20;
    public static int SURFACE_CONTAINER = 0xFF211F26;
    public static int SURFACE_CONTAINER_HIGH = 0xFF2B2930;
    public static int SURFACE_CONTAINER_HIGHEST = 0xFF36343B;
    public static int OUTLINE = 0xFF938F99;
    public static int OUTLINE_VARIANT = 0xFF49454F;
    public static int ON_SURFACE = 0xFFE6E0E9;
    public static int ON_SURFACE_VARIANT = 0xFFCAC4D0;
    public static int PRIMARY = 0xFFD0BCFF;
    public static int ON_PRIMARY = 0xFF381E72;
    public static int PRIMARY_CONTAINER = 0xFF4F378B;
    public static int ON_PRIMARY_CONTAINER = 0xFFEADDFF;
    public static int SECONDARY = 0xFFCCC2DC;
    public static int ON_SECONDARY = 0xFF332D41;
    public static int SECONDARY_CONTAINER = 0xFF4A4458;
    public static int ON_SECONDARY_CONTAINER = 0xFFE8DEF8;
    public static int TERTIARY = 0xFFEFB8C8;
    public static int ON_TERTIARY = 0xFF492532;
    public static int TERTIARY_CONTAINER = 0xFF633B48;
    public static int ON_TERTIARY_CONTAINER = 0xFFFFD8E4;
    public static int ERROR = 0xFFF2B8B5;
    public static int ON_ERROR = 0xFF601410;
    public static int ERROR_CONTAINER = 0xFF8C1D18;
    public static int ON_ERROR_CONTAINER = 0xFFF9DEDC;

    // ---- HUD 胶囊令牌 ----
    public static int HUD_LABEL_BG = SURFACE_CONTAINER;
    public static int HUD_VALUE_BG = SECONDARY_CONTAINER;
    public static int HUD_SCORE_BG = SURFACE_CONTAINER_HIGHEST;

    // ---- 形状令牌（dp） ----
    public static int RADIUS_CARD = 16;
    public static int RADIUS_CHIP = 8;
    public static int RADIUS_BUTTON = 20;
    public static int RADIUS_DIALOG = 28;
    public static int RADIUS_INPUT = 8;
    public static int RADIUS_PREVIEW = 12;
    public static int CARD_STROKE_DP = 0;
    public static int CARD_STROKE_COLOR = 0;
    public static int CARD_SHADOW_DP = 0;
    public static int CARD_SHADOW_COLOR = 0;
    public static int CHIP_SELECTED_STROKE_DP = 0;
    public static boolean TITLE_UPPERCASE = false;

    public static final int BUTTON_FILLED = 0;
    public static final int BUTTON_TONAL = 1;
    public static final int BUTTON_OUTLINED = 2;
    public static final int BUTTON_TEXT = 3;

    private static Typeface mediumTypeface;
    private static int cachedDialogStyle = -1;

    private Md3() {
    }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static Typeface medium(Context c) {
        if (mediumTypeface == null) {
            mediumTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        return mediumTypeface;
    }

    public static void noFocusHighlight(View v) {
        if (Build.VERSION.SDK_INT >= 26) {
            v.setDefaultFocusHighlightEnabled(false);
        }
    }

    private static android.content.res.ColorStateList rippleTint() {
        return android.content.res.ColorStateList.valueOf((PRIMARY & 0x00FFFFFF) | 0x33000000);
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

    public static void applyRoundedRipple(View v, int bgColor, int strokeColor, int strokeDp, int radiusDp) {
        GradientDrawable content = rounded(v.getContext(), bgColor, radiusDp, strokeColor, strokeDp);
        GradientDrawable mask = rounded(v.getContext(), Color.WHITE, radiusDp);
        v.setBackground(new RippleDrawable(rippleTint(), content, mask));
        v.setForeground(null);
        noFocusHighlight(v);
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
            int hSpec = heightMeasureSpec;
            if (maxHeightPx > 0) {
                hSpec = MeasureSpec.makeMeasureSpec(maxHeightPx, MeasureSpec.AT_MOST);
            }
            super.onMeasure(widthMeasureSpec, hSpec);
        }
    }

    public static void finishDialog(Context c, Dialog d, View shell, int widthDp, float widthFraction) {
        d.setContentView(shell);
        d.setCanceledOnTouchOutside(true);
        d.show();
        Window w = d.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = 0.55f;
        lp.gravity = Gravity.CENTER;
        lp.width = Math.min(dp(c, widthDp),
                (int) (c.getResources().getDisplayMetrics().widthPixels * widthFraction));
        lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING;
        w.setAttributes(lp);
        w.setLayout(lp.width, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    public static TextView label(Context c, String text, float sp, int color, boolean medium) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(medium ? medium(c) : Typeface.DEFAULT);
        v.setIncludeFontPadding(false);
        v.setFocusable(false);
        return v;
    }

    public static TextView sectionTitle(Context c) {
        TextView v = label(c, "", 12.5f, ON_SURFACE_VARIANT, true);
        v.setLetterSpacing(0.04f);
        return v;
    }

    /** 分区卡片：按当前风格应用圆角 / 描边 / 硬阴影（comic）。 */
    public static LinearLayout card(Context c, TextView title) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 16));
        if (CARD_SHADOW_DP > 0) {
            GradientDrawable content = rounded(c, SURFACE_CONTAINER, RADIUS_CARD, CARD_STROKE_COLOR, CARD_STROKE_DP);
            GradientDrawable shadow = rounded(c, CARD_SHADOW_COLOR, RADIUS_CARD);
            LayerDrawable layers = new LayerDrawable(new Drawable[]{shadow, content});
            int s = dp(c, CARD_SHADOW_DP);
            layers.setLayerInset(0, s, s, 0, 0);
            layers.setLayerInset(1, 0, 0, s, s);
            card.setBackground(layers);
        } else {
            card.setBackground(rounded(c, SURFACE_CONTAINER, RADIUS_CARD, CARD_STROKE_COLOR, CARD_STROKE_DP));
        }
        title.setTextSize(12.5f);
        title.setTextColor(ON_SURFACE_VARIANT);
        title.setTypeface(medium(c));
        title.setLetterSpacing(0.04f);
        title.setIncludeFontPadding(false);
        card.addView(title);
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
        row.setMinimumHeight(dp(c, 48));
        row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = dp(c, 12);
        row.addView(control, clp);
        return row;
    }

    public static TextView chip(Context c, String text, boolean selected, float sp) {
        TextView v = new TextView(c);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setClickable(true);
        v.setFocusable(true);
        v.setMinHeight(dp(c, 32));
        v.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        styleChip(v, selected, sp);
        return v;
    }

    public static void styleChip(TextView v, boolean selected, float sp) {
        if (v == null) return;
        if (selected) {
            applyRoundedRipple(v, SECONDARY_CONTAINER, PRIMARY, CHIP_SELECTED_STROKE_DP, RADIUS_CHIP);
            v.setTextColor(ON_SECONDARY_CONTAINER);
        } else {
            applyRoundedRipple(v, Color.TRANSPARENT, OUTLINE, 1, RADIUS_CHIP);
            v.setTextColor(ON_SURFACE_VARIANT);
        }
        v.setTypeface(medium(v.getContext()));
        v.setTextSize(sp);
    }

    public static TextView button(Context c, String text, int style, float sp) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setMinHeight(dp(c, 40));
        v.setPadding(dp(c, 16), dp(c, 9), dp(c, 16), dp(c, 9));
        v.setClickable(true);
        v.setFocusable(true);
        styleButton(v, style, sp);
        return v;
    }

    public static void styleButton(TextView v, int style, float sp) {
        if (v == null) return;
        if (style == BUTTON_FILLED) {
            applyRoundedRipple(v, PRIMARY, 0, 0, RADIUS_BUTTON);
            v.setTextColor(ON_PRIMARY);
        } else if (style == BUTTON_TONAL) {
            applyRoundedRipple(v, SECONDARY_CONTAINER, 0, 0, RADIUS_BUTTON);
            v.setTextColor(ON_SECONDARY_CONTAINER);
        } else if (style == BUTTON_OUTLINED) {
            applyRoundedRipple(v, Color.TRANSPARENT, PRIMARY, 1, RADIUS_BUTTON);
            v.setTextColor(PRIMARY);
        } else {
            applyRoundedRipple(v, Color.TRANSPARENT, 0, 0, RADIUS_BUTTON);
            v.setTextColor(PRIMARY);
        }
        v.setTypeface(medium(v.getContext()));
        v.setTextSize(sp);
    }

    public static Drawable editTextBg(Context c) {
        android.graphics.drawable.StateListDrawable s = new android.graphics.drawable.StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, rounded(c, SURFACE_CONTAINER_LOWEST, RADIUS_INPUT, PRIMARY, 2));
        s.addState(new int[]{}, rounded(c, SURFACE_CONTAINER_LOWEST, RADIUS_INPUT, OUTLINE_VARIANT, 1));
        return s;
    }

    public static SeekBar slider(Context c, int max, int progress) {
        SeekBar bar = new SeekBar(c);
        bar.setMax(max);
        bar.setSplitTrack(false);
        GradientDrawable trackBg = rounded(c, OUTLINE_VARIANT, 2);
        GradientDrawable trackFill = rounded(c, PRIMARY, 2);
        ClipDrawable clip = new ClipDrawable(trackFill, Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{trackBg, clip});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        int insetV = dp(c, 8);
        layers.setLayerInset(0, 0, insetV, 0, insetV);
        layers.setLayerInset(1, 0, insetV, 0, insetV);
        bar.setProgressDrawable(layers);
        GradientDrawable thumb = oval(c, PRIMARY);
        thumb.setSize(dp(c, 20), dp(c, 20));
        bar.setThumb(thumb);
        bar.setThumbOffset(-dp(c, 10));
        bar.setProgress(progress);
        bar.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        noFocusHighlight(bar);
        return bar;
    }

    public static final class CloseIconView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        public CloseIconView(Context c) {
            super(c);
            setClickable(true);
            setFocusable(true);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(c, 2));
            p.setColor(ON_SURFACE_VARIANT);
            applyCircleRipple(this, 0x00000000, 0, 0f);
            setContentDescription("Close");
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float r = dp(getContext(), 8);
            canvas.drawLine(cx - r, cy - r, cx + r, cy + r, p);
            canvas.drawLine(cx - r, cy + r, cx + r, cy - r, p);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            p.setColor(isPressed() ? ON_SURFACE : ON_SURFACE_VARIANT);
            invalidate();
        }
    }

    public static final class Switch extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pressBg = new Paint(Paint.ANTI_ALIAS_FLAG);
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
            setMinimumWidth(dp(c, 52));
            setMinimumHeight(dp(c, 40));
            pressBg.setColor(0x00000000);
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    setChecked(!Switch.this.checked);
                }
            });
            noFocusHighlight(this);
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
            if (animator != null) animator.cancel();
            if (!isLaidOut()) {
                anim = target;
                invalidate();
                return;
            }
            animator = ValueAnimator.ofFloat(anim, target);
            animator.setDuration(160);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    anim = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
            animator.start();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(dp(getContext(), 52), dp(getContext(), 40));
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
            float cy = getHeight() * 0.5f;
            float tw = dp(c, 52);
            float th = dp(c, 32);
            float left = (w - tw) * 0.5f;
            float r = th * 0.5f;
            float t = Math.max(0f, Math.min(1f, anim));
            int pressTint = (PRIMARY & 0x00FFFFFF) | 0x33000000;
            if (isPressed()) {
                float px = left + dp(c, 16) + (dp(c, 20) * t);
                pressBg.setColor(checked ? pressTint : 0x1F000000 | (ON_SURFACE & 0x00FFFFFF));
                canvas.drawCircle(px, cy, dp(c, 20), pressBg);
            }
            if (t <= 0.001f) {
                track.setStyle(Paint.Style.FILL);
                track.setColor(SURFACE_CONTAINER_HIGHEST);
                canvas.drawRoundRect(left, cy - r, left + tw, cy + r, r, r, track);
                track.setStyle(Paint.Style.STROKE);
                track.setStrokeWidth(dp(c, 2));
                track.setColor(OUTLINE);
                canvas.drawRoundRect(left + dp(c, 1), cy - r + dp(c, 1), left + tw - dp(c, 1), cy + r - dp(c, 1), r - dp(c, 1), r - dp(c, 1), track);
                track.setStyle(Paint.Style.FILL);
            } else {
                track.setColor(OUTLINE_VARIANT);
                canvas.drawRoundRect(left, cy - r, left + tw, cy + r, r, r, track);
                track.setColor(PRIMARY);
                canvas.drawRoundRect(left, cy - r, left + tw * t, cy + r, r, r, track);
            }
            float td = dp(c, 24) + dp(c, 4) * t;
            float tx = left + dp(c, 16) + (dp(c, 20) * t);
            thumb.setColor(t < 0.5f ? OUTLINE : ON_PRIMARY);
            canvas.drawCircle(tx, cy, td * 0.5f, thumb);
        }
    }

    /** 风格预览缩略图：按传入风格程序化绘制迷你设置面板示意（三套风格构图与配色明显不同）。 */
    public static final class StylePreviewView extends View {
        private final int style;
        private final int accent;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF rect = new RectF();

        public StylePreviewView(Context c, int style, int accent) {
            super(c);
            this.style = style;
            this.accent = accent;
            setFocusable(false);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            text.setStyle(Paint.Style.FILL);
        }

        private float d(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        private int bg() {
            if (style == Theme.STYLE_HYPER) return 0xFF111827;
            if (style == Theme.STYLE_COMIC) return 0xFF241F19;
            return 0xFF2B2930;
        }

        private int cardColor() {
            if (style == Theme.STYLE_HYPER) return 0xFF1D2536;
            if (style == Theme.STYLE_COMIC) return 0xFFEFE6D4;
            return 0xFF211F26;
        }

        private int textColor() {
            if (style == Theme.STYLE_HYPER) return 0xFFF8FAFC;
            if (style == Theme.STYLE_COMIC) return 0xFF191512;
            return 0xFFE6E0E9;
        }

        private int subColor() {
            if (style == Theme.STYLE_HYPER) return 0xFF94A3B8;
            if (style == Theme.STYLE_COMIC) return 0xFF5C5142;
            return 0xFF9CA3AF;
        }

        private int lineColor() {
            if (style == Theme.STYLE_HYPER) return 0xFF334155;
            if (style == Theme.STYLE_COMIC) return 0xFF191512;
            return 0;
        }

        private float radius() {
            if (style == Theme.STYLE_HYPER) return d(6);
            if (style == Theme.STYLE_COMIC) return d(4);
            return d(12);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pad = d(8);
            float r = radius();
            // 圆角裁剪背景
            clip.reset();
            clip.addRoundRect(new RectF(0, 0, w, h), r, r, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            fill.setColor(bg());
            canvas.drawRect(0, 0, w, h, fill);

            // 顶部标题行
            float titleTop = d(8);
            float titleH = d(4);
            float titleW = w * 0.34f;
            if (style == Theme.STYLE_COMIC) {
                fill.setColor(textColor());
                canvas.drawRect(pad, titleTop, pad + titleW, titleTop + titleH, fill);
                stroke.setColor(0xFFF2EDE4);
                stroke.setStrokeWidth(d(1.4f));
                canvas.drawRect(pad, titleTop, pad + titleW, titleTop + titleH, stroke);
            } else if (style == Theme.STYLE_HYPER) {
                fill.setColor(textColor());
                canvas.drawRect(pad, titleTop, pad + titleW, titleTop + titleH, fill);
                fill.setColor(subColor());
                canvas.drawRect(pad, titleTop + d(6), pad + w * 0.22f, titleTop + d(7.4f), fill);
            } else {
                fill.setColor(subColor());
                canvas.drawRoundRect(pad, titleTop, pad + titleW, titleTop + titleH, d(2), d(2), fill);
            }

            // 两张并排迷你卡片（右侧为选中态）
            float cardTop = titleTop + d(12);
            float cardH = d(24);
            float gap = d(5);
            float cardW = (w - pad * 2 - gap) * 0.5f;
            drawCard(canvas, pad, cardTop, pad + cardW, cardTop + cardH, false);
            float c2L = pad + cardW + gap;
            float c2R = w - pad;
            drawCard(canvas, c2L, cardTop, c2R, cardTop + cardH, true);
            // 选中角标（右侧卡片右上角）
            float bx = c2R - d(1);
            float by = cardTop + d(1);
            fill.setColor(accent);
            canvas.drawCircle(bx, by, d(6.5f), fill);
            stroke.setColor(Theme.luminance(accent) > 0.42f ? 0xFF16130E : 0xFFFFFFFF);
            stroke.setStrokeWidth(d(1.6f));
            canvas.drawLine(bx - d(3.2f), by + d(0.2f), bx - d(1.0f), by + d(2.4f), stroke);
            canvas.drawLine(bx - d(1.0f), by + d(2.4f), bx + d(3.2f), by - d(2.2f), stroke);

            // 底部：按钮 + 开关
            float btnTop = cardTop + cardH + d(8);
            float btnH = d(11);
            float btnW = w * 0.40f;
            if (style == Theme.STYLE_MD3) {
                fill.setColor(accent);
                canvas.drawRoundRect(pad, btnTop, pad + btnW, btnTop + btnH, btnH * 0.5f, btnH * 0.5f, fill);
                fill.setColor(0xFF4A4458);
                canvas.drawRoundRect(pad + btnW + d(5), btnTop, pad + btnW + d(5) + w * 0.16f, btnTop + btnH, btnH * 0.5f, btnH * 0.5f, fill);
            } else if (style == Theme.STYLE_HYPER) {
                fill.setColor(accent);
                canvas.drawRoundRect(pad, btnTop, pad + btnW, btnTop + btnH, d(3), d(3), fill);
                stroke.setColor(lineColor());
                stroke.setStrokeWidth(d(1));
                canvas.drawRoundRect(pad + btnW + d(5), btnTop, pad + btnW + d(5) + w * 0.16f, btnTop + btnH, d(3), d(3), stroke);
            } else {
                fill.setColor(0x990F0C09);
                canvas.drawRect(pad + d(2), btnTop + d(2), pad + btnW + d(2), btnTop + btnH + d(2), fill);
                fill.setColor(accent);
                canvas.drawRect(pad, btnTop, pad + btnW, btnTop + btnH, fill);
                stroke.setColor(0xFFF2EDE4);
                stroke.setStrokeWidth(d(1.8f));
                canvas.drawRect(pad, btnTop, pad + btnW, btnTop + btnH, stroke);
            }
            // 右侧迷你开关
            float swW = d(20);
            float swH = d(10);
            float swL = w - pad - swW;
            float swT = btnTop + (btnH - swH) * 0.5f;
            if (style == Theme.STYLE_MD3) {
                fill.setColor(accent);
                canvas.drawRoundRect(swL, swT, swL + swW, swT + swH, swH * 0.5f, swH * 0.5f, fill);
                fill.setColor(0xFF141218);
                canvas.drawCircle(swL + swW - swH * 0.5f, swT + swH * 0.5f, swH * 0.5f - d(1.5f), fill);
            } else if (style == Theme.STYLE_HYPER) {
                fill.setColor(accent);
                canvas.drawRoundRect(swL, swT, swL + swW, swT + swH, d(2), d(2), fill);
                fill.setColor(0xFFF8FAFC);
                canvas.drawRoundRect(swL + swW - swH + d(1.5f), swT + d(1.5f), swL + swW - d(1.5f), swT + swH - d(1.5f), d(1.5f), d(1.5f), fill);
            } else {
                fill.setColor(0xFFEFE6D4);
                canvas.drawRect(swL, swT, swL + swW, swT + swH, fill);
                stroke.setColor(0xFFF2EDE4);
                stroke.setStrokeWidth(d(1.6f));
                canvas.drawRect(swL, swT, swL + swW, swT + swH, stroke);
                fill.setColor(accent);
                canvas.drawCircle(swL + swW - swH * 0.5f, swT + swH * 0.5f, swH * 0.5f - d(1.2f), fill);
            }

            // Comic 专属：右上角斜线排线
            if (style == Theme.STYLE_COMIC) {
                stroke.setColor(0x55F2EDE4);
                stroke.setStrokeWidth(d(1.2f));
                for (int k = 0; k < 3; k++) {
                    float x0 = w - d(26) + k * d(4);
                    canvas.drawLine(x0, d(4), x0 + d(6), d(10), stroke);
                }
            }
            canvas.restore();

            // 外框（M3 无描边，Hyper 1dp，Comic 2dp 米白）
            if (style == Theme.STYLE_HYPER) {
                stroke.setColor(lineColor());
                stroke.setStrokeWidth(d(1));
                canvas.drawRoundRect(d(0.5f), d(0.5f), w - d(0.5f), h - d(0.5f), r, r, stroke);
            } else if (style == Theme.STYLE_COMIC) {
                stroke.setColor(0xFFF2EDE4);
                stroke.setStrokeWidth(d(2));
                canvas.drawRoundRect(d(1), d(1), w - d(1), h - d(1), r, r, stroke);
            }
        }

        private void drawCard(Canvas canvas, float l, float t, float r, float b, boolean selected) {
            float rad = radius();
            if (style == Theme.STYLE_COMIC) {
                // 硬阴影 + 纸面 + 粗墨描边 + 内部色块
                fill.setColor(0x990F0C09);
                rect.set(l + d(2), t + d(2), r + d(2), b + d(2));
                canvas.drawRect(rect, fill);
                fill.setColor(cardColor());
                rect.set(l, t, r, b);
                canvas.drawRect(rect, fill);
                stroke.setColor(0xFFF2EDE4);
                stroke.setStrokeWidth(d(2));
                canvas.drawRect(rect, stroke);
                fill.setColor(accent);
                canvas.drawRect(l + d(3), t + d(3), l + d(9), t + d(9), fill);
                fill.setColor(0xFF191512);
                canvas.drawRect(l + d(11), t + d(4), r - d(3), t + d(6), fill);
                canvas.drawRect(l + d(3), b - d(6), r - d(3), b - d(4.5f), fill);
                return;
            }
            fill.setColor(cardColor());
            rect.set(l, t, r, b);
            if (style == Theme.STYLE_HYPER) {
                canvas.drawRoundRect(rect, d(4), d(4), fill);
                stroke.setColor(lineColor());
                stroke.setStrokeWidth(d(1));
                canvas.drawRoundRect(rect, d(4), d(4), stroke);
            } else {
                canvas.drawRoundRect(rect, d(8), d(8), fill);
            }
            // 内部：accent 小方块 + 文字条 + 副文字条
            fill.setColor(accent);
            canvas.drawRoundRect(l + d(4), t + d(4), l + d(10), t + d(10), d(2), d(2), fill);
            fill.setColor(textColor());
            canvas.drawRoundRect(l + d(12), t + d(5), r - d(4), t + d(7), d(1), d(1), fill);
            fill.setColor(subColor());
            canvas.drawRoundRect(l + d(4), b - d(6.5f), r - d(4), b - d(5), d(1), d(1), fill);
            if (selected) {
                stroke.setColor(accent);
                stroke.setStrokeWidth(d(1.8f));
                canvas.drawRoundRect(rect, style == Theme.STYLE_HYPER ? d(4) : d(8), style == Theme.STYLE_HYPER ? d(4) : d(8), stroke);
            }
        }
    }

    /** 主题强调色圆点，选中时带对勾与描边。 */
    public static final class AccentDotView extends View {
        private final int color;
        private final boolean selected;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint check = new Paint(Paint.ANTI_ALIAS_FLAG);

        public AccentDotView(Context c, int color, boolean selected) {
            super(c);
            this.color = color;
            this.selected = selected;
            setClickable(true);
            setFocusable(true);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(d(1.5f));
            check.setStyle(Paint.Style.STROKE);
            check.setStrokeCap(Paint.Cap.ROUND);
            check.setStrokeWidth(d(1.6f));
            noFocusHighlight(this);
        }

        private float d(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(Math.round(d(32)), Math.round(d(32)));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float r = d(11);
            p.setColor(color);
            canvas.drawCircle(cx, cy, r, p);
            stroke.setColor(selected ? ON_SURFACE : SURFACE_CONTAINER_HIGHEST);
            canvas.drawCircle(cx, cy, r - d(1), stroke);
            if (selected) {
                check.setColor(Theme.luminance(color) > 0.42f ? 0xFF16130E : 0xFFF2EDE4);
                canvas.drawLine(cx - d(4.5f), cy, cx - d(1.2f), cy + d(3.2f), check);
                canvas.drawLine(cx - d(1.2f), cy + d(3.2f), cx + d(4.5f), cy - d(3.2f), check);
            }
        }
    }
}
