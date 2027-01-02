package com.rimebreakout;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Resources;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;

import com.rimebreakout.mod.ModRuntime;
import com.rimebreakout.ui.BrandWatermark;
import com.rimebreakout.ui.Dialogs;
import com.rimebreakout.ui.HudLayer;
import com.rimebreakout.ui.Md3;
import com.rimebreakout.ui.SettingsUi;
import com.rimebreakout.ui.Theme;
import com.rimebreakout.ui.UiInterpolator;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** 主 Activity：生命周期、输入、渲染器安装与 UI 模块协调。 */
public final class MainActivity extends Activity
        implements GameSession.HudSink, SettingsUi.Host, Dialogs.Host {
    private static final String PREFS = "rime_breakout";
    private static final String GITHUB_URL = "https://github.com/WHTZwsh/rime-physics-engine";
    private static final String UPDATE_API = "https://api.github.com/repos/WHTZwsh/rime-breakout-3d/releases/latest";
    private static final String RELEASES_URL = "https://github.com/WHTZwsh/rime-breakout-3d/releases/latest";
    private static final String LAUNCHER_DARK = "com.rimebreakout.LauncherDark";
    private static final String LAUNCHER_LIGHT = "com.rimebreakout.LauncherLight";
    /** 语言设置：0 中文，1 English，2 跟随系统。 */
    public static final int LANG_ZH = 0;
    public static final int LANG_EN = 1;
    public static final int LANG_SYSTEM = 2;
    private static final String ABOUT_TEXT_ZH =
            "作者：WHTZwsh\n\n"
            + "本游戏基于 Rime Physics Engine 开发，物理模拟、关卡生成与游戏核心全部由开源代码驱动。\n\n"
            + "游戏与引擎均已开源，如果喜欢，欢迎到 GitHub 点一个 Star。";
    private static final String ABOUT_TEXT_EN =
            "Author: WHTZwsh\n\n"
            + "Built on Rime Physics Engine, a Rust 3D rigid-body physics engine. "
            + "Physics, level generation and the game core all run on open code.\n\n"
            + "Both the game and the engine are open source — if you enjoy them, "
            + "a star on GitHub is always appreciated.";
    private static final int REQ_MOD_IMPORT = 4201;
    private static final float[] QUALITY_SCALES = {0.65f, 0.80f, 1.00f, 1.25f};

    private GameSession session;
    private FrameLayout gameContainer;
    private FrameLayout themeRoot;
    private View currentGameView;
    private MenuView settingsButton;
    private BrandWatermark watermark;
    private SharedPreferences prefs;
    private ModRuntime mods;
    private HudLayer hud;
    private SettingsUi settingsUi;
    private Dialogs dialogs;
    private Dialog aboutDialog;
    private Dialog updateDialog;
    private final Runnable themeRefreshTask = new Runnable() {
        @Override
        public void run() {
            if (settingsUi != null) settingsUi.refreshTheme();
        }
    };

    private boolean lighting = true;
    private float glow = GameCore.GLOW_DEFAULT;
    private float specular = GameCore.SPEC_DEFAULT;
    private float paddleHalfX = GameCore.PADDLE_HALF_X;
    private boolean paddleTrail = true;
    private int paddleColor = GameCore.PADDLE_COLORS[0];
    private float ballRadius = GameCore.BALL_RADIUS;
    private int ballShape = 0;
    private int ballColor = GameCore.BALL_COLORS[0];
    private boolean showFps = false;
    private int fpsLimit = 60;
    private boolean frameInterp = false;
    private boolean uiInterp = true;
    private boolean antialias = false;
    private int aaSamples = GameCore.AA_SAMPLES_DEFAULT;
    private int renderQuality = 2;
    private boolean parallelSolve = false;
    private boolean meshFloor = false;
    private boolean ballCcd = false;
    private boolean debugDraw = false;
    private boolean aimGuide = true;
    private int lang = 1;
    private int langSetting = LANG_EN;
    private float sens = GameCore.SENS_DEFAULT;
    private int rendererMode = 0;
    private int popupFont = 0;
    private int popupStrokeColor = 0xFF0B1424;
    private float popupStrokeWidth = 4f;
    private boolean updateCheckOnStart = true;
    private int appIcon = 0; // 0 = 深色, 1 = 浅色
    private int openDialogs = 0;
    private boolean updateChecking = false;
    private boolean updateManual = false;
    private int updateSeq = 0;
    private long lastAutoCheckMs = 0L;
    private UpdateChecker.Result pendingAutoUpdate = null;
    private static final long AUTO_CHECK_INTERVAL_MS = 3 * 60 * 1000L;
    private Typeface[] popupFonts;

    private final View.OnTouchListener touchListener = new View.OnTouchListener() {
        @Override
        public boolean onTouch(View v, MotionEvent e) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                session.onTouch(e.getX(), v.getWidth(), true);
            } else if (action == MotionEvent.ACTION_MOVE) {
                session.onTouch(e.getX(), v.getWidth(), false);
            }
            return true;
        }
    };

    // ------------------------------------------------------------------ HudLayer.Host / SettingsUi.Host / Dialogs.Host

    @Override
    public String t(String zh, String en) {
        return lang == 1 ? en : zh;
    }

    @Override
    public Typeface popupTypeface() {
        if (popupFonts == null) {
            popupFonts = new Typeface[3];
            String[] files = {"fonts/VarelaRound-Regular.ttf", "fonts/LilitaOne-Regular.ttf", "fonts/Chango-Regular.ttf"};
            for (int i = 0; i < files.length; i++) {
                try {
                    popupFonts[i] = Typeface.createFromAsset(getAssets(), files[i]);
                } catch (Exception e) {
                    popupFonts[i] = Typeface.DEFAULT_BOLD;
                }
            }
        }
        int idx = popupFont < 0 || popupFont >= 3 ? 0 : popupFont;
        return popupFonts[idx];
    }

    @Override
    public float popupStrokeWidth() {
        return popupStrokeWidth;
    }

    @Override
    public int popupStrokeColor() {
        return popupStrokeColor;
    }

    @Override
    public GameSession session() {
        return session;
    }

    @Override
    public int lang() {
        return lang;
    }

    @Override
    public int langSetting() {
        return langSetting;
    }

    @Override
    public String aboutText() {
        return lang == LANG_EN ? ABOUT_TEXT_EN : ABOUT_TEXT_ZH;
    }

    public static int normaliseLangSetting(int value) {
        return (value == LANG_ZH || value == LANG_EN || value == LANG_SYSTEM) ? value : LANG_EN;
    }

    public static int resolveLang(int setting, boolean systemChinese) {
        if (setting == LANG_ZH) return LANG_ZH;
        if (setting == LANG_EN) return LANG_EN;
        return systemChinese ? LANG_ZH : LANG_EN;
    }

    private boolean isSystemChinese() {
        try {
            Locale l = Resources.getSystem().getConfiguration().getLocales().get(0);
            if (l != null && l.getLanguage() != null) {
                return l.getLanguage().toLowerCase(Locale.US).startsWith("zh");
            }
        } catch (Throwable ignored) {
        }
        String language = Locale.getDefault().getLanguage();
        return language != null && language.toLowerCase(Locale.US).startsWith("zh");
    }

    @Override
    public int rendererMode() {
        return rendererMode;
    }

    @Override
    public boolean lighting() {
        return lighting;
    }

    @Override
    public float sens() {
        return sens;
    }

    @Override
    public int popupFont() {
        return popupFont;
    }

    @Override
    public ModRuntime mods() {
        return mods;
    }

    @Override
    public String currentVersion() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return (v == null || v.isEmpty()) ? "3.5" : v;
        } catch (Exception e) {
            return "3.5";
        }
    }

    private String updateStatus = "";

    @Override
    public String updateStatusText() {
        if (!updateStatus.isEmpty()) return updateStatus;
        return t("点右上角三横杠菜单手动检查，进游戏也会自动检测", "Tap the top-right menu to check; also checks on launch");
    }

    @Override
    public String githubUrl() {
        return GITHUB_URL;
    }

    @Override
    public String releasesUrl() {
        return RELEASES_URL;
    }

    @Override
    public void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ 生命周期

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int savedLang = prefs.contains("lang_setting")
                ? prefs.getInt("lang_setting", LANG_EN)
                : prefs.getInt("lang", LANG_EN);
        langSetting = normaliseLangSetting(savedLang);
        lang = resolveLang(langSetting, isSystemChinese());
        sens = prefs.getFloat("sens", GameCore.SENS_DEFAULT);
        if (Float.isNaN(sens) || sens < GameCore.SENS_MIN) sens = GameCore.SENS_MIN;
        if (sens > GameCore.SENS_MAX) sens = GameCore.SENS_MAX;
        rendererMode = prefs.getInt("renderer", 0) == 1 ? 1 : 0;
        lighting = prefs.getBoolean("lighting", true);
        glow = GameCore.clampGlow(prefs.getFloat("glow", GameCore.GLOW_DEFAULT));
        specular = GameCore.clampSpecular(prefs.getFloat("specular", GameCore.SPEC_DEFAULT));
        paddleHalfX = GameCore.clampPaddleHalfX(prefs.getFloat("paddle_half_x", GameCore.PADDLE_HALF_X));
        paddleTrail = prefs.getBoolean("paddle_trail", true);
        paddleColor = prefs.getInt("paddle_color", GameCore.PADDLE_COLORS[0]);
        if ((paddleColor & 0x00FFFFFF) == 0) paddleColor = GameCore.PADDLE_COLORS[0];
        ballRadius = GameCore.clampBallRadius(prefs.getFloat("ball_radius", GameCore.BALL_RADIUS));
        ballShape = GameCore.clampBallShape(prefs.getInt("ball_shape", 0));
        ballColor = prefs.getInt("ball_color", GameCore.BALL_COLORS[0]);
        showFps = prefs.getBoolean("show_fps", false);
        fpsLimit = clampFpsLimit(prefs.getInt("fps_limit", 60));
        frameInterp = prefs.getBoolean("frame_interp", false);
        uiInterp = prefs.getBoolean("ui_interp", true);
        UiInterpolator.setEnabled(uiInterp);
        antialias = prefs.getBoolean("antialias", false);
        aaSamples = GameCore.clampAaSamples(prefs.getInt("aa_samples", GameCore.AA_SAMPLES_DEFAULT));
        renderQuality = clampQuality(prefs.getInt("render_quality", 2));
        parallelSolve = prefs.getBoolean("parallel_solve", false);
        meshFloor = prefs.getBoolean("mesh_floor", false);
        ballCcd = prefs.getBoolean("ball_ccd", false);
        debugDraw = prefs.getBoolean("debug_draw", false);
        aimGuide = prefs.getBoolean("aim_guide", true);
        popupFont = prefs.getInt("popup_font", 0);
        popupStrokeColor = prefs.getInt("popup_stroke_color", 0xFF0B1424);
        popupStrokeWidth = clampStroke(prefs.getFloat("popup_stroke_width", 4f));
        updateCheckOnStart = prefs.getBoolean("update_check_on_start", true);
        appIcon = prefs.getInt("app_icon", 1) == 0 ? 0 : 1;
        syncAppIconAlias();
        Theme.load(this);

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

        session = new GameSession(this);
        session.setLanguage(lang);
        session.setSensitivity(sens);
        session.setLighting(lighting);
        session.setGlow(glow);
        session.setSpecular(specular);
        session.setPaddleHalfX(paddleHalfX);
        session.setPaddleTrail(paddleTrail);
        session.setPaddleColor(paddleColor);
        session.setBallRadius(ballRadius);
        session.setBallShape(ballShape);
        session.setBallColor(ballColor);
        session.setShowFps(showFps);
        session.setFpsLimit(fpsLimit);
        session.setFrameInterp(frameInterp);
        session.setAntialias(antialias);
        session.setAaSamples(aaSamples);
        session.setParallelSolve(parallelSolve);
        session.setMeshFloor(meshFloor);
        session.setBallCcd(ballCcd);
        session.setDebugDraw(debugDraw);
        session.setAimGuide(aimGuide);
        mods = new ModRuntime(new File(getFilesDir(), "rime"));
        ModRuntime.setToastSink(new ModRuntime.ToastSink() {
            @Override
            public void onToast(String title, String text) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, title + ": " + text, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        mods.loadAll();
        session.attachMods(mods);

        FrameLayout root = new FrameLayout(this);
        themeRoot = root;
        root.setBackgroundColor(Md3.SURFACE);
        gameContainer = new FrameLayout(this);
        root.addView(gameContainer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        hud = new HudLayer(this, this);
        hud.attachTo(root);
        hud.setLanguageTexts();
        settingsUi = new SettingsUi(this, this, hud);
        dialogs = new Dialogs(this, this);

        settingsButton = new MenuView(this);
        settingsButton.setContentDescription(t("设置", "Settings"));
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });
        root.addView(settingsButton, MenuView.topEndLayout(this));

        setContentView(root);
        installGameView();

        // 右下角引擎标识：独立顶层面板，高于 Activity 与所有 Dialog，不可关闭、不可遮挡、不拦截触摸
        watermark = BrandWatermark.attachTopmost(this);
        if (watermark == null) {
            BrandWatermark fallback = new BrandWatermark(this);
            FrameLayout.LayoutParams wml = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.END);
            wml.rightMargin = Md3.dp(this, 10);
            wml.bottomMargin = Md3.dp(this, 10);
            root.addView(fallback, wml);
            watermark = fallback;
        }

        startAutoUpdateCheck(true);
        hud.start();
    }

    private static float clampStroke(float v) {
        if (Float.isNaN(v)) return 4f;
        return Math.max(0f, Math.min(12f, v));
    }

    private static int clampFpsLimit(int v) {
        return v == 0 || v == 30 || v == 45 || v == 60 || v == 90 || v == 120 ? v : 60;
    }

    private float preferredSurfaceRate() {
        float max = 60f;
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                for (Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes()) {
                    if (m.getRefreshRate() > max) max = m.getRefreshRate();
                }
            } catch (Throwable ignored) {
            }
        }
        float want = fpsLimit == 0 ? 120f : (float) fpsLimit;
        if (want < 60f) want = 60f;
        return Math.min(want, max);
    }

    private void applyDisplayMode() {
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            Display display = getWindowManager().getDefaultDisplay();
            float want = fpsLimit == 0 ? 120f : (float) fpsLimit;
            if (want < 90f) return;
            Display.Mode[] modes = display.getSupportedModes();
            long maxArea = 0L;
            for (Display.Mode m : modes) {
                long area = (long) m.getPhysicalWidth() * m.getPhysicalHeight();
                if (area > maxArea) maxArea = area;
            }
            Display.Mode best = null;
            for (Display.Mode m : modes) {
                long area = (long) m.getPhysicalWidth() * m.getPhysicalHeight();
                if (area < maxArea) continue;
                if (best == null) { best = m; continue; }
                float dr = Math.abs(m.getRefreshRate() - want);
                float br = Math.abs(best.getRefreshRate() - want);
                if (dr < br - 0.01f || (Math.abs(dr - br) <= 0.01f && m.getRefreshRate() > best.getRefreshRate())) {
                    best = m;
                }
            }
            if (best != null) {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                if (lp.preferredDisplayModeId != best.getModeId()) {
                    lp.preferredDisplayModeId = best.getModeId();
                    getWindow().setAttributes(lp);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void requestSurfaceFrameRate(Surface surface) {
        if (surface == null || !surface.isValid() || Build.VERSION.SDK_INT < 30) return;
        try {
            surface.setFrameRate(preferredSurfaceRate(), Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
        } catch (Throwable ignored) {
        }
    }

    private void applySurfaceFrameRate() {
        if (currentGameView instanceof VulkanView) {
            ((VulkanView) currentGameView).applyFrameRate();
        } else if (currentGameView instanceof GLSurfaceView) {
            try {
                SurfaceHolder h = ((GLSurfaceView) currentGameView).getHolder();
                if (h != null) requestSurfaceFrameRate(h.getSurface());
            } catch (Throwable ignored) {
            }
        }
        applyDisplayMode();
    }

    private static int clampQuality(int v) {
        return v >= 0 && v < QUALITY_SCALES.length ? v : 2;
    }

    /** 按渲染清晰度档位设置 Surface 固定渲染分辨率，由系统拉伸到全屏显示。 */
    private void applyRenderScale() {
        View v = currentGameView;
        if (v == null) return;
        int w = gameContainer.getWidth();
        int h = gameContainer.getHeight();
        if (w <= 0 || h <= 0) {
            v.post(new Runnable() {
                @Override
                public void run() {
                    applyRenderScale();
                }
            });
            return;
        }
        float scale = QUALITY_SCALES[renderQuality];
        int rw = Math.max(320, Math.round(w * scale / 2f) * 2);
        int rh = Math.max(180, Math.round(h * scale / 2f) * 2);
        try {
            ((SurfaceView) v).getHolder().setFixedSize(rw, rh);
        } catch (Throwable ignored) {
        }
    }

    private int dp(int v) {
        return Md3.dp(this, v);
    }

    private boolean hasVulkan() {
        return getPackageManager().hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
    }

    private void installGameView() {
        if (currentGameView != null) {
            if (currentGameView instanceof GLSurfaceView) {
                ((GLSurfaceView) currentGameView).onPause();
            } else if (currentGameView instanceof VulkanView) {
                ((VulkanView) currentGameView).onPause();
            }
            gameContainer.removeView(currentGameView);
            currentGameView = null;
        }
        if (rendererMode == 1 && hasVulkan()) {
            currentGameView = new VulkanView(this, session, new Runnable() {
                @Override
                public void run() {
                    onVulkanFailed();
                }
            });
        } else {
            if (rendererMode == 1) {
                rendererMode = 0;
                prefs.edit().putInt("renderer", 0).apply();
            }
            GLSurfaceView gl = new GLSurfaceView(this);
            gl.setEGLContextClientVersion(3);
            gl.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
            gl.setRenderer(new GameRenderer(session));
            gl.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
            gl.setPreserveEGLContextOnPause(true);
            gl.getHolder().addCallback(new SurfaceHolder.Callback() {
                @Override
                public void surfaceCreated(SurfaceHolder holder) {
                    requestSurfaceFrameRate(holder.getSurface());
                }

                @Override
                public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
                    requestSurfaceFrameRate(holder.getSurface());
                }

                @Override
                public void surfaceDestroyed(SurfaceHolder holder) {
                }
            });
            currentGameView = gl;
        }
        gameContainer.addView(currentGameView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        currentGameView.setOnTouchListener(touchListener);
        if (currentGameView instanceof GLSurfaceView) {
            ((GLSurfaceView) currentGameView).onResume();
        } else {
            ((VulkanView) currentGameView).onResume();
        }
        applyRenderScale();
        applySurfaceFrameRate();
        refreshUi();
    }

    private void onVulkanFailed() {
        if (rendererMode == 1) {
            rendererMode = 0;
            prefs.edit().putInt("renderer", 0).apply();
            installGameView();
        }
    }

    @Override
    public void applyRenderer(int mode) {
        if (mode == rendererMode) return;
        rendererMode = mode;
        prefs.edit().putInt("renderer", rendererMode).apply();
        installGameView();
    }

    @Override
    public void applyLighting(boolean value) {
        lighting = value;
        prefs.edit().putBoolean("lighting", lighting).apply();
        session.setLighting(lighting);
        refreshUi();
    }

    @Override
    public float glow() {
        return glow;
    }

    @Override
    public void applyGlow(float value) {
        glow = GameCore.clampGlow(value);
        prefs.edit().putFloat("glow", glow).apply();
        session.setGlow(glow);
        refreshUi();
    }

    @Override
    public float specular() {
        return specular;
    }

    @Override
    public void applySpecular(float value) {
        specular = GameCore.clampSpecular(value);
        prefs.edit().putFloat("specular", specular).apply();
        session.setSpecular(specular);
        refreshUi();
    }

    @Override
    public boolean uiInterp() {
        return uiInterp;
    }

    @Override
    public void applyUiInterp(boolean value) {
        uiInterp = value;
        prefs.edit().putBoolean("ui_interp", uiInterp).apply();
        UiInterpolator.setEnabled(uiInterp);
        refreshUi();
    }

    @Override
    public float paddleHalfX() {
        return paddleHalfX;
    }

    @Override
    public void applyPaddleHalfX(float halfX) {
        paddleHalfX = GameCore.clampPaddleHalfX(halfX);
        prefs.edit().putFloat("paddle_half_x", paddleHalfX).apply();
        session.setPaddleHalfX(paddleHalfX);
        refreshUi();
    }

    @Override
    public boolean paddleTrail() {
        return paddleTrail;
    }

    @Override
    public void applyPaddleTrail(boolean value) {
        paddleTrail = value;
        prefs.edit().putBoolean("paddle_trail", paddleTrail).apply();
        session.setPaddleTrail(paddleTrail);
        refreshUi();
    }

    @Override
    public int paddleColor() {
        return paddleColor;
    }

    @Override
    public void applyPaddleColor(int argb) {
        paddleColor = argb;
        prefs.edit().putInt("paddle_color", paddleColor).apply();
        session.setPaddleColor(paddleColor);
        refreshUi();
    }

    @Override
    public float ballRadius() {
        return ballRadius;
    }

    @Override
    public void applyBallRadius(float radius) {
        ballRadius = GameCore.clampBallRadius(radius);
        prefs.edit().putFloat("ball_radius", ballRadius).apply();
        session.setBallRadius(ballRadius);
        refreshUi();
    }

    @Override
    public int ballShape() {
        return ballShape;
    }

    @Override
    public void applyBallShape(int shape) {
        ballShape = GameCore.clampBallShape(shape);
        prefs.edit().putInt("ball_shape", ballShape).apply();
        session.setBallShape(ballShape);
        refreshUi();
    }

    @Override
    public int ballColor() {
        return ballColor;
    }

    @Override
    public void applyBallColor(int argb) {
        ballColor = argb;
        prefs.edit().putInt("ball_color", ballColor).apply();
        session.setBallColor(ballColor);
        refreshUi();
    }

    @Override
    public void postFps(int fps) {
        final int value = fps;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (hud != null) hud.postFps(value);
            }
        });
    }

    @Override
    public boolean showFps() {
        return showFps;
    }

    @Override
    public void applyShowFps(boolean value) {
        showFps = value;
        prefs.edit().putBoolean("show_fps", showFps).apply();
        session.setShowFps(showFps);
        hud.setFpsVisible(showFps);
        refreshUi();
    }

    @Override
    public int fpsLimit() {
        return fpsLimit;
    }

    @Override
    public void applyFpsLimit(int value) {
        fpsLimit = clampFpsLimit(value);
        prefs.edit().putInt("fps_limit", fpsLimit).apply();
        session.setFpsLimit(fpsLimit);
        applySurfaceFrameRate();
        refreshUi();
    }

    @Override
    public boolean frameInterp() {
        return frameInterp;
    }

    @Override
    public void applyFrameInterp(boolean value) {
        frameInterp = value;
        prefs.edit().putBoolean("frame_interp", value).apply();
        session.setFrameInterp(value);
        refreshUi();
    }

    @Override
    public boolean antialias() {
        return antialias;
    }

    @Override
    public void applyAntialias(boolean value) {
        antialias = value;
        prefs.edit().putBoolean("antialias", antialias).apply();
        session.setAntialias(antialias);
        refreshUi();
    }

    @Override
    public int aaSamples() {
        return aaSamples;
    }

    @Override
    public void applyAaSamples(int samples) {
        aaSamples = GameCore.clampAaSamples(samples);
        prefs.edit().putInt("aa_samples", aaSamples).apply();
        session.setAaSamples(aaSamples);
        refreshUi();
    }

    @Override
    public int renderQuality() {
        return renderQuality;
    }

    @Override
    public int appIcon() {
        return appIcon;
    }

    @Override
    public void applyAppIcon(int value) {
        int next = value == 1 ? 1 : 0;
        if (next == appIcon) return;
        appIcon = next;
        prefs.edit().putInt("app_icon", appIcon).apply();
        syncAppIconAlias();
        refreshUi();
    }

    private void syncAppIconAlias() {
        try {
            PackageManager pm = getPackageManager();
            ComponentName dark = new ComponentName(this, LAUNCHER_DARK);
            ComponentName light = new ComponentName(this, LAUNCHER_LIGHT);
            int enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
            int disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            if (appIcon == 1) {
                pm.setComponentEnabledSetting(light, enable, PackageManager.DONT_KILL_APP);
                pm.setComponentEnabledSetting(dark, disable, PackageManager.DONT_KILL_APP);
            } else {
                pm.setComponentEnabledSetting(dark, enable, PackageManager.DONT_KILL_APP);
                pm.setComponentEnabledSetting(light, disable, PackageManager.DONT_KILL_APP);
            }
        } catch (Throwable ignored) {
            // 受限环境不支持组件状态切换时保留偏好，下次启动再同步
        }
    }

    @Override
    public boolean parallelSolve() {
        return parallelSolve;
    }

    @Override
    public void applyParallelSolve(boolean value) {
        parallelSolve = value;
        prefs.edit().putBoolean("parallel_solve", parallelSolve).apply();
        session.setParallelSolve(parallelSolve);
        refreshUi();
    }

    @Override
    public boolean meshFloor() {
        return meshFloor;
    }

    @Override
    public void applyMeshFloor(boolean value) {
        meshFloor = value;
        prefs.edit().putBoolean("mesh_floor", meshFloor).apply();
        session.setMeshFloor(meshFloor);
        refreshUi();
    }

    @Override
    public boolean ballCcd() {
        return ballCcd;
    }

    @Override
    public void applyBallCcd(boolean value) {
        ballCcd = value;
        prefs.edit().putBoolean("ball_ccd", ballCcd).apply();
        session.setBallCcd(ballCcd);
        refreshUi();
    }

    @Override
    public boolean debugDraw() {
        return debugDraw;
    }

    @Override
    public void applyDebugDraw(boolean value) {
        debugDraw = value;
        prefs.edit().putBoolean("debug_draw", debugDraw).apply();
        session.setDebugDraw(debugDraw);
        refreshUi();
    }

    @Override
    public boolean aimGuide() {
        return aimGuide;
    }

    @Override
    public void applyAimGuide(boolean value) {
        aimGuide = value;
        prefs.edit().putBoolean("aim_guide", aimGuide).apply();
        session.setAimGuide(aimGuide);
        refreshUi();
    }

    @Override
    public void applyRenderQuality(int value) {
        int q = clampQuality(value);
        if (q != renderQuality) {
            renderQuality = q;
            prefs.edit().putInt("render_quality", renderQuality).apply();
        }
        applyRenderScale();
        refreshUi();
    }

    @Override
    public void applyLanguage(int value) {
        langSetting = normaliseLangSetting(value);
        lang = resolveLang(langSetting, isSystemChinese());
        prefs.edit().putInt("lang_setting", langSetting).putInt("lang", lang).apply();
        session.setLanguage(lang);
        if (settingsButton != null) settingsButton.setContentDescription(t("设置", "Settings"));
        hud.setLanguageTexts();
        refreshUi();
    }

    @Override
    public void setSensitivity(float value) {
        sens = value;
        session.setSensitivity(sens);
        prefs.edit().putFloat("sens", sens).apply();
    }

    @Override
    public void setPopupFont(int value) {
        popupFont = value;
        prefs.edit().putInt("popup_font", popupFont).apply();
    }

    @Override
    public void setPopupStrokeWidth(float value) {
        popupStrokeWidth = clampStroke(value);
        prefs.edit().putFloat("popup_stroke_width", popupStrokeWidth).apply();
    }

    @Override
    public void setPopupStrokeColor(int value) {
        popupStrokeColor = value;
        prefs.edit().putInt("popup_stroke_color", popupStrokeColor).apply();
    }

    @Override
    public int uiStyle() {
        return Theme.style();
    }

    @Override
    public int uiAccent() {
        return Theme.accentIndex();
    }

    @Override
    public boolean updateCheckOnStart() {
        return updateCheckOnStart;
    }

    @Override
    public boolean livelyMotion() {
        return Theme.livelyMotion();
    }

    @Override
    public void applyLivelyMotion(boolean value) {
        Theme.setLivelyMotion(this, value);
        if (settingsButton != null) settingsButton.restyle();
        if (hud != null) hud.restyle();
        if (value) {
            // post 到下一帧，避免在开关点击回调中启动动画与视图状态竞争
            final View anchor = themeRoot;
            final Runnable feedback = new Runnable() {
                @Override
                public void run() {
                    if (!Theme.livelyMotion()) return;
                    com.rimebreakout.ui.Motion.celebrate(settingsButton);
                    if (hud != null) hud.pulse();
                }
            };
            if (anchor != null) anchor.post(feedback);
            else feedback.run();
        }
    }

    @Override
    public void applyUiStyle(int style) {
        Theme.setStyle(this, style);
        onThemeChanged();
    }

    @Override
    public void applyAccent(int accent) {
        Theme.setAccent(this, accent);
        onThemeChanged();
    }

    @Override
    public void applyUpdateCheckOnStart(boolean value) {
        updateCheckOnStart = value;
        prefs.edit().putBoolean("update_check_on_start", updateCheckOnStart).apply();
    }

    /** 主题切换后刷新所有已挂载界面的令牌，并在同一对话框内重建设置内容。 */
    private void onThemeChanged() {
        if (themeRoot != null) themeRoot.setBackgroundColor(Md3.SURFACE);
        if (hud != null) hud.restyle();
        if (settingsButton != null) settingsButton.restyle();
        if (settingsUi != null) {
            // post 到下一帧重建并合并连续请求，避免在点击事件分发过程中移除当前视图树
            final View anchor = themeRoot;
            if (anchor != null) {
                anchor.removeCallbacks(themeRefreshTask);
                anchor.post(themeRefreshTask);
            } else {
                settingsUi.refreshTheme();
            }
        }
    }

    private void refreshUi() {
        settingsUi.updateLanguage();
    }

    @Override
    public void onModsChanged() {
        refreshUi();
    }

    @Override
    public void uninstallMod(String id) {
        if (mods == null) return;
        boolean ok = mods.uninstall(id);
        if (session != null) session.onModsChanged();
        refreshUi();
        Toast.makeText(this, ok ? t("已卸载模组：", "Uninstalled mod: ") + id
                : t("卸载失败：", "Uninstall failed: ") + id, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void reloadMods() {
        if (mods == null) return;
        mods.reload();
        refreshUi();
        Toast.makeText(this, t("已重载模组（", "Reloaded mods (")
                + mods.mods().size() + t(" 个）", ")"), Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------------------ 对话框管理

    private void showSettings() {
        settingsUi.show();
    }

    @Override
    public void dismissSettings() {
        if (settingsUi.dialog() != null && settingsUi.dialog().isShowing()) settingsUi.dialog().dismiss();
    }

    @Override
    public void onDialogOpened(Dialog dialog) {
        openDialogs++;
        session.setPaused(true);
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                openDialogs = Math.max(0, openDialogs - 1);
                if (openDialogs == 0) {
                    session.setPaused(false);
                }
                if (d == settingsUi.dialog()) {
                    settingsUi.closeDialogRefs();
                }
                if (d == aboutDialog) aboutDialog = null;
                if (d == updateDialog) updateDialog = null;
                if (openDialogs == 0) flushPendingAutoUpdate();
            }
        });
    }

    @Override
    public void showAbout() {
        settingsUi.showAboutSection();
    }

    private boolean anyDialogShowing() {
        return (settingsUi.dialog() != null && settingsUi.dialog().isShowing())
                || (aboutDialog != null && aboutDialog.isShowing())
                || (updateDialog != null && updateDialog.isShowing());
    }

    @Override
    public void checkForUpdates(final boolean manual) {
        startUpdateCheck(manual, false);
    }

    /** 启动时或回到前台超时后的自动检测：initial 为 true 时给出可见的检测与结果反馈；受设置开关控制。 */
    private void startAutoUpdateCheck(boolean initial) {
        if (!updateCheckOnStart) {
            lastAutoCheckMs = System.currentTimeMillis();
            return;
        }
        lastAutoCheckMs = System.currentTimeMillis();
        startUpdateCheck(false, initial);
    }

    private void setUpdateStatus(String s) {
        updateStatus = s;
        if (settingsUi != null) settingsUi.refreshAboutStatus();
        if (dialogs != null) dialogs.refreshAboutStatus();
    }

    private void startUpdateCheck(final boolean manual, final boolean autoInitial) {
        if (manual) pendingAutoUpdate = null;
        if (updateChecking) {
            if (manual) {
                updateManual = true;
                setUpdateStatus(t("正在检测新版本…", "Checking for updates…"));
                Toast.makeText(this, t("正在检测新版本…", "Checking for updates…"), Toast.LENGTH_LONG).show();
            }
            return;
        }
        updateChecking = true;
        updateManual = manual;
        setUpdateStatus(t("正在检测新版本…", "Checking for updates…"));
        final int seq = ++updateSeq;
        final String current = currentVersion();
        if (manual || autoInitial) {
            Toast.makeText(this, t("正在检测新版本…", "Checking for updates…"), Toast.LENGTH_LONG).show();
        }
        UpdateChecker.checkAsync(UPDATE_API, current, new UpdateChecker.Callback() {
            @Override
            public void onResult(final UpdateChecker.Result result) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (seq != updateSeq) return;
                        updateChecking = false;
                        boolean requested = manual || updateManual;
                        updateManual = false;
                        if (isFinishing()) return;
                        if (Build.VERSION.SDK_INT >= 17 && isDestroyed()) return;
                        handleUpdateResult(result, requested, autoInitial);
                    }
                });
            }
        });
    }

    private void handleUpdateResult(UpdateChecker.Result result, boolean manual, boolean autoInitial) {
        if (result.ok && result.hasUpdate) {
            setUpdateStatus(t("发现新版本 v", "New version found: v") + result.latestVersion);
            if (manual || !anyDialogShowing()) {
                showUpdateDialog(result);
            } else {
                // 有其它弹窗时不丢弃新版本结果，待弹窗关闭后自动补弹
                pendingAutoUpdate = result;
            }
        } else if (result.ok) {
            setUpdateStatus(t("已是最新版本 v", "Up to date: v") + currentVersion());
            if (manual) {
                showUpdateDialog(result);
            } else if (autoInitial) {
                Toast.makeText(this, t("自动检测完成：已是最新版本 v", "Auto check: up to date, v") + currentVersion(), Toast.LENGTH_LONG).show();
            }
        } else {
            setUpdateStatus(t("检测失败，点「检测新版本」重试", "Check failed, tap Check for updates to retry"));
            if (manual) {
                showUpdateDialog(result);
            } else if (autoInitial) {
                Toast.makeText(this, t("自动检测更新未成功，可在 设置 → 关于 中重试", "Auto update check failed. Retry in Settings → About"), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void flushPendingAutoUpdate() {
        if (pendingAutoUpdate == null || isFinishing()) return;
        if (Build.VERSION.SDK_INT >= 17 && isDestroyed()) return;
        if (anyDialogShowing()) return;
        UpdateChecker.Result r = pendingAutoUpdate;
        pendingAutoUpdate = null;
        showUpdateDialog(r);
    }

    private void showUpdateDialog(UpdateChecker.Result result) {
        dismissSettings();
        if (aboutDialog != null && aboutDialog.isShowing()) aboutDialog.dismiss();
        if (updateDialog != null && updateDialog.isShowing()) updateDialog.dismiss();
        updateDialog = dialogs.showUpdate(result);
    }

    // ------------------------------------------------------------------ 导入模组

    @Override
    public void pickModPackage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQ_MOD_IMPORT);
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                fallback.addCategory(Intent.CATEGORY_OPENABLE);
                fallback.setType("*/*");
                startActivityForResult(Intent.createChooser(fallback, t("选择模组压缩包", "Choose mod package")), REQ_MOD_IMPORT);
            } catch (Exception e2) {
                Toast.makeText(this, t("无法打开文件选择器", "No file picker available"), Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_MOD_IMPORT || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        importModFromUri(data.getData());
    }

    private void importModFromUri(Uri uri) {
        if (mods == null) return;
        InputStream in = null;
        try {
            in = getContentResolver().openInputStream(uri);
            if (in == null) throw new IOException("cannot open file");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int total = 0;
            int r;
            while ((r = in.read(buf)) > 0) {
                total += r;
                if (total > ModRuntime.MAX_PACKAGE_BYTES) throw new IOException("file too large (limit 2 MB)");
                bo.write(buf, 0, r);
            }
            ModRuntime.ImportResult res = mods.importZip(bo.toByteArray());
            if (!res.ok) {
                Toast.makeText(this, t("导入失败：", "Import failed: ") + res.error, Toast.LENGTH_LONG).show();
                return;
            }
            mods.loadAll();
            mods.setEnabled(res.modId, true);
            session.onModsChanged();
            settingsUi.rebuildModsUi();
            refreshUi();
            Toast.makeText(this, t("已导入模组：", "Imported mod: ") + res.name
                    + t("（API v" + res.apiVersion + (res.assetCount > 0 ? " · " + res.assetCount + " 资源" : "") + "）",
                            " (API v" + res.apiVersion + (res.assetCount > 0 ? " · " + res.assetCount + " assets" : "") + ")"),
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, t("导入失败：", "Import failed: ") + (e.getMessage() == null ? e.toString() : e.getMessage()), Toast.LENGTH_LONG).show();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    // ------------------------------------------------------------------ HUD 回调与系统 UI

    @Override
    public void postHud(final String hud, final String status) {
        postHud(hud, status, "");
    }

    @Override
    public void postHud(final String hud, final String status, final String side) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (MainActivity.this.hud != null) MainActivity.this.hud.postHud(hud, status, side);
            }
        });
    }

    private void hideSystemUi() {
        if (Build.VERSION.SDK_INT >= 19) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (hud != null) hud.stop();
        if (currentGameView instanceof GLSurfaceView) {
            ((GLSurfaceView) currentGameView).onPause();
        } else if (currentGameView instanceof VulkanView) {
            ((VulkanView) currentGameView).onPause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        // onCreate 阶段 DecorView 尚未 attach，窗口 token 可能为空；attach 后升级为顶层面板，
        // 确保设置/关于等 Dialog 及其变暗遮罩都不会覆盖右下角引擎标识。
        if (watermark != null && watermark.windowParams() == null && themeRoot != null) {
            BrandWatermark top = BrandWatermark.attachTopmost(this);
            if (top != null) {
                themeRoot.removeView(watermark);
                watermark = top;
            }
        }
        if (hud != null) hud.start();
        if (currentGameView instanceof GLSurfaceView) {
            ((GLSurfaceView) currentGameView).onResume();
        } else if (currentGameView instanceof VulkanView) {
            ((VulkanView) currentGameView).onResume();
        }
        applySurfaceFrameRate();
        flushPendingAutoUpdate();
        if (lastAutoCheckMs > 0 && System.currentTimeMillis() - lastAutoCheckMs >= AUTO_CHECK_INTERVAL_MS) {
            startAutoUpdateCheck(false);
        }
    }

    @Override
    protected void onDestroy() {
        if (watermark != null) watermark.detach();
        com.rimebreakout.ui.Motion.cancelAll();
        if (hud != null) hud.stop();
        if (currentGameView instanceof GLSurfaceView) {
            ((GLSurfaceView) currentGameView).onPause();
        } else if (currentGameView instanceof VulkanView) {
            ((VulkanView) currentGameView).onPause();
        }
        if (settingsUi != null && settingsUi.dialog() != null && settingsUi.dialog().isShowing()) settingsUi.dialog().dismiss();
        if (aboutDialog != null && aboutDialog.isShowing()) aboutDialog.dismiss();
        if (updateDialog != null && updateDialog.isShowing()) updateDialog.dismiss();
        if (session != null) session.dispose();
        super.onDestroy();
    }
}
