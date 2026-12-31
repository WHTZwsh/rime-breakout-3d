package com.rimebreakout.ui;

import android.animation.ValueAnimator;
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
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** Clean Material 3 设计令牌与原生组件（Material 3 深色基线方案，无第三方依赖，API 24+）。 */
public final class Md3 {
    public static final int SURFACE = 0xFF141218;
    public static final int SURFACE_CONTAINER_LOWEST = 0xFF0F0D13;
    public static final int SURFACE_CONTAINER_LOW = 0xFF1D1B20;
    public static final int SURFACE_CONTAINER = 0xFF211F26;
    public static final int SURFACE_CONTAINER_HIGH = 0xFF2B2930;
    public static final int SURFACE_CONTAINER_HIGHEST = 0xFF36343B;
    public static final int OUTLINE = 0xFF938F99;
    public static final int OUTLINE_VARIANT = 0xFF49454F;
    public static final int ON_SURFACE = 0xFFE6E0E9;
    public static final int ON_SURFACE_VARIANT = 0xFFCAC4D0;
    public static final int PRIMARY = 0xFFD0BCFF;
    public static final int ON_PRIMARY = 0xFF381E72;
    public static final int PRIMARY_CONTAINER = 0xFF4F378B;
    public static final int ON_PRIMARY_CONTAINER = 0xFFEADDFF;
    public static final int SECONDARY = 0xFFCCC2DC;
    public static final int ON_SECONDARY = 0xFF332D41;
    public static final int SECONDARY_CONTAINER = 0xFF4A4458;
    public static final int ON_SECONDARY_CONTAINER = 0xFFE8DEF8;
    public static final int TERTIARY = 0xFFEFB8C8;
    public static final int ON_TERTIARY = 0xFF492532;
    public static final int TERTIARY_CONTAINER = 0xFF633B48;
    public static final int ON_TERTIARY_CONTAINER = 0xFFFFD8E4;
    public static final int ERROR = 0xFFF2B8B5;
    public static final int ON_ERROR = 0xFF601410;
    public static final int ERROR_CONTAINER = 0xFF8C1D18;
    public static final int ON_ERROR_CONTAINER = 0xFFF9DEDC;

    public static final int BUTTON_FILLED = 0;
    public static final int BUTTON_TONAL = 1;
    public static final int BUTTON_OUTLINED = 2;
    public static final int BUTTON_TEXT = 3;

    private static final ColorStateList RIPPLE_TINT = ColorStateList.valueOf(0x33D0BCFF);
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
        v.setBackground(new RippleDrawable(RIPPLE_TINT, content, mask));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    public static void applyCircleRipple(View v, int bgColor, int strokeColor, float strokePx) {
        Context c = v.getContext();
        GradientDrawable content = oval(c, bgColor);
        if (strokePx > 0f) content.setStroke(Math.round(strokePx), strokeColor);
        GradientDrawable mask = oval(c, Color.WHITE);
        v.setBackground(new RippleDrawable(RIPPLE_TINT, content, mask));
        v.setForeground(null);
        noFocusHighlight(v);
    }

    public static void applyRipple(View v) {
        v.setBackground(new RippleDrawable(RIPPLE_TINT, null, rounded(v.getContext(), Color.WHITE, 20)));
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

    public static LinearLayout card(Context c, TextView title) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(c, SURFACE_CONTAINER, 16));
        card.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 16));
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
            applyRoundedRipple(v, SECONDARY_CONTAINER, 0, 0, 8);
            v.setTextColor(ON_SECONDARY_CONTAINER);
        } else {
            applyRoundedRipple(v, Color.TRANSPARENT, OUTLINE, 1, 8);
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
            applyRoundedRipple(v, PRIMARY, 0, 0, 20);
            v.setTextColor(ON_PRIMARY);
        } else if (style == BUTTON_TONAL) {
            applyRoundedRipple(v, SECONDARY_CONTAINER, 0, 0, 20);
            v.setTextColor(ON_SECONDARY_CONTAINER);
        } else if (style == BUTTON_OUTLINED) {
            applyRoundedRipple(v, Color.TRANSPARENT, OUTLINE, 1, 20);
            v.setTextColor(PRIMARY);
        } else {
            applyRoundedRipple(v, Color.TRANSPARENT, 0, 0, 20);
            v.setTextColor(PRIMARY);
        }
        v.setTypeface(medium(v.getContext()));
        v.setTextSize(sp);
    }

    public static Drawable editTextBg(Context c) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, rounded(c, SURFACE_CONTAINER_LOWEST, 8, PRIMARY, 2));
        s.addState(new int[]{}, rounded(c, SURFACE_CONTAINER_LOWEST, 8, OUTLINE_VARIANT, 1));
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
            if (isPressed()) {
                float px = left + dp(c, 16) + (dp(c, 20) * t);
                pressBg.setColor(checked ? 0x33D0BCFF : 0x1FE6E0E9);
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
}
