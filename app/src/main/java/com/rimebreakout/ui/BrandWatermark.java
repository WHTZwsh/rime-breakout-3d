package com.rimebreakout.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.io.InputStream;

/**
 * 右下角常驻引擎标识（logo + 字样）。
 * 取自引擎 rpk 包的品牌规范：深蓝黑底、青色 #5FF5FF、白字 #F4FCFF。
 * 无关闭按钮、不读任何设置开关、不参与动效、不拦截触摸，应用打开即一直显示。
 */
public final class BrandWatermark extends View {
    private static final String ASSET = "rime_logo.png";
    private static Bitmap cachedLogo;

    private final Paint cardFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint logoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cardRect = new RectF();
    private final Bitmap logo;

    public BrandWatermark(Context c) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        float sp = c.getResources().getDisplayMetrics().scaledDensity;

        cardFill.setColor(0xB8050812);
        cardFill.setStyle(Paint.Style.FILL);
        cardStroke.setColor(0x595FF5FF);
        cardStroke.setStyle(Paint.Style.STROKE);
        cardStroke.setStrokeWidth(Math.max(1f, d));
        logoPaint.setStyle(Paint.Style.FILL);

        titlePaint.setColor(0xFFF4FCFF);
        titlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        titlePaint.setTextSize(15f * sp);
        titlePaint.setStyle(Paint.Style.FILL);

        subPaint.setColor(0xFF5FF5FF);
        subPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        subPaint.setTextSize(8.8f * sp);
        subPaint.setStyle(Paint.Style.FILL);

        fallbackPaint.setStyle(Paint.Style.FILL);
        logo = loadLogo(c);

        setClickable(false);
        setFocusable(false);
        setAlpha(1f);
        setScaleX(1f);
        setScaleY(1f);
        setTranslationX(0f);
        setTranslationY(0f);
        setContentDescription("RIME · 霜砖 BREAKOUT");
    }

    private static Bitmap loadLogo(Context c) {
        if (cachedLogo != null && !cachedLogo.isRecycled()) return cachedLogo;
        try {
            InputStream in = c.getAssets().open(ASSET);
            try {
                Bitmap b = BitmapFactory.decodeStream(in);
                if (b != null) cachedLogo = b;
            } finally {
                in.close();
            }
        } catch (Exception ignored) {
            // 资产不可用时回退到自绘品牌图形，保证标识始终可见
        }
        return cachedLogo;
    }

    /** 固定尺寸，避免横屏小高度设备上被压缩变形。 */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float d = getResources().getDisplayMetrics().density;
        setMeasuredDimension(Math.round(140 * d), Math.round(48 * d));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float pad = 6f * d;
        float size = 36f * d;
        float radius = 12f * d;
        float w = getWidth();
        float h = getHeight();

        cardRect.set(pad * 0.5f, pad * 0.5f, w - pad * 0.5f, h - pad * 0.5f);
        canvas.drawRoundRect(cardRect, radius, radius, cardFill);
        canvas.drawRoundRect(cardRect, radius, radius, cardStroke);

        float lx = pad + 1f * d;
        float ly = (h - size) * 0.5f;
        if (logo != null) {
            canvas.drawBitmap(logo, null, new RectF(lx, ly, lx + size, ly + size), logoPaint);
        } else {
            drawFallbackMark(canvas, lx, ly, size, d);
        }

        float tx = lx + size + 8f * d;
        Paint.FontMetrics tfm = titlePaint.getFontMetrics();
        Paint.FontMetrics sfm = subPaint.getFontMetrics();
        float titleBaseline = ly + size * 0.42f - (tfm.ascent + tfm.descent) * 0.5f;
        float subBaseline = ly + size * 0.78f - (sfm.ascent + sfm.descent) * 0.5f;
        canvas.drawText("RIME", tx, titleBaseline, titlePaint);
        canvas.drawText("霜砖 · BREAKOUT", tx, subBaseline, subPaint);
    }

    /** assets 解码失败时的内置矢量品牌图形（砖块阵列 + 球拍 + 球）。 */
    private void drawFallbackMark(Canvas canvas, float x, float y, float size, float d) {
        fallbackPaint.setColor(0xFF0A1526);
        canvas.drawRoundRect(new RectF(x, y, x + size, y + size), 8f * d, 8f * d, fallbackPaint);
        int[] rowColors = {0xFF5FF5FF, 0xFF9B6BFF, 0xFFF5A623};
        float bw = 7.5f * d;
        float bh = 4.2f * d;
        float gap = 2.5f * d;
        float startX = x + (size - (bw * 3 + gap * 2)) * 0.5f;
        float startY = y + 6f * d;
        for (int r = 0; r < 3; r++) {
            fallbackPaint.setColor(rowColors[r]);
            for (int col = 0; col < 3; col++) {
                float bx = startX + col * (bw + gap);
                float by = startY + r * (bh + gap);
                canvas.drawRoundRect(new RectF(bx, by, bx + bw, by + bh), d, d, fallbackPaint);
            }
        }
        fallbackPaint.setColor(0xFF5FF5FF);
        canvas.drawRoundRect(new RectF(x + 7f * d, y + size - 9f * d,
                x + size - 7f * d, y + size - 6f * d), 1.5f * d, 1.5f * d, fallbackPaint);
        fallbackPaint.setColor(0xFFFF7A45);
        canvas.drawCircle(x + size * 0.5f, y + size * 0.62f, 3.2f * d, fallbackPaint);
    }

    /** 点击穿透到下层游戏，水印本身既不可点击也不可关闭。 */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        return false;
    }
}
