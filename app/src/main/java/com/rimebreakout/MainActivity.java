package com.rimebreakout;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.rimebreakout.mod.ModRuntime;

public final class MainActivity extends Activity implements GameSession.HudSink {
    private static final String PREFS = "rime_breakout";
    private static final String GITHUB_URL = "https://github.com/WHTZwsh/rime-physics-engine";
    private static final String UPDATE_API = "https://api.github.com/repos/WHTZwsh/rime-breakout-3d/releases/latest";
    private static final String RELEASES_URL = "https://github.com/WHTZwsh/rime-breakout-3d/releases/latest";
    private static final String ABOUT_TEXT = "制作者：WHTZwsh\n 本游戏基于rime physics engine 引擎制作，游戏本体已开源，如果喜欢请给我们的项目点个 star！";

    private GameSession session;
    private FrameLayout gameContainer;
    private View currentGameView;
    private TextView hudView;
    private TextView statusView;
    private TextView sideHudView;
    private GearView settingsButton;
    private FrameLayout popupLayer;
    private SharedPreferences prefs;
    private Dialog settingsDialog;
    private Dialog aboutDialog;
    private Dialog updateDialog;
    private boolean updateChecking = false;
    private boolean updateManual = false;
    private TextView dlgTitle;
    private TextView dlgLangLabel;
    private TextView dlgRendererLabel;
    private TextView dlgSensLabel;
    private TextView dlgSensValue;
    private TextView dlgSensHint;
    private TextView dlgLow;
    private TextView dlgHigh;
    private TextView dlgAboutBtn;
    private TextView dlgCloseBtn;
    private TextView dlgBtnZh;
    private TextView dlgBtnEn;
    private TextView dlgBtnGl;
    private TextView dlgBtnVk;
    private TextView dlgSecDisplay;
    private TextView dlgSecControls;
    private TextView dlgSecGeneral;
    private TextView dlgLightLabel;
    private TextView dlgBtnLightOn;
    private TextView dlgBtnLightOff;
    private TextView dlgSecPopup;
    private TextView dlgPopupFontLabel;
    private TextView dlgPopupStrokeLabel;
    private TextView dlgPopupStrokeVal;
    private TextView dlgPopupColorLabel;
    private TextView[] dlgPopupFontPills;
    private TextView[] dlgPopupColorPills;
    private SeekBar dlgPopupStrokeBar;
    private TextView dlgSecMods;
    private TextView dlgImportMods;
    private LinearLayout modsHost;
    private ModRuntime mods;
    private boolean lighting = true;
    private int lang = 1;
    private float sens = GameCore.SENS_DEFAULT;
    private int rendererMode = 0;
    private int popupFont = 0;
    private int popupStrokeColor = 0xFF0B1424;
    private float popupStrokeWidth = 4f;
    private int openDialogs = 0;
    private String hudText = "";
    private String statusText = "";
    private String sideText = "";

    private static final int REQ_MOD_IMPORT = 4201;

    private final List<GameSession.PopupView> popupSnap = new ArrayList<>();
    private final Map<Integer, ScorePopupView> popupViews = new HashMap<>();
    private ScorePopupView popupPreview;
    private Typeface[] popupFonts;
    private boolean popupStyleDirty = false;
    private final float[] popupProj = new float[16];
    private final float[] popupLook = new float[16];
    private final float[] popupVp = new float[16];
    private final float[] popupIn = new float[4];
    private final float[] popupOut = new float[4];
    private boolean popupLoop = false;
    private final Runnable popupTicker = new Runnable() {
        @Override
        public void run() {
            if (!popupLoop || popupLayer == null) return;
            updatePopups();
            popupLayer.postOnAnimation(this);
        }
    };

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        lang = prefs.getInt("lang", 1) == 1 ? 1 : 0;
        sens = prefs.getFloat("sens", GameCore.SENS_DEFAULT);
        if (Float.isNaN(sens) || sens < GameCore.SENS_MIN) sens = GameCore.SENS_MIN;
        if (sens > GameCore.SENS_MAX) sens = GameCore.SENS_MAX;
        rendererMode = prefs.getInt("renderer", 0) == 1 ? 1 : 0;
        lighting = prefs.getBoolean("lighting", true);
        popupFont = prefs.getInt("popup_font", 0);
        popupStrokeColor = prefs.getInt("popup_stroke_color", 0xFF0B1424);
        popupStrokeWidth = clampStroke(prefs.getFloat("popup_stroke_width", 4f));

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

