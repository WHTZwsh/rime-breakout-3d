package com.rimebreakout.ui;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.ClipDrawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** Material Design 3 原生风格基础组件与主题令牌（无第三方依赖，API 24+）。 */
public final class Md3 {
    public static final int SURFACE = 0xFF0F1117;
    public static final int SURFACE_CONTAINER_LOW = 0xFF161B24;
    public static final int SURFACE_CONTAINER = 0xFF1C222D;
    public static final int SURFACE_CONTAINER_HIGH = 0xFF242C39;
    public static final int OUTLINE = 0xFF394456;
    public static final int ON_SURFACE = 0xFFE6EAF2;
    public static final int ON_SURFACE_VARIANT = 0xFFA6B2C4;
    public static final int PRIMARY = 0xFF6FE7FF;
    public static final int ON_PRIMARY = 0xFF00212B;
    public static final int PRIMARY_CONTAINER = 0xFF1B4F62;
    public static final int ON_PRIMARY_CONTAINER = 0xFFD3F7FF;
    public static final int SECONDARY = 0xFFC8A9FF;
    public static final int TERTIARY = 0xFFFFB59F;
    public static final int ERROR = 0xFFFFB4AB;

    public static final int BUTTON_FILLED = 0;
    public static final int BUTTON_TONAL = 1;
    public static final int BUTTON_OUTLINED = 2;

    private static final ColorStateList RIPPLE_TINT = ColorStateList.valueOf(0x476FE7FF);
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

    /** 关闭系统默认焦点高亮框（Android 8.0+ 属性，兼容 API 24）。 */
    public static void noFocusHighlight(View v) {
        if (Build.VERSION.SDK_INT >= 26) {
            v.setDefaultFocusHighlightEnabled(false);
        }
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

    /**
     * 圆角按钮背景 + 原生青色波纹：波纹画在 content 底色之上、View 文字/图标之下，绝不影响图标显示。
     */
    public static void applyRoundedRipple(View v, int bgColor, int strokeColor, int strokeDp, int radiusDp) {
        GradientDrawable content = rounded(v.getContext(), bgColor, radiusDp, strokeColor, strokeDp);
        GradientDrawable mask = rounded(v.getContext(), Color.WHITE, radiusDp);
        v.setBackground(new RippleDrawable(RIPPLE_TINT, content, mask));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    /** 圆形按钮背景 + 圆形 mask 波纹（适用于自绘图标的圆形按钮）。 */
    public static void applyCircleRipple(View v, int bgColor, int strokeColor, float strokePx) {
        Context c = v.getContext();
        GradientDrawable content = oval(c, bgColor);
        if (strokePx > 0f) content.setStroke(Math.round(strokePx), strokeColor);
        GradientDrawable mask = oval(c, Color.WHITE);
        v.setBackground(new RippleDrawable(RIPPLE_TINT, content, mask));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    /** 默认圆角波纹（透明底，仅用于无底色图标区域）。 */
    public static void applyRipple(View v) {
        v.setBackground(new RippleDrawable(RIPPLE_TINT, null, rounded(v.getContext(), Color.WHITE, 22)));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    /** 弹窗主题 ID（通过资源名查找，避免编译期依赖生成的 R 类）。 */
    public static int dialogTheme(Context c) {
        if (cachedDialogStyle <= 0) {
            int id = c.getResources().getIdentifier("RimeDialog", "style", c.getPackageName());
            cachedDialogStyle = id > 0 ? id : android.R.style.Theme_Material_Dialog_NoActionBar;
        }
        return cachedDialogStyle;
    }

    /** 高度受限 ScrollView：内容少时包裹内容，内容多时限制在最大高度内滚动，保证弹窗不超出屏幕。 */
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

    /** 弹窗窗口统一收尾：无最小宽度撑大、居中、半透明遮罩、固定宽度与包裹高度。 */
    public static void finishDialog(Context c, Dialog d, View shell, int widthDp, float widthFraction) {
        d.setContentView(shell);
        d.setCanceledOnTouchOutside(true);
        d.show();
        Window w = d.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = 0.6f;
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
        TextView v = label(c, "", 12f, PRIMARY, true);
        v.setLetterSpacing(0.08f);
        return v;
    }

    public static LinearLayout card(Context c, TextView title) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(c, SURFACE_CONTAINER, 16, OUTLINE, 1));
        card.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 14));
        title.setTextSize(12f);
        title.setTextColor(PRIMARY);
        title.setTypeface(medium(c));
        title.setLetterSpacing(0.08f);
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

    /** 标准设置行：左侧标签弹性占满剩余宽度，右侧控件按自身宽度靠右对齐。 */
    public static LinearLayout row(Context c, TextView name, View control) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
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
        v.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        styleChip(v, selected, sp);
        return v;
    }

    public static void styleChip(TextView v, boolean selected, float sp) {
        if (v == null) return;
        applyRoundedRipple(v, selected ? PRIMARY_CONTAINER : SURFACE_CONTAINER_HIGH,
                selected ? PRIMARY : OUTLINE, 1, 20);
        v.setTextColor(selected ? ON_PRIMARY_CONTAINER : ON_SURFACE_VARIANT);
        v.setTypeface(medium(v.getContext()));
        v.setTextSize(sp);
    }

