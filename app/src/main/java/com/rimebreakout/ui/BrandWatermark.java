package com.rimebreakout.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import java.io.InputStream;

/**
 * 右下角常驻引擎标识：直接呈现资料库 rime-logo-dark.svg 原版 logo
 * （RIME 图形 + RIME 字样 + PHYSICS ENGINE）。
 *
 * 以独立顶层面板窗口（TYPE_APPLICATION_PANEL）挂载，层级高于 Activity 及所有
 * 应用内 Dialog（设置、关于、提示、弹窗与 dim 遮罩），因此不会被任何界面覆盖遮挡；
 * 同时设置 FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE，完全穿透触摸与焦点。
 * 透明背景、无卡片底衬，无关闭按钮、不读任何设置开关、不参与动效，应用打开即一直显示。
 */
public final class BrandWatermark extends View {
    private static final String ASSET = "rime_logo.png";
    private static final float ASPECT = 240f / 640f; // 原版 SVG 640x240
    private static Drawable cachedLogo;

    private final Paint logoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF logoRect = new RectF();
    private final Drawable logo;
    private final float logoW;
    private final float logoH;

    private WindowManager windowManager;
    private WindowManager.LayoutParams windowParams;

    public BrandWatermark(Context c) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        int screenW = c.getResources().getDisplayMetrics().widthPixels;
        // 基准 108dp 宽，窄屏按比例收敛，透明背景不遮挡游戏画面
        logoW = Math.round(Math.min(108f * d, screenW * 0.30f));
        logoH = Math.round(logoW * ASPECT);

        logoPaint.setStyle(Paint.Style.FILL);
        fallbackPaint.setStyle(Paint.Style.FILL);

        logo = loadLogo(c);

        setClickable(false);
        setFocusable(false);
        setAlpha(1f);
        setScaleX(1f);
        setScaleY(1f);
        setTranslationX(0f);
        setTranslationY(0f);
        setContentDescription("RIME PHYSICS ENGINE");
    }

    /**
     * 优先加载原版 SVG 的 VectorDrawable（含文字矢量轮廓），在目标尺寸直接光栅化，
     * 彻底避免位图大幅缩小造成的「PHYSICS ENGINE」小字模糊；PNG 仅作兼容回退。
     */
    private static Drawable loadLogo(Context c) {
        try {
            int id = c.getResources().getIdentifier("rime_logo", "drawable", c.getPackageName());
            if (id != 0) {
                Drawable d = c.getResources().getDrawable(id);
                if (d != null && d.getConstantState() != null) {
                    cachedLogo = d.getConstantState().newDrawable();
                    return cachedLogo;
                }
            }
        } catch (Throwable ignored) {
            // 矢量资源不可用时回退 PNG
        }
        try {
            InputStream in = c.getAssets().open(ASSET);
            try {
                Bitmap b = BitmapFactory.decodeStream(in);
                if (b != null) {
                    BitmapDrawable d = new BitmapDrawable(c.getResources(), b);
                    d.setFilterBitmap(true);
                    cachedLogo = d;
                }
            } finally {
                in.close();
            }
        } catch (Exception ignored) {
            // 资产不可用时回退到自绘矢量标识，保证标识始终可见
        }
        return cachedLogo;
    }

    /**
     * 挂载为应用内最高层级的常驻面板，覆盖 Activity 与所有 Dialog。
     * 返回 null 表示系统不支持该窗口类型，调用方应回退到 Activity 内容根视图。
     */
    public static BrandWatermark attachTopmost(Activity activity) {
        BrandWatermark wm = new BrandWatermark(activity);
        float d = activity.getResources().getDisplayMetrics().density;
        int margin = Math.round(10f * d);
        try {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    Math.round(wm.logoW),
                    Math.round(wm.logoH),
                    WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.BOTTOM | Gravity.END;
            lp.x = -margin;
            lp.y = -margin;
            lp.token = activity.getWindow().getDecorView().getWindowToken();
            if (lp.token == null) return null; // DecorView 尚未 attach，稍后重试
            WindowManager service = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
            if (service == null) return null;
            service.addView(wm, lp);
            wm.windowManager = service;
            wm.windowParams = lp;
            return wm;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 退出时移除顶层面板，避免 WindowLeaked。 */
    public void detach() {
        if (windowManager != null) {
            try {
                windowManager.removeView(this);
            } catch (Throwable ignored) {
            }
            windowManager = null;
            windowParams = null;
        }
    }

    public WindowManager.LayoutParams windowParams() {
        return windowParams;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(Math.round(logoW), Math.round(logoH));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        logoRect.set(0f, 0f, getWidth(), getHeight());
        if (logo != null) {
            logo.setBounds(0, 0, getWidth(), getHeight());
            logo.draw(canvas);
        } else {
            drawFallbackMark(canvas, logoRect, d);
        }
    }

    /** 资产不可用时的内置矢量回退：近似 RIME 双菱形 + 青蓝方点 + 字样。 */
    private void drawFallbackMark(Canvas canvas, RectF r, float d) {
        float cx = r.left + r.width() * 0.19f;
        float cy = r.centerY();
        float s = r.height() * 0.34f;
        fallbackPaint.setColor(0xFFF2F5F8);
        canvas.drawRect(cx - s, cy - s, cx + s, cy + s, fallbackPaint);
        fallbackPaint.setColor(0xFF45C2F5);
        canvas.drawRect(cx - s * 0.22f, cy - s * 0.22f,
                cx + s * 0.22f, cy + s * 0.22f, fallbackPaint);
        Typeface bold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
        fallbackPaint.setTextSize(r.height() * 0.46f);
        fallbackPaint.setTypeface(bold);
        Paint.FontMetrics fm = fallbackPaint.getFontMetrics();
        float tx = r.left + r.width() * 0.34f;
        float baseline = r.centerY() - r.height() * 0.06f - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText("RIME", tx, baseline, fallbackPaint);
        fallbackPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        fallbackPaint.setTextSize(r.height() * 0.13f);
        fallbackPaint.setColor(0xFF94A3B8);
        canvas.drawText("PHYSICS ENGINE", tx,
                r.centerY() + r.height() * 0.30f, fallbackPaint);
    }

    /** 点击穿透到下层游戏，水印本身既不可点击也不可关闭。 */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        return false;
    }
}