        session = new GameSession(this);
        session.setLanguage(lang);
        session.setSensitivity(sens);
        session.setLighting(lighting);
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
        root.setBackgroundColor(0xFF050914);
        gameContainer = new FrameLayout(this);
        root.addView(gameContainer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        popupLayer = new FrameLayout(this);
        popupLayer.setClickable(false);
        popupLayer.setFocusable(false);
        root.addView(popupLayer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        hudView = new TextView(this);
        hudView.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        hudView.setTextSize(17f);
        hudView.setTextColor(0xFFE8F8FF);
        hudView.setShadowLayer(6f, 0f, 2f, 0xDD000000);
        hudView.setLetterSpacing(0.08f);
        hudView.setIncludeFontPadding(false);
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hl.topMargin = dp(14);
        root.addView(hudView, hl);

        sideHudView = new TextView(this);
        sideHudView.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        sideHudView.setTextSize(22f);
        sideHudView.setTextColor(0xFFFFE66D);
        sideHudView.setShadowLayer(8f, 0f, 2f, 0xEE000000);
        sideHudView.setLetterSpacing(0.06f);
        sideHudView.setIncludeFontPadding(false);
        sideHudView.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        sideHudView.setVisibility(View.GONE);
        FrameLayout.LayoutParams shl = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL);
        shl.leftMargin = dp(16);
        root.addView(sideHudView, shl);

        statusView = new TextView(this);
        statusView.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        statusView.setTextSize(21f);
        statusView.setTextColor(0xFF9FF6FF);
        statusView.setShadowLayer(8f, 0f, 2f, 0xEE000000);
        statusView.setLetterSpacing(0.1f);
        statusView.setIncludeFontPadding(false);
        statusView.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        sl.bottomMargin = dp(12);
        root.addView(statusView, sl);

        settingsButton = new GearView(this);
        settingsButton.setContentDescription(t("设置", "Settings"));
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });
        FrameLayout.LayoutParams gl = new FrameLayout.LayoutParams(dp(46), dp(46), Gravity.TOP | Gravity.END);
        gl.topMargin = dp(8);
        gl.rightMargin = dp(12);
        root.addView(settingsButton, gl);

        setContentView(root);
        installGameView();
        checkForUpdates(false);
        startPopupLoop();
    }

    // ------------------------------------------------------------------ 积分跳字层

    private void startPopupLoop() {
        if (popupLayer == null || popupLoop) return;
        popupLoop = true;
        popupLayer.removeCallbacks(popupTicker);
        popupLayer.postOnAnimation(popupTicker);
    }

    private void stopPopupLoop() {
        popupLoop = false;
        if (popupLayer != null) popupLayer.removeCallbacks(popupTicker);
    }

    private static float clampStroke(float v) {
        if (Float.isNaN(v)) return 4f;
        return Math.max(0f, Math.min(12f, v));
    }

    private Typeface popupTypeface() {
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

    private void applyPopupStyle(ScorePopupView v, String label, boolean crit) {
        float density = getResources().getDisplayMetrics().density;
        float baseSp = crit ? 24f : 20f;
        v.style(label, crit, popupTypeface(), baseSp * density, popupStrokeWidth * density, popupStrokeColor);
    }

    private void refreshPopupPreview() {
        if (popupPreview != null) applyPopupStyle(popupPreview, "+120", true);
    }

    private void strokePopup(final ScorePopupView tv, final boolean crit) {
        applyPopupStyle(tv, tv.label(), crit);
    }

    private void updatePopups() {
        if (popupLayer == null || session == null) return;
        if (popupStyleDirty) {
            popupStyleDirty = false;
            for (ScorePopupView v : popupViews.values()) {
                strokePopup(v, v.isCritLabel());
            }
            refreshPopupPreview();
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
        Set<Integer> seen = new HashSet<>();
        for (GameSession.PopupView p : popupSnap) {
            seen.add(p.id);
            ScorePopupView tv = popupViews.get(p.id);
            if (tv == null) {
                tv = new ScorePopupView(this);
                popupLayer.addView(tv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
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
                tv.layout(Math.round(sx - tw * 0.5f), Math.round(sy - th * 0.5f), Math.round(sx + tw * 0.5f), Math.round(sy + th * 0.5f));
            }
            tv.setVisibility(View.VISIBLE);
            tv.setX(sx - tw * 0.5f);
            tv.setY(sy - th * 0.5f);
            float fadeIn = Math.min(1f, t / 0.10f);
            float fadeOut = Math.min(1f, (1f - t) / 0.32f);
            tv.setAlpha(Math.max(0f, Math.min(1f, Math.min(fadeIn, fadeOut))));
            float scale = p.crit ? 1.14f : 1.0f;
            if (t < 0.16f) scale *= 0.80f + 0.34f * (t / 0.16f);
            tv.setScaleX(scale);
            tv.setScaleY(scale);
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

    // ------------------------------------------------------------------ 导入模组

    private void pickModPackage() {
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
            rebuildModsUi();
            updateSettingsLanguage();
            Toast.makeText(this, t("已导入模组：", "Imported mod: ") + res.name, Toast.LENGTH_SHORT).show();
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

    private String t(String zh, String en) {
        return lang == 1 ? en : zh;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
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
            gl.setEGLContextClientVersion(2);
            gl.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
            gl.setRenderer(new GameRenderer(session));
            gl.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
            gl.setPreserveEGLContextOnPause(true);
            currentGameView = gl;
        }
        gameContainer.addView(currentGameView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        currentGameView.setOnTouchListener(touchListener);
        if (currentGameView instanceof GLSurfaceView) {
            ((GLSurfaceView) currentGameView).onResume();
        } else {
            ((VulkanView) currentGameView).onResume();
        }
        updateSettingsLanguage();
    }

    private void onVulkanFailed() {
        if (rendererMode == 1) {
            rendererMode = 0;
            prefs.edit().putInt("renderer", 0).apply();
            installGameView();
        }
    }

    private void applyRenderer(int mode) {
        if (mode == rendererMode) {
            return;
        }
        rendererMode = mode;
        prefs.edit().putInt("renderer", rendererMode).apply();
        installGameView();
    }

    private GradientDrawable panelBg() {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(18));
        g.setColor(0xF50A1222);
        g.setStroke(dp(1), 0x6646D6E8);
        return g;
    }

    private GradientDrawable makePillBg(boolean selected) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(20));
        g.setColor(selected ? 0xFF6FE7FF : 0xEE13223A);
        g.setStroke(dp(1), selected ? 0xFF9FF6FF : 0x6676A7D0);
        return g;
    }

    private TextView makePill(String text, boolean selected, float sp) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(sp);
        v.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        v.setTextColor(selected ? 0xFF052033 : 0xFFCFE9FF);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setPadding(dp(14), dp(9), dp(14), dp(9));
        v.setBackground(makePillBg(selected));
        v.setClickable(true);
        v.setFocusable(true);
        return v;
    }

    private TextView makeLabel(String text, float sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        v.setIncludeFontPadding(false);
        return v;
    }

    private void stylePill(TextView v, boolean selected) {
        if (v == null) return;
        v.setBackground(makePillBg(selected));
        v.setTextColor(selected ? 0xFF052033 : 0xFFCFE9FF);
    }

    private void applyDialogStyle(Dialog dialog, float fraction, int maxDpWidth) {
        Window w = dialog.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = 0.62f;
        lp.width = WindowManager.LayoutParams.MATCH_PARENT;
        lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
        w.setAttributes(lp);
        int screen = getResources().getDisplayMetrics().widthPixels;
        int target = Math.min(dp(maxDpWidth), (int) (screen * fraction));
        w.setLayout(target, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    private void trackDialog(final Dialog dialog) {
        openDialogs++;
        session.setPaused(true);
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                openDialogs = Math.max(0, openDialogs - 1);
                if (openDialogs == 0) {
                    session.setPaused(false);
                }
                if (dialog == settingsDialog) {
                    settingsDialog = null;
                    dlgTitle = null;
                    dlgLangLabel = null;
                    dlgRendererLabel = null;
                    dlgSensLabel = null;
                    dlgSensValue = null;
                    dlgSensHint = null;
                    dlgLow = null;
                    dlgHigh = null;
                    dlgAboutBtn = null;
                    dlgCloseBtn = null;
                    dlgBtnZh = null;
                    dlgBtnEn = null;
                    dlgBtnGl = null;
                    dlgBtnVk = null;
                    dlgSecDisplay = null;
                    dlgSecControls = null;
                    dlgSecGeneral = null;
                    dlgLightLabel = null;
                    dlgBtnLightOn = null;
                    dlgBtnLightOff = null;
                    dlgSecPopup = null;
                    dlgPopupFontLabel = null;
                    dlgPopupStrokeLabel = null;
                    dlgPopupStrokeVal = null;
                    dlgPopupColorLabel = null;
                    dlgPopupFontPills = null;
                    dlgPopupColorPills = null;
                    dlgPopupStrokeBar = null;
                    popupPreview = null;
                    dlgSecMods = null;
                    dlgImportMods = null;
                    modsHost = null;
                }
                if (dialog == aboutDialog) {
                    aboutDialog = null;
                }
                if (dialog == updateDialog) {
                    updateDialog = null;
                }
            }
        });
    }

    private LinearLayout makeSection(TextView title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(14));
        g.setColor(0x99101E34);
        g.setStroke(dp(1), 0x3346D6E8);
        card.setBackground(g);
        card.setPadding(dp(14), dp(10), dp(14), dp(12));
        title.setTextSize(12.5f);
        title.setTextColor(0xFF6FE7FF);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        title.setLetterSpacing(0.12f);
        title.setIncludeFontPadding(false);
        card.addView(title);
        return card;
    }

    private void addRow(LinearLayout card, TextView label, View control, boolean top) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = top ? dp(8) : dp(6);
        row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(control, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.addView(row, lp);
    }

    private LinearLayout pillGroup(int pillWidthDp, TextView a, TextView b) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(dp(pillWidthDp), LinearLayout.LayoutParams.WRAP_CONTENT);
        p1.rightMargin = dp(6);
        row.addView(a, p1);
        row.addView(b, new LinearLayout.LayoutParams(dp(pillWidthDp), LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private LinearLayout.LayoutParams sectionLp(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    private void applyWindowBox(Dialog dialog, int width, int height) {
        Window w = dialog.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = 0.62f;
        lp.width = width;
        lp.height = height;
        lp.gravity = Gravity.CENTER;
        w.setAttributes(lp);
    }

    private void showSettings() {
        if (settingsDialog != null && settingsDialog.isShowing()) return;
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(14), dp(20), dp(14));
        box.setBackground(panelBg());

        dlgTitle = makeLabel("", 20f, 0xFF9FF6FF, true);
        box.addView(dlgTitle);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        dlgSecDisplay = makeLabel("", 12.5f, 0xFF6FE7FF, true);
        LinearLayout displayCard = makeSection(dlgSecDisplay);

        dlgRendererLabel = makeLabel("", 14f, 0xFFE0F2FF, false);
        dlgBtnGl = makePill("OpenGL", rendererMode == 0, 13.5f);
        dlgBtnVk = makePill("Vulkan", rendererMode == 1, 13.5f);
        dlgBtnGl.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyRenderer(0);
            }
        });
        dlgBtnVk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyRenderer(1);
            }
        });
        addRow(displayCard, dlgRendererLabel, pillGroup(82, dlgBtnGl, dlgBtnVk), true);

        dlgLightLabel = makeLabel("", 14f, 0xFFE0F2FF, false);
        dlgBtnLightOn = makePill("", lighting, 13.5f);
        dlgBtnLightOff = makePill("", !lighting, 13.5f);
        dlgBtnLightOn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyLighting(true);
            }
        });
        dlgBtnLightOff.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyLighting(false);
            }
        });
        addRow(displayCard, dlgLightLabel, pillGroup(58, dlgBtnLightOn, dlgBtnLightOff), false);

        dlgSecControls = makeLabel("", 12.5f, 0xFF6FE7FF, true);
        LinearLayout controlsCard = makeSection(dlgSecControls);

        LinearLayout sensHead = new LinearLayout(this);
        sensHead.setOrientation(LinearLayout.HORIZONTAL);
        dlgSensLabel = makeLabel("", 14f, 0xFFE0F2FF, false);
        sensHead.addView(dlgSensLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgSensValue = makeLabel(String.format(Locale.US, "%.1f×", sens), 15f, 0xFF6FE7FF, true);
        dlgSensValue.setGravity(Gravity.END);
        sensHead.addView(dlgSensValue, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        controlsCard.addView(sensHead, sectionLp(8));

        SeekBar bar = new SeekBar(this);
        bar.setMax(Math.round((GameCore.SENS_MAX - GameCore.SENS_MIN) / 0.1f));
        bar.setProgress(Math.round((sens - GameCore.SENS_MIN) / 0.1f));
        bar.getProgressDrawable().setTint(0xFF4DD9F0);
        bar.getThumb().setTint(0xFF6FE7FF);
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = GameCore.SENS_MIN + progress * 0.1f;
                sens = Math.max(GameCore.SENS_MIN, Math.min(GameCore.SENS_MAX, Math.round(v * 10f) / 10f));
                session.setSensitivity(sens);
                prefs.edit().putFloat("sens", sens).apply();
                if (dlgSensValue != null) {
                    dlgSensValue.setText(String.format(Locale.US, "%.1f×", sens));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(2);
        controlsCard.addView(bar, bp);

        LinearLayout scaleRow = new LinearLayout(this);
        scaleRow.setOrientation(LinearLayout.HORIZONTAL);
        dlgLow = makeLabel("", 12f, 0xFF8FB3CC, false);
        dlgHigh = makeLabel("", 12f, 0xFF8FB3CC, false);
        dlgHigh.setGravity(Gravity.END);
        scaleRow.addView(dlgLow, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        scaleRow.addView(dlgHigh, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        controlsCard.addView(scaleRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        dlgSensHint = makeLabel("", 11.5f, 0xFF7FA2BE, false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = dp(4);
        controlsCard.addView(dlgSensHint, hp);

        dlgSecGeneral = makeLabel("", 12.5f, 0xFF6FE7FF, true);
        LinearLayout generalCard = makeSection(dlgSecGeneral);

        dlgLangLabel = makeLabel("", 14f, 0xFFE0F2FF, false);
        dlgBtnZh = makePill("中文", lang == 0, 13.5f);
        dlgBtnEn = makePill("English", lang == 1, 13.5f);
        dlgBtnZh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyLanguage(0);
            }
        });
        dlgBtnEn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyLanguage(1);
            }
        });
        addRow(generalCard, dlgLangLabel, pillGroup(72, dlgBtnZh, dlgBtnEn), true);

        content.addView(displayCard, sectionLp(10));
        content.addView(controlsCard, sectionLp(10));
        content.addView(generalCard, sectionLp(10));

        dlgSecPopup = makeLabel("", 12.5f, 0xFF6FE7FF, true);
        LinearLayout popupCard = makeSection(dlgSecPopup);
        popupPreview = new ScorePopupView(this);
        FrameLayout previewBox = new FrameLayout(this);
        FrameLayout.LayoutParams prLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        previewBox.addView(popupPreview, prLp);
        popupCard.addView(previewBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(62)));
        refreshPopupPreview();

        dlgPopupFontLabel = makeLabel("", 14f, 0xFFE0F2FF, false);
        final String[] fontNames = {t("圆润", "Round"), t("胖圆", "Plump"), t("卡通", "Chubby")};
        dlgPopupFontPills = new TextView[fontNames.length];
        LinearLayout fontRow = new LinearLayout(this);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < fontNames.length; i++) {
            final int idx = i;
            TextView pill = makePill(fontNames[i], popupFont == i, 12.5f);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    popupFont = idx;
                    prefs.edit().putInt("popup_font", popupFont).apply();
                    for (int k = 0; k < dlgPopupFontPills.length; k++) stylePill(dlgPopupFontPills[k], k == popupFont);
                    popupStyleDirty = true;
                    refreshPopupPreview();
                }
            });
            dlgPopupFontPills[i] = pill;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(5);
            fontRow.addView(pill, lp);
        }
        addRow(popupCard, dlgPopupFontLabel, fontRow, true);

        LinearLayout strokeHead = new LinearLayout(this);
        strokeHead.setOrientation(LinearLayout.HORIZONTAL);
        dlgPopupStrokeLabel = makeLabel("", 14f, 0xFFE0F2FF, false);
        strokeHead.addView(dlgPopupStrokeLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgPopupStrokeVal = makeLabel(String.format(Locale.US, "%.1f", popupStrokeWidth), 14f, 0xFF6FE7FF, true);
        strokeHead.addView(dlgPopupStrokeVal);
        popupCard.addView(strokeHead, sectionLp(8));
        dlgPopupStrokeBar = new SeekBar(this);
        dlgPopupStrokeBar.setMax(120);
        dlgPopupStrokeBar.setProgress(Math.round(popupStrokeWidth * 10f));
        dlgPopupStrokeBar.getProgressDrawable().setTint(0xFF4DD9F0);
        dlgPopupStrokeBar.getThumb().setTint(0xFF6FE7FF);
        dlgPopupStrokeBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        dlgPopupStrokeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                popupStrokeWidth = clampStroke(progress / 10f);
                prefs.edit().putFloat("popup_stroke_width", popupStrokeWidth).apply();
                if (dlgPopupStrokeVal != null) dlgPopupStrokeVal.setText(String.format(Locale.US, "%.1f", popupStrokeWidth));
                popupStyleDirty = true;
                refreshPopupPreview();
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        popupCard.addView(dlgPopupStrokeBar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        dlgPopupColorLabel = makeLabel("", 14f, 0xFFE0F2FF, false);
        final int[] colors = {0xFF0B1424, 0xFF000000, 0xFF6FE7FF, 0xFFFF5C8A, 0xFFFFE066};
        final String[] colorNames = {t("深蓝", "Navy"), t("黑", "Black"), t("青", "Cyan"), t("粉", "Pink"), t("金", "Gold")};
        dlgPopupColorPills = new TextView[colors.length];
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < colors.length; i++) {
            final int idx = i;
            TextView pill = makePill(colorNames[i], popupStrokeColor == colors[i], 11.5f);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    popupStrokeColor = colors[idx];
                    prefs.edit().putInt("popup_stroke_color", popupStrokeColor).apply();
                    for (int k = 0; k < dlgPopupColorPills.length; k++) stylePill(dlgPopupColorPills[k], colors[k] == popupStrokeColor);
                    popupStyleDirty = true;
                    refreshPopupPreview();
                }
            });
            dlgPopupColorPills[i] = pill;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(4);
            colorRow.addView(pill, lp);
        }
        addRow(popupCard, dlgPopupColorLabel, colorRow, true);
        content.addView(popupCard, sectionLp(10));

        dlgSecMods = makeLabel("", 12.5f, 0xFF6FE7FF, true);
        LinearLayout modsCard = makeSection(dlgSecMods);
        dlgImportMods = makePill("", true, 13f);
        dlgImportMods.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickModPackage();
            }
        });
        LinearLayout.LayoutParams importLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        importLp.topMargin = dp(8);
        modsCard.addView(dlgImportMods, importLp);
        modsHost = new LinearLayout(this);
        modsHost.setOrientation(LinearLayout.VERTICAL);
        modsCard.addView(modsHost, sectionLp(6));
        rebuildModsUi();
        content.addView(modsCard, sectionLp(10));

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int targetW = Math.min(dp(620), (int) (screenW * 0.9f));
        int maxH = (int) (screenH * 0.86f);
        int contentW = targetW - dp(40);
        content.measure(View.MeasureSpec.makeMeasureSpec(contentW, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int contentH = content.getMeasuredHeight();
        int reserved = dp(112);
        int scrollH = Math.min(contentH, Math.max(dp(120), maxH - reserved));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        scroll.addView(content, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, scrollH);
        slp.topMargin = dp(8);
        box.addView(scroll, slp);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        dlgAboutBtn = makePill("", false, 15f);
        dlgCloseBtn = makePill("", true, 15f);
        LinearLayout.LayoutParams abp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        abp.rightMargin = dp(5);
        actionRow.addView(dlgAboutBtn, abp);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = dp(5);
        actionRow.addView(dlgCloseBtn, clp);
        LinearLayout.LayoutParams arp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        arp.topMargin = dp(12);
        box.addView(actionRow, arp);
        dlgAboutBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        });
        dlgCloseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        updateSettingsLanguage();
        settingsDialog = dialog;
        dialog.setContentView(box);
        dialog.setCanceledOnTouchOutside(true);
        trackDialog(dialog);
        dialog.show();
        applyWindowBox(dialog, targetW, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    private void applyLighting(boolean value) {
        lighting = value;
        prefs.edit().putBoolean("lighting", lighting).apply();
        session.setLighting(lighting);
        updateSettingsLanguage();
    }

    // ------------------------------------------------------------------ 模组设置分区

    private void rebuildModsUi() {
        if (modsHost == null || mods == null) return;
        modsHost.removeAllViews();
        List<ModRuntime.Mod> list = mods.mods();
        if (list.isEmpty()) {
            TextView empty = makeLabel(t("暂无模组。将模组目录放入 files/rime/mods/ 后重启即可加载。",
                    "No mods yet. Place a mod folder under files/rime/mods/ and restart to load."), 12.5f, 0xFF8FB3CC, false);
            empty.setLineSpacing(dp(3), 1.0f);
            modsHost.addView(empty);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            ModRuntime.Mod m = list.get(i);
            modsHost.addView(buildModBlock(m), i == 0 ? sectionLp(2) : sectionLp(10));
        }
    }

    private LinearLayout buildModBlock(final ModRuntime.Mod m) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(12));
        g.setColor(0xC8122138);
        g.setStroke(dp(1), 0x3346D6E8);
        block.setBackground(g);
        block.setPadding(dp(12), dp(10), dp(12), dp(12));

        // 标题行：名称 + 开关
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        String name = m.failed ? m.id : m.manifest.displayName(lang);
        TextView title = makeLabel(name, 15f, 0xFFE0F2FF, true);
        title.setSingleLine(true);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView toggle = makePill("", m.enabled, 13f);
        toggle.setText(t("开", "On") + " / " + t("关", "Off"));
        toggle.setText(m.enabled ? t("已启用", "Enabled") : t("已关闭", "Off"));
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (m.failed || m.placeholder) return;
                mods.setEnabled(m.id, !m.enabled);
                toggle.setText(m.enabled ? t("已启用", "Enabled") : t("已关闭", "Off"));
                stylePill(toggle, m.enabled);
                rebuildModsUi();
            }
        });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = dp(8);
        head.addView(toggle, tlp);
        block.addView(head);

        String sub = m.manifest.version + (m.manifest.author.isEmpty() ? "" : " · " + m.manifest.author)
                + (m.builtin ? t(" · 内置", " · built-in") : "");
        TextView subView = makeLabel(sub, 11.5f, 0xFF7FA2BE, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(3);
        block.addView(subView, subLp);

        String desc = m.manifest.displayDescription(lang);
        if (!desc.isEmpty()) {
            TextView dv = makeLabel(desc, 12.5f, 0xFFB9D6EA, false);
            dv.setLineSpacing(dp(3), 1.0f);
            dv.setPadding(0, dp(6), 0, 0);
            block.addView(dv);
        }
        if (m.failed) {
            TextView err = makeLabel(t("加载失败: ", "Failed: ") + m.error, 12f, 0xFFFF9AA2, false);
            err.setLineSpacing(dp(2), 1.0f);
            err.setPadding(0, dp(6), 0, 0);
            block.addView(err);
            return block;
        }
        if (m.warnings.length() > 0) {
            TextView warn = makeLabel(t("警告: ", "Warning: ") + m.warnings, 11.5f, 0xFFF0C674, false);
            warn.setLineSpacing(dp(2), 1.0f);
            warn.setPadding(0, dp(6), 0, 0);
            block.addView(warn);
        }

        List<ModRuntime.SettingItem> items = mods.settingsFor(m.id);
        if (items.isEmpty()) return block;
        TextView sec = makeLabel(t("模组设置", "MOD SETTINGS"), 11f, 0xFF6FE7FF, true);
        sec.setPadding(0, dp(10), 0, 0);
        block.addView(sec);

        for (final ModRuntime.SettingItem it : items) {
            View row = buildSettingRow(m, it);
            if (row != null) {
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = dp(6);
                block.addView(row, rlp);
            }
        }
        return block;
    }

    private View buildSettingRow(final ModRuntime.Mod m, final ModRuntime.SettingItem it) {
        String label = lang == 1 ? it.labelEn : it.label;
        Object cur = m.settings.get(it.key);
        if (it.type.equals("label")) {
            TextView lv = makeLabel("§ " + label, 12f, 0xFFB9D6EA, false);
            lv.setLineSpacing(dp(2), 1.0f);
            return lv;
        }
        if (it.type.equals("button")) {
            final TextView btn = makePill(label, false, 12.5f);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mods.setSetting(m.id, it.key, 1);
                    Toast.makeText(MainActivity.this, label, Toast.LENGTH_SHORT).show();
                }
            });
            return btn;
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = makeLabel(label, 13.5f, 0xFFE0F2FF, false);
        row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.44f));

        if (it.type.equals("toggle")) {
            final TextView pill = makePill("", ModRuntime.boolOf(cur), 12.5f);
            pill.setText(ModRuntime.boolOf(cur) ? t("开", "On") : t("关", "Off"));
            stylePill(pill, ModRuntime.boolOf(cur));
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean nv = !ModRuntime.boolOf(m.settings.get(it.key));
                    mods.setSetting(m.id, it.key, nv);
                    pill.setText(nv ? t("开", "On") : t("关", "Off"));
                    stylePill(pill, nv);
                }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.leftMargin = dp(8);
            row.addView(pill, plp);
            return row;
        }
        if (it.type.equals("choice")) {
            LinearLayout opts = new LinearLayout(this);
            opts.setOrientation(LinearLayout.HORIZONTAL);
            opts.setGravity(Gravity.END);
            final List<String> values = it.optionValues;
            final List<String> labels = lang == 1 && it.optionLabelsEn.size() == values.size() ? it.optionLabelsEn : it.optionLabels;
            final TextView[] pills = new TextView[values.size()];
            for (int k = 0; k < values.size(); k++) {
                final int idx = k;
                String txt = k < labels.size() ? labels.get(k) : values.get(k);
                boolean sel = ModRuntime.str(cur, "").equals(values.get(k));
                pills[k] = makePill(txt, sel, 12f);
                pills[k].setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        mods.setSetting(m.id, it.key, values.get(idx));
                        for (int q = 0; q < pills.length; q++) stylePill(pills[q], q == idx);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                if (k > 0) lp.leftMargin = dp(5);
                opts.addView(pills[k], lp);
            }
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.56f);
            row.addView(opts, olp);
            return row;
        }
        if (it.type.equals("text")) {
            final android.widget.EditText ed = new android.widget.EditText(this);
            ed.setText(ModRuntime.str(cur, ""));
            ed.setTextSize(13f);
            ed.setTextColor(0xFFCFE9FF);
            ed.setSingleLine(true);
            ed.setBackground(makePillBg(false));
            ed.setPadding(dp(10), dp(7), dp(10), dp(7));
            ed.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                    mods.setSetting(m.id, it.key, ed.getText().toString());
                    return true;
                }
            });
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.56f);
            elp.leftMargin = dp(8);
            row.addView(ed, elp);
            return row;
        }
        // slider
        double val = ModRuntime.dbl(cur, it.def);
        double lo = Math.max(it.min, it.max == it.min ? it.min : Math.min(it.min, it.max));
        final double range = Math.abs(it.max - it.min);
        final double minV = Math.min(it.min, it.max);
        int steps = 100;
        SeekBar bar = new SeekBar(this);
        bar.setMax(steps);
        bar.setProgress(range <= 0.0 ? 0 : (int) Math.round((val - minV) / range * steps));
        bar.getProgressDrawable().setTint(0xFF4DD9F0);
        bar.getThumb().setTint(0xFF6FE7FF);
        bar.setPadding(dp(4), dp(4), dp(4), dp(4));
        final TextView valView = makeLabel(formatSlider(it, val), 12.5f, 0xFF6FE7FF, true);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                double raw = minV + (bar.getMax() == 0 ? 0.0 : range * (double) progress / (double) bar.getMax());
                double stepped = stepSnap(it, raw);
                mods.setSetting(m.id, it.key, stepped);
                valView.setText(formatSlider(it, stepped));
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(valView);
        box.addView(bar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.56f);
        blp.leftMargin = dp(8);
        row.addView(box, blp);
        return row;
    }

    private static double stepSnap(ModRuntime.SettingItem it, double v) {
        double step = it.step;
        if (step <= 0.0) return v;
        double lo = Math.min(it.min, it.max);
        double snapped = lo + Math.round((v - lo) / step) * step;
        if (snapped < lo) snapped = lo;
        double hi = Math.max(it.min, it.max);
        if (snapped > hi) snapped = hi;
        return snapped;
    }

    private static String formatSlider(ModRuntime.SettingItem it, double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6 && Math.abs(it.step - Math.rint(it.step)) < 1e-6) {
            return String.valueOf((long) Math.rint(v));
        }
        return String.format(Locale.US, "%.2f", v);
    }

    private String currentVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0";
        }
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
        }
    }

    private void openGithub() {
        openUrl(GITHUB_URL);
    }

    private void checkForUpdates(final boolean manual) {
        if (manual) updateManual = true;
        if (updateChecking) {
            if (manual) Toast.makeText(this, t("正在检测新版本…", "Checking for updates…"), Toast.LENGTH_SHORT).show();
            return;
        }
        updateChecking = true;
        final String current = currentVersion();
        if (manual) Toast.makeText(this, t("正在检测新版本…", "Checking for updates…"), Toast.LENGTH_SHORT).show();
        UpdateChecker.checkAsync(UPDATE_API, current, new UpdateChecker.Callback() {
            @Override
            public void onResult(final UpdateChecker.Result result) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateChecking = false;
                        boolean requested = updateManual || manual;
                        updateManual = false;
                        if (isFinishing()) return;
                        if (Build.VERSION.SDK_INT >= 17 && isDestroyed()) return;
                        if (result.ok && result.hasUpdate) {
                            if (requested || !anyDialogShowing()) {
                                showUpdateDialog(result);
                            }
                        } else if (requested) {
                            showUpdateDialog(result);
                        }
                    }
                });
            }
        });
    }

    private boolean anyDialogShowing() {
        return (settingsDialog != null && settingsDialog.isShowing())
                || (aboutDialog != null && aboutDialog.isShowing())
                || (updateDialog != null && updateDialog.isShowing());
    }

    private void showUpdateDialog(final UpdateChecker.Result result) {
        if (aboutDialog != null && aboutDialog.isShowing()) {
            aboutDialog.dismiss();
        }
        if (updateDialog != null && updateDialog.isShowing()) {
            updateDialog.dismiss();
        }
        final boolean hasUpdate = result.ok && result.hasUpdate;
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(18), dp(22), dp(16));
        box.setBackground(panelBg());

        String titleText;
        String msgText;
        if (!result.ok) {
            titleText = t("检测更新", "Check for updates");
            msgText = t("检测新版本失败，请检查网络后重试。", "Update check failed. Please check your network and try again.");
        } else if (hasUpdate) {
            titleText = t("发现新版本", "Update available");
            msgText = t("当前版本 v" + result.currentVersion + "，发现新版本 v" + result.latestVersion + "，是否跳转更新？",
                    "Current version v" + result.currentVersion + ", new version v" + result.latestVersion + " is available. Open the release page to update?");
        } else {
            titleText = t("检查更新", "Check for updates");
            msgText = t("当前版本 v" + result.currentVersion + " 已是最新版本，没有新版本。",
                    "Version v" + result.currentVersion + " is up to date. No new version is available.");
        }

        TextView title = makeLabel(titleText, 21f, 0xFF9FF6FF, true);
        box.addView(title);

        TextView msg = makeLabel(msgText, 15.5f, 0xFFE6F5FF, false);
        msg.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(12);
        box.addView(msg, mlp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        if (hasUpdate) {
            TextView later = makePill(t("稍后", "Later"), false, 15f);
            TextView update = makePill(t("前往更新", "Update"), true, 15f);
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp1.rightMargin = dp(5);
            row.addView(later, lp1);
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp2.leftMargin = dp(5);
            row.addView(update, lp2);
            later.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
            update.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    String target = result.releaseUrl;
                    if (target == null || !target.startsWith("http")) {
                        target = RELEASES_URL;
                    }
                    openUrl(target);
                }
            });
        } else {
            TextView ok = makePill(t("确定", "OK"), true, 15f);
            row.addView(ok, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            ok.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(16);
        box.addView(row, rlp);

        updateDialog = dialog;
        dialog.setContentView(box);
        dialog.setCanceledOnTouchOutside(true);
        trackDialog(dialog);
        dialog.show();
        applyDialogStyle(dialog, 0.74f, 480);
    }

    private void showAbout() {
        if (aboutDialog != null && aboutDialog.isShowing()) return;
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(18), dp(22), dp(16));
        box.setBackground(panelBg());

        TextView title = makeLabel(t("关于", "About"), 21f, 0xFF9FF6FF, true);
        box.addView(title);

        TextView msg = new TextView(this);
        msg.setText(ABOUT_TEXT);
        msg.setTextSize(15.5f);
        msg.setTextColor(0xFFE6F5FF);
        msg.setLineSpacing(dp(5), 1.0f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(14);
        box.addView(msg, mlp);

        TextView checkBtn = makePill(t("检测新版本", "Check for updates"), false, 15f);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(12);
        box.addView(checkBtn, ulp);
        checkBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkForUpdates(true);
            }
        });

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        TextView close = makePill(t("关闭", "Close"), true, 15f);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.rightMargin = dp(10);
        bottom.addView(close, clp);

        Bitmap ghBitmap = null;
        try {
            InputStream is = getAssets().open("github_icon.png");
            ghBitmap = BitmapFactory.decodeStream(is);
            is.close();
        } catch (Exception e) {
            ghBitmap = null;
        }
        ImageView ghBtn = new ImageView(this);
        ghBtn.setBackground(makePillBg(false));
        ghBtn.setPadding(dp(11), dp(11), dp(11), dp(11));
        ghBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (ghBitmap != null) {
            ghBtn.setImageBitmap(ghBitmap);
            ghBtn.setColorFilter(0xFFCFE9FF);
        } else {
            ghBtn.setImageResource(android.R.drawable.ic_menu_share);
            ghBtn.setColorFilter(0xFFCFE9FF);
        }
        ghBtn.setClickable(true);
        ghBtn.setFocusable(true);
        ghBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGithub();
            }
        });
        bottom.addView(ghBtn, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(12);
        box.addView(bottom, blp);

        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        aboutDialog = dialog;
        dialog.setContentView(box);
        dialog.setCanceledOnTouchOutside(true);
        trackDialog(dialog);
        dialog.show();
        applyDialogStyle(dialog, 0.78f, 500);
    }

    private void applyLanguage(int value) {
        lang = value == 1 ? 1 : 0;
        prefs.edit().putInt("lang", lang).apply();
        session.setLanguage(lang);
        if (settingsButton != null) {
            settingsButton.setContentDescription(t("设置", "Settings"));
        }
        updateSettingsLanguage();
    }

    private void updateSettingsLanguage() {
        if (dlgTitle != null) dlgTitle.setText(t("设置", "Settings"));
        if (dlgSecDisplay != null) dlgSecDisplay.setText(t("画面", "DISPLAY"));
        if (dlgSecControls != null) dlgSecControls.setText(t("操控", "CONTROLS"));
        if (dlgSecGeneral != null) dlgSecGeneral.setText(t("通用", "GENERAL"));
        if (dlgLightLabel != null) dlgLightLabel.setText(t("动态光影", "Dynamic lighting"));
        if (dlgBtnLightOn != null) {
            dlgBtnLightOn.setText(t("开", "On"));
            stylePill(dlgBtnLightOn, lighting);
        }
        if (dlgBtnLightOff != null) {
            dlgBtnLightOff.setText(t("关", "Off"));
            stylePill(dlgBtnLightOff, !lighting);
        }
        if (dlgSecPopup != null) dlgSecPopup.setText(t("积分跳字", "SCORE POPUPS"));
        if (dlgPopupFontLabel != null) dlgPopupFontLabel.setText(t("字体", "Font"));
        if (dlgPopupStrokeLabel != null) dlgPopupStrokeLabel.setText(t("描边粗细", "Stroke width"));
        if (dlgPopupColorLabel != null) dlgPopupColorLabel.setText(t("描边颜色", "Stroke color"));
        if (dlgPopupStrokeVal != null) dlgPopupStrokeVal.setText(String.format(Locale.US, "%.1f", popupStrokeWidth));
        if (dlgPopupFontPills != null) {
            String[] fn = {t("圆润", "Round"), t("胖圆", "Plump"), t("卡通", "Chubby")};
            for (int i = 0; i < dlgPopupFontPills.length; i++) {
                dlgPopupFontPills[i].setText(fn[i]);
                stylePill(dlgPopupFontPills[i], popupFont == i);
            }
        }
        if (dlgPopupColorPills != null) {
            int[] colors = {0xFF0B1424, 0xFF000000, 0xFF6FE7FF, 0xFFFF5C8A, 0xFFFFE066};
            String[] cn = {t("深蓝", "Navy"), t("黑", "Black"), t("青", "Cyan"), t("粉", "Pink"), t("金", "Gold")};
            for (int i = 0; i < dlgPopupColorPills.length; i++) {
                dlgPopupColorPills[i].setText(cn[i]);
                stylePill(dlgPopupColorPills[i], popupStrokeColor == colors[i]);
            }
        }
        if (dlgSecMods != null) dlgSecMods.setText(t("模组", "MODS"));
        if (dlgImportMods != null) dlgImportMods.setText(t("导入模组 (.zip)", "Import mod (.zip)"));
        if (dlgLangLabel != null) dlgLangLabel.setText(t("语言", "Language"));
        if (dlgRendererLabel != null) dlgRendererLabel.setText(t("渲染器", "Renderer"));
        if (dlgSensLabel != null) dlgSensLabel.setText(t("灵敏度", "Sensitivity"));
        if (dlgSensHint != null) dlgSensHint.setText(t("同时缩放触摸范围与挡板速度", "Scales touch range and paddle speed"));
        if (dlgLow != null) dlgLow.setText(t("低", "Low"));
        if (dlgHigh != null) dlgHigh.setText(t("高", "High"));
        if (dlgAboutBtn != null) dlgAboutBtn.setText(t("关于", "About"));
        if (dlgCloseBtn != null) dlgCloseBtn.setText(t("关闭", "Close"));
        if (dlgBtnZh != null) {
            dlgBtnZh.setText("中文");
            stylePill(dlgBtnZh, lang == 0);
        }
        if (dlgBtnEn != null) {
            dlgBtnEn.setText("English");
            stylePill(dlgBtnEn, lang == 1);
        }
        if (dlgBtnGl != null) {
            dlgBtnGl.setText("OpenGL");
            stylePill(dlgBtnGl, rendererMode == 0);
        }
        if (dlgBtnVk != null) {
            dlgBtnVk.setText("Vulkan");
            stylePill(dlgBtnVk, rendererMode == 1);
        }
    }

    @Override
    public void postHud(final String hud, final String status) {
        postHud(hud, status, "");
    }

    @Override
    public void postHud(final String hud, final String status, final String side) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (hudView == null) return;
                if (!hud.equals(hudText)) {
                    hudText = hud;
                    hudView.setText(hud);
                }
                if (!status.equals(statusText)) {
                    statusText = status;
                    statusView.setText(status);
                    statusView.setVisibility(status.isEmpty() ? View.INVISIBLE : View.VISIBLE);
                }
                if (sideHudView != null && !side.equals(sideText)) {
                    sideText = side;
                    sideHudView.setText(side.toUpperCase(Locale.US));
                    sideHudView.setVisibility(side.isEmpty() ? View.GONE : View.VISIBLE);
                }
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
        stopPopupLoop();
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
        startPopupLoop();
        if (currentGameView instanceof GLSurfaceView) {
            ((GLSurfaceView) currentGameView).onResume();
        } else if (currentGameView instanceof VulkanView) {
            ((VulkanView) currentGameView).onResume();
        }
    }

    @Override
    protected void onDestroy() {
        stopPopupLoop();
        if (settingsDialog != null && settingsDialog.isShowing()) {
            settingsDialog.dismiss();
        }
        if (aboutDialog != null && aboutDialog.isShowing()) {
            aboutDialog.dismiss();
        }
        if (updateDialog != null && updateDialog.isShowing()) {
            updateDialog.dismiss();
        }
        super.onDestroy();
    }
}