    /** MD3 Filled / Tonal / Outlined 按钮，40dp 高、20dp 圆角。 */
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
            applyRoundedRipple(v, PRIMARY, 0, 0, 20);
            v.setTextColor(ON_PRIMARY);
        } else if (style == BUTTON_TONAL) {
            applyRoundedRipple(v, PRIMARY_CONTAINER, 0, 0, 20);
            v.setTextColor(ON_PRIMARY_CONTAINER);
        } else {
            applyRoundedRipple(v, SURFACE_CONTAINER, OUTLINE, 1, 20);
            v.setTextColor(PRIMARY);
        }
        v.setTypeface(medium(v.getContext()));
        v.setTextSize(sp);
    }

    /** 文本输入框背景：聚焦时青色描边，平时深灰描边。 */
    public static Drawable editTextBg(Context c) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, rounded(c, SURFACE_CONTAINER_HIGH, 12, PRIMARY, 2));
        s.addState(new int[]{}, rounded(c, SURFACE_CONTAINER, 12, OUTLINE, 1));
        return s;
    }

    public static SeekBar slider(Context c, int max, int progress) {
        SeekBar bar = new SeekBar(c);
        bar.setMax(max);
        bar.setSplitTrack(false);
        GradientDrawable trackBg = rounded(c, OUTLINE, 2);
        GradientDrawable trackFill = rounded(c, PRIMARY, 2);
        ClipDrawable clip = new ClipDrawable(trackFill, Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{trackBg, clip});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        int insetV = dp(c, 7);
        layers.setLayerInset(0, 0, insetV, 0, insetV);
        layers.setLayerInset(1, 0, insetV, 0, insetV);
        bar.setProgressDrawable(layers);
        GradientDrawable thumb = oval(c, PRIMARY);
        thumb.setSize(dp(c, 16), dp(c, 16));
        bar.setThumb(thumb);
        bar.setThumbOffset(-dp(c, 8));
        bar.setProgress(progress);
        bar.setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
        noFocusHighlight(bar);
        return bar;
    }

    /** MD3 自绘关闭图标（✕），不依赖字体字形。 */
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
            applyCircleRipple(this, 0x14242C39, 0, 0f);
            setContentDescription("Close");
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float r = dp(getContext(), 7);
            canvas.drawLine(cx - r, cy - r, cx + r, cy + r, p);
            canvas.drawLine(cx - r, cy + r, cx + r, cy - r, p);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            p.setColor(isPressed() ? PRIMARY : ON_SURFACE_VARIANT);
            invalidate();
        }
    }

    /** MD3 Switch：36×20dp 轨道 + 圆形拇指，选中态放大拇指。不使用系统前景 Drawable。 */
    public static final class Switch extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pressBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean checked;
        private OnCheckedChangeListener listener;

        public interface OnCheckedChangeListener {
            void onCheckedChanged(Switch view, boolean isChecked);
        }

        public Switch(Context c, boolean checked) {
            super(c);
            this.checked = checked;
            setClickable(true);
            setFocusable(true);
            setMinimumWidth(dp(c, 44));
            setMinimumHeight(dp(c, 32));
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
            invalidate();
            if (listener != null) listener.onCheckedChanged(this, checked);
        }

        public void setCheckedSilently(boolean value) {
            if (checked == value) return;
            checked = value;
            invalidate();
        }

        public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            listener = l;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(getSuggestedMinimumWidth(), getSuggestedMinimumHeight());
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float cy = getHeight() * 0.5f;
            float tw = dp(getContext(), 36);
            float th = dp(getContext(), 20);
            float left = (w - tw) * 0.5f;
            float r = th * 0.5f;
            if (isPressed()) {
                pressBg.setColor(checked ? 0x336FE7FF : 0x1AE6EAF2);
                canvas.drawRoundRect(left - dp(getContext(), 6), cy - th, left + tw + dp(getContext(), 6), cy + th,
                        th + dp(getContext(), 6), th + dp(getContext(), 6), pressBg);
            }
            if (checked) {
                track.setColor(PRIMARY);
                canvas.drawRoundRect(left, cy - r, left + tw, cy + r, r, r, track);
            } else {
                track.setColor(OUTLINE);
                canvas.drawRoundRect(left, cy - r, left + tw, cy + r, r, r, track);
                track.setColor(SURFACE_CONTAINER_HIGH);
                float bd = dp(getContext(), 2);
                canvas.drawRoundRect(left + bd, cy - r + bd, left + tw - bd, cy + r - bd, r - bd, r - bd, track);
            }
            float td = dp(getContext(), checked ? 16 : 14);
            float tx = checked ? left + tw - td - dp(getContext(), 2) : left + dp(getContext(), 2);
            thumb.setColor(checked ? ON_PRIMARY : ON_SURFACE_VARIANT);
            canvas.drawCircle(tx + td * 0.5f, cy, td * 0.5f, thumb);
        }
    }
}
