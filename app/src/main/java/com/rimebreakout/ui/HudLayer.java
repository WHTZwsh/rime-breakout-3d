package com.rimebreakout.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.opengl.Matrix;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.rimebreakout.GameSession;
import com.rimebreakout.ScorePopupView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** MD3 风格 HUD、侧边连击、状态提示与积分跳字覆盖层。 */
public final class HudLayer {
    public interface Host {
        String t(String zh, String en);
        Typeface popupTypeface();
        float popupStrokeWidth();
        int popupStrokeColor();
        GameSession session();
        default boolean uiInterp() { return true; }
    }

    private final Context ctx;
    private final Host host;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final FrameLayout popupLayer;
    private final TextView hudView;
    private final TextView statusView;
    private final TextView sideHudView;
    private final TextView fpsView;
    private boolean fpsVisible = false;
    private String fpsText = "";

    private String hudText = "";
    private String statusText = "";
    private String sideText = "";

    private static final android.view.animation.OvershootInterpolator POPUP_OVERSHOOT =
            new android.view.animation.OvershootInterpolator(1.7f);
    private final List<GameSession.PopupView> popupSnap = new ArrayList<>();
    private final Set<Integer> popupSeen = new HashSet<>();
    private final Map<Integer, ScorePopupView> popupViews = new HashMap<>();
    private boolean popupStyleDirty = false;
    private final float[] popupProj = new float[16];
    private final float[] popupLook = new float[16];
    private final float[] popupVp = new float[16];
    private final float[] popupIn = new float[4];
    private final float[] popupOut = new float[4];
    private boolean popupLoop = false;
    private int popupIdleFrames = 0;
    private float hudScale = 1f;
    private float statusScale = 1f;
    private float sideScale = 1f;
    private boolean hudInterpActive = false;
    private final Runnable popupTicker = new Runnable() {
        @Override
        public void run() {
            if (!popupLoop) return;
            UiInterpolator.onFrame(System.nanoTime());
            if (hudInterpActive) stepHudInterpolation();
            boolean busy = !popupViews.isEmpty() || hudInterpActive;
            if (popupIdleFrames <= 0 || busy) {
                updatePopups(host.session());
                popupIdleFrames = popupViews.isEmpty() ? 3 : 0;
            } else {
                popupIdleFrames--;
            }
            popupLayer.postOnAnimation(this);
        }
    };

    public HudLayer(Context ctx, Host host) {
        this.ctx = ctx;
        this.host = host;
        popupLayer = new FrameLayout(ctx);
        popupLayer.setClickable(false);
        popupLayer.setFocusable(false);

        hudView = new TextView(ctx);
        hudView.setClickable(false);
        hudView.setFocusable(false);
        hudView.setTypeface(Md3.medium(ctx));
        hudView.setTextSize(16f);
        hudView.setTextColor(Md3.ON_SURFACE);
        hudView.setIncludeFontPadding(false);
        hudView.setLetterSpacing(0.02f);
        hudView.setBackground(Md3.rounded(ctx, Md3.SURFACE_CONTAINER, 16));
        hudView.setPadding(Md3.dp(ctx, 16), Md3.dp(ctx, 8), Md3.dp(ctx, 16), Md3.dp(ctx, 8));

        sideHudView = new TextView(ctx);
        sideHudView.setClickable(false);
        sideHudView.setFocusable(false);
        sideHudView.setTypeface(Md3.medium(ctx));
        sideHudView.setTextSize(16f);
        sideHudView.setTextColor(Md3.ON_SECONDARY_CONTAINER);
        sideHudView.setIncludeFontPadding(false);
        sideHudView.setLetterSpacing(0.02f);
        sideHudView.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        sideHudView.setBackground(Md3.rounded(ctx, Md3.SECONDARY_CONTAINER, 16));
        sideHudView.setPadding(Md3.dp(ctx, 14), Md3.dp(ctx, 8), Md3.dp(ctx, 14), Md3.dp(ctx, 8));
        sideHudView.setVisibility(View.GONE);

        statusView = new TextView(ctx);
        statusView.setClickable(false);
        statusView.setFocusable(false);
        statusView.setTypeface(Md3.medium(ctx));
        statusView.setTextSize(17f);
        statusView.setTextColor(Md3.ON_SURFACE);
        statusView.setIncludeFontPadding(false);
        statusView.setLetterSpacing(0.02f);
        statusView.setGravity(Gravity.CENTER);
        statusView.setBackground(Md3.rounded(ctx, Md3.SURFACE_CONTAINER_HIGHEST, 16));
        statusView.setPadding(Md3.dp(ctx, 18), Md3.dp(ctx, 10), Md3.dp(ctx, 18), Md3.dp(ctx, 10));
        statusView.setVisibility(View.INVISIBLE);

        fpsView = new TextView(ctx);
        fpsView.setClickable(false);
        fpsView.setFocusable(false);
        fpsView.setTypeface(Md3.medium(ctx));
        fpsView.setTextSize(12f);
        fpsView.setIncludeFontPadding(false);
        fpsView.setGravity(Gravity.CENTER);
        fpsView.setText("-- FPS");
        fpsView.setVisibility(View.GONE);
        restyle();
    }

