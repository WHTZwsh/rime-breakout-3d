package com.rimebreakout.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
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

    private static Typeface mediumTypeface;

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

    /** 系统原生波纹前景，按住时呈现 MD3 state layer。 */
    public static void applyRipple(View v) {
        try {
            android.content.res.TypedArray a = v.getContext().obtainStyledAttributes(
                    null, new int[]{android.R.attr.selectableItemBackground}, 0, 0);
            Drawable ripple = a.getDrawable(0);
            a.recycle();
            if (ripple != null) v.setForeground(ripple);
        } catch (Exception ignored) {
        }
    }

    public static TextView label(Context c, String text, float sp, int color, boolean medium) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(medium ? medium(c) : Typeface.DEFAULT);
        v.setIncludeFontPadding(false);
        return v;
    }

    public static TextView sectionTitle(Context c) {
        TextView v = label(c, "", 11.5f, PRIMARY, true);
        v.setLetterSpacing(0.08f);
        return v;
    }

    public static LinearLayout card(Context c, TextView title) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(c, SURFACE_CONTAINER, 16, OUTLINE, 1));
        card.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 16));
        title.setTextSize(11.5f);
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

    public static LinearLayout row(Context c, TextView name, View control, float weight) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 10);
        row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight));
        row.addView(control, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f - weight));
        return row;
    }

    public static TextView chip(Context c, String text, boolean selected, float sp) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(sp);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setTypeface(medium(c));
        v.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9));
        v.setClickable(true);
        v.setFocusable(true);
        styleChip(v, selected, sp);
        applyRipple(v);
        return v;
    }

    public static void styleChip(TextView v, boolean selected, float sp) {
        if (v == null) return;
        v.setBackground(rounded(v.getContext(), selected ? PRIMARY_CONTAINER : SURFACE_CONTAINER_HIGH, 20,
                selected ? PRIMARY : OUTLINE, 1));
        v.setTextColor(selected ? ON_PRIMARY_CONTAINER : ON_SURFACE_VARIANT);
        v.setTypeface(medium(v.getContext()));
        v.setTextSize(sp);
    }

    /** MD3 Filled / Tonal / Outlined 按钮，40dp 高、20dp 圆角。 */
    public static TextView button(Context c, String text, int style, float sp) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(sp);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setTypeface(medium(c));
        v.setMinHeight(dp(c, 40));
        v.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        v.setClickable(true);
        v.setFocusable(true);
        styleButton(v, style, sp);
        applyRipple(v);
        return v;
    }

    public static void styleButton(TextView v, int style, float sp) {
        if (v == null) return;
        if (style == BUTTON_FILLED) {
            v.setBackground(rounded(v.getContext(), PRIMARY, 20));
            v.setTextColor(ON_PRIMARY);
        } else if (style == BUTTON_TONAL) {
            v.setBackground(rounded(v.getContext(), PRIMARY_CONTAINER, 20));
            v.setTextColor(ON_PRIMARY_CONTAINER);
        } else {
            v.setBackground(rounded(v.getContext(), SURFACE_CONTAINER, 20, OUTLINE, 1));
            v.setTextColor(PRIMARY);
        }
        v.setTypeface(medium(v.getContext()));
        v.setTextSize(sp);
    }

    public static SeekBar slider(Context c, int max, int progress) {
        SeekBar bar = new SeekBar(c);
        bar.setMax(max);
        bar.setProgress(progress);
        bar.setSplitTrack(false);
        ColorStateList tint = ColorStateList.valueOf(PRIMARY);
        if (bar.getProgressDrawable() != null) bar.getProgressDrawable().setTintList(tint);
        if (bar.getThumb() != null) bar.getThumb().setTintList(tint);
        bar.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
        return bar;
    }

    /** MD3 Switch：36×20dp 轨道 + 圆形拇指，选中态放大拇指。 */
    public static final class Switch extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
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
            setMinimumWidth(dp(c, 40));
            setMinimumHeight(dp(c, 28));
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    setChecked(!Switch.this.checked);
                }
            });
            applyRipple(this);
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
        protected void onDraw(Canvas canvas) {
            float cy = getHeight() * 0.5f;
            float tw = dp(getContext(), 36);
            float th = dp(getContext(), 20);
            float left = (getWidth() - tw) * 0.5f;
            float r = th * 0.5f;
            if (checked) {
                track.setColor(PRIMARY);
                canvas.drawRoundRect(left, cy - r, left + tw, cy + r, r, r, track);
            } else {
                track.setColor(OUTLINE);
                canvas.drawRoundRect(left, cy - r, left + tw, cy + r, r, r, track);
                track.setColor(SURFACE_CONTAINER_HIGH);
                canvas.drawRoundRect(left + 1, cy - r + 1, left + tw - 1, cy + r - 1, r - 1, r - 1, track);
            }
            float td = dp(getContext(), checked ? 16 : 14);
            float tx = checked ? left + tw - td - dp(getContext(), 2) : left + dp(getContext(), 2);
            thumb.setColor(checked ? ON_PRIMARY : ON_SURFACE_VARIANT);
            canvas.drawCircle(tx + td * 0.5f, cy, td * 0.5f, thumb);
        }
    }
}