    public void attachTo(FrameLayout root) {
        root.addView(popupLayer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hl.topMargin = Md3.dp(ctx, 12);
        root.addView(hudView, hl);
        FrameLayout.LayoutParams shl = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.START | Gravity.CENTER_VERTICAL);
        shl.leftMargin = Md3.dp(ctx, 16);
        root.addView(sideHudView, shl);
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        sl.bottomMargin = Md3.dp(ctx, 12);
        root.addView(statusView, sl);
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        fl.topMargin = Md3.dp(ctx, 12);
        fl.rightMargin = Md3.dp(ctx, 64);
        root.addView(fpsView, fl);
    }

    public void setLanguageTexts() {
        hudView.setContentDescription(host.t("得分", "Score"));
        statusView.setContentDescription(host.t("状态", "Status"));
        sideHudView.setContentDescription(host.t("连击", "Combo"));
        fpsView.setContentDescription(host.t("帧率", "Frame rate"));
    }

    /** 主题切换后按新令牌刷新 HUD 胶囊样式。 */
    public void restyle() {
        Motion.settle(hudView);
        Motion.settle(statusView);
        Motion.settle(sideHudView);
        Motion.settle(fpsView);
        int sh = Md3.hudShadowPadPx(ctx);
        fpsView.setTextColor(Md3.HUD_LABEL_FG);
        fpsView.setBackground(Md3.hudBg(ctx, Md3.HUD_LABEL_BG));
        fpsView.setPadding(Md3.dp(ctx, 10), Md3.dp(ctx, 5), Md3.dp(ctx, 10) + sh, Md3.dp(ctx, 5) + sh);
        hudView.setTextColor(Md3.HUD_LABEL_FG);
        hudView.setBackground(Md3.hudBg(ctx, Md3.HUD_LABEL_BG));
        hudView.setPadding(Md3.dp(ctx, 16), Md3.dp(ctx, 8), Md3.dp(ctx, 16) + sh, Md3.dp(ctx, 8) + sh);
        sideHudView.setTextColor(Md3.HUD_VALUE_FG);
        sideHudView.setBackground(Md3.hudBg(ctx, Md3.HUD_VALUE_BG));
        sideHudView.setPadding(Md3.dp(ctx, 14), Md3.dp(ctx, 8), Md3.dp(ctx, 14) + sh, Md3.dp(ctx, 8) + sh);
        statusView.setTextColor(Md3.HUD_SCORE_FG);
        statusView.setBackground(Md3.hudBg(ctx, Md3.HUD_SCORE_BG));
        statusView.setPadding(Md3.dp(ctx, 18), Md3.dp(ctx, 10), Md3.dp(ctx, 18) + sh, Md3.dp(ctx, 10) + sh);
        popupStyleDirty = true;
    }

    private float pulseHud(View v, float peak) {
        float p = Math.max(1f, Math.min(1.14f, peak));
        if (UiInterpolator.enabled() && host.uiInterp()) {
            Motion.settle(v);
            hudInterpActive = true;
            return p;
        }
        Motion.pulse(v, peak);
        return 1f;
    }

    private void stepHudInterpolation() {
        hudScale = UiInterpolator.smooth(hudScale, 1f, 0.09f);
        statusScale = UiInterpolator.smooth(statusScale, 1f, 0.10f);
        sideScale = UiInterpolator.smooth(sideScale, 1f, 0.11f);
        hudView.setScaleX(hudScale);
        hudView.setScaleY(hudScale);
        statusView.setScaleX(statusScale);
        statusView.setScaleY(statusScale);
        sideHudView.setScaleX(sideScale);
        sideHudView.setScaleY(sideScale);
        if (Math.abs(hudScale - 1f) < 0.0015f && Math.abs(statusScale - 1f) < 0.0015f
                && Math.abs(sideScale - 1f) < 0.0015f) {
            hudScale = 1f;
            statusScale = 1f;
            sideScale = 1f;
            hudView.setScaleX(1f); hudView.setScaleY(1f);
            statusView.setScaleX(1f); statusView.setScaleY(1f);
            sideHudView.setScaleX(1f); sideHudView.setScaleY(1f);
            hudInterpActive = false;
        }
    }

    public void postHud(final String hud, final String status, final String side) {
        if (!hud.equals(hudText)) {
            hudText = hud;
            hudView.setText(hud);
            hudScale = pulseHud(hudView, 1.055f);
        }
        if (!status.equals(statusText)) {
            statusText = status;
            statusView.setText(status);
            statusView.setVisibility(status.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            statusScale = pulseHud(statusView, 1.07f);
        }
        if (!side.equals(sideText)) {
            sideText = side;
            sideHudView.setText(side.toUpperCase(Locale.US));
            sideHudView.setVisibility(side.isEmpty() ? View.GONE : View.VISIBLE);
            sideScale = pulseHud(sideHudView, 1.08f);
        }
    }

    public void setFpsVisible(boolean visible) {
        fpsVisible = visible;
        fpsView.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** 渲染线程回报实时帧率，切到界面线程更新，避免高频重绘。 */
    public void postFps(final int fps) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                String s = fps > 0 ? fps + " FPS" : "-- FPS";
                if (!s.equals(fpsText)) {
                    fpsText = s;
                    fpsView.setText(s);
                }
                fpsView.setVisibility(fpsVisible ? View.VISIBLE : View.GONE);
            }
        });
    }

    /** 灵动视效开启瞬间给可见 HUD 一次弹性反馈。 */
    public void pulse() {
        Motion.pulse(hudView, 1.08f);
        Motion.pulse(statusView, 1.08f);
        Motion.pulse(sideHudView, 1.08f);
    }

    public void start() {
        if (popupLoop) return;
        popupLoop = true;
        popupLayer.removeCallbacks(popupTicker);
        popupLayer.postOnAnimation(popupTicker);
    }

    public void stop() {
        popupLoop = false;
        popupLayer.removeCallbacks(popupTicker);
    }

    public void markStyleDirty() {
        popupStyleDirty = true;
    }

    public void applyPopupStyle(ScorePopupView v, String label, boolean crit) {
        float density = ctx.getResources().getDisplayMetrics().density;
        float baseSp = crit ? 24f : 20f;
        v.style(label, crit, host.popupTypeface(), baseSp * density,
                host.popupStrokeWidth() * density, host.popupStrokeColor());
    }

    public void refreshPopupPreview(ScorePopupView preview) {
        if (preview != null) applyPopupStyle(preview, "+120", true);
    }

    public void updatePopups(GameSession session) {
        if (session == null) return;
        if (popupStyleDirty) {
            popupStyleDirty = false;
            for (ScorePopupView v : popupViews.values()) applyPopupStyle(v, v.label(), v.isCritLabel());
            refreshPopupPreview(mPreview);
        }
        int w = popupLayer.getWidth();
        int h = popupLayer.getHeight();
        if (w <= 0 || h <= 0) return;
        session.snapshotPopups(popupSnap);
        if (popupSnap.isEmpty() && popupViews.isEmpty()) return;
        float aspect = (float) w / (float) h;
        Matrix.perspectiveM(popupProj, 0, 44f, aspect, 0.1f, 150f);
        Matrix.setLookAtM(popupLook, 0, 0f, 8.5f, 4.6f, 0f, 0.1f, -4.6f, 0f, 1f, 0f);
        Matrix.multiplyMM(popupVp, 0, popupProj, 0, popupLook, 0);
        Set<Integer> seen = popupSeen;
        seen.clear();
        for (GameSession.PopupView p : popupSnap) {
            seen.add(p.id);
            ScorePopupView tv = popupViews.get(p.id);
            if (tv == null) {
                tv = new ScorePopupView(ctx);
                popupLayer.addView(tv, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
                popupViews.put(p.id, tv);
                applyPopupStyle(tv, "+" + p.amount, p.crit);
            }
            float t = p.life <= 0f ? 1f : Math.max(0f, Math.min(1f, p.age / p.life));
            popupIn[0] = p.x;
            popupIn[1] = p.y + t * 0.95f;
            popupIn[2] = p.z;
            popupIn[3] = 1f;
            Matrix.multiplyMV(popupOut, 0, popupVp, 0, popupIn, 0);
            if (popupOut[3] <= 0.01f) {
                tv.setVisibility(View.INVISIBLE);
                continue;
            }
            float ndcX = popupOut[0] / popupOut[3];
            float ndcY = popupOut[1] / popupOut[3];
            float sx = (ndcX * 0.5f + 0.5f) * w;
            float sy = (0.5f - ndcY * 0.5f) * h;
            float tw = tv.getMeasuredWidth();
            float th = tv.getMeasuredHeight();
            if (tw <= 0f || th <= 0f) {
                tv.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
                tw = tv.getMeasuredWidth();
                th = tv.getMeasuredHeight();
            }
            tv.setVisibility(View.VISIBLE);
            float targetX = sx - tw * 0.5f;
            float targetY = sy - th * 0.5f;
            float fadeIn = Math.min(1f, t / 0.10f);
            float fadeOut = Math.min(1f, (1f - t) / 0.32f);
            float targetAlpha = Math.max(0f, Math.min(1f, Math.min(fadeIn, fadeOut)));
            float scale = p.crit ? 1.14f : 1.0f;
            if (Motion.enabled()) {
                if (t < 0.24f) {
                    float u = t / 0.24f;
                    scale *= 0.68f + 0.32f * POPUP_OVERSHOOT.getInterpolation(u);
                }
            } else if (t < 0.16f) {
                scale *= 0.80f + 0.34f * (t / 0.16f);
            }
            boolean interp = UiInterpolator.enabled() && host.uiInterp();
            if (interp) {
                tv.setX(UiInterpolator.smooth(tv.getX(), targetX, 0.028f));
                tv.setY(UiInterpolator.smooth(tv.getY(), targetY, 0.028f));
                tv.setAlpha(UiInterpolator.smooth(tv.getAlpha(), targetAlpha, 0.035f));
                float s = UiInterpolator.smooth(tv.getScaleX(), scale, 0.040f);
                tv.setScaleX(s);
                tv.setScaleY(s);
            } else {
                tv.setX(targetX);
                tv.setY(targetY);
                tv.setAlpha(targetAlpha);
                tv.setScaleX(scale);
                tv.setScaleY(scale);
            }
        }
        Iterator<Map.Entry<Integer, ScorePopupView>> it = popupViews.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ScorePopupView> e = it.next();
            if (!seen.contains(e.getKey())) {
                popupLayer.removeView(e.getValue());
                it.remove();
            }
        }
    }

    private ScorePopupView mPreview;

    public void bindPreview(ScorePopupView preview) {
        mPreview = preview;
    }

    public void clearPreview() {
        mPreview = null;
    }
}
