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
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.Locale;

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
    private TextView settingsView;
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
    private int lang = 1;
    private float sens = GameCore.SENS_DEFAULT;
    private int rendererMode = 0;
    private int openDialogs = 0;
    private String hudText = "";
    private String statusText = "";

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

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

        session = new GameSession(this);
        session.setLanguage(lang);
        session.setSensitivity(sens);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF050914);
        gameContainer = new FrameLayout(this);
        root.addView(gameContainer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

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

        settingsView = new TextView(this);
        settingsView.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        settingsView.setTextSize(14f);
        settingsView.setTextColor(0xFFCFE9FF);
        settingsView.setGravity(Gravity.CENTER);
        settingsView.setIncludeFontPadding(false);
        settingsView.setLetterSpacing(0.06f);
        settingsView.setPadding(dp(15), dp(8), dp(15), dp(8));
        settingsView.setBackground(makePillBg(false));
        settingsView.setClickable(true);
        settingsView.setFocusable(true);
        settingsView.setText(t("设置", "Settings"));
        settingsView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });
        FrameLayout.LayoutParams gl = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        gl.topMargin = dp(10);
        gl.rightMargin = dp(14);
        root.addView(settingsView, gl);

        setContentView(root);
        installGameView();
        checkForUpdates(false);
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

        LinearLayout cols = new LinearLayout(this);
        cols.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams colsp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        colsp.topMargin = dp(10);
        box.addView(cols, colsp);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        llp.rightMargin = dp(12);
        cols.addView(left, llp);

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        rlp.leftMargin = dp(12);
        cols.addView(right, rlp);

        dlgLangLabel = makeLabel("", 14f, 0xFFCFE9FF, false);
        left.addView(dlgLangLabel);

        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        dlgBtnZh = makePill("中文", lang == 0, 14f);
        dlgBtnEn = makePill("English", lang == 1, 14f);
        LinearLayout.LayoutParams zlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        zlp.rightMargin = dp(4);
        langRow.addView(dlgBtnZh, zlp);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        elp.leftMargin = dp(4);
        langRow.addView(dlgBtnEn, elp);
        LinearLayout.LayoutParams lrp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lrp.topMargin = dp(6);
        left.addView(langRow, lrp);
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

        dlgRendererLabel = makeLabel("", 14f, 0xFFCFE9FF, false);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rl.topMargin = dp(10);
        left.addView(dlgRendererLabel, rl);

        LinearLayout renderRow = new LinearLayout(this);
        renderRow.setOrientation(LinearLayout.HORIZONTAL);
        dlgBtnGl = makePill("OpenGL", rendererMode == 0, 14f);
        dlgBtnVk = makePill("Vulkan", rendererMode == 1, 14f);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        glp.rightMargin = dp(4);
        renderRow.addView(dlgBtnGl, glp);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        vlp.leftMargin = dp(4);
        renderRow.addView(dlgBtnVk, vlp);
        LinearLayout.LayoutParams rrp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rrp.topMargin = dp(6);
        left.addView(renderRow, rrp);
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

        LinearLayout sensHead = new LinearLayout(this);
        sensHead.setOrientation(LinearLayout.HORIZONTAL);
        dlgSensLabel = makeLabel("", 14f, 0xFFCFE9FF, false);
        sensHead.addView(dlgSensLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgSensValue = makeLabel(String.format(Locale.US, "%.1f×", sens), 15f, 0xFF6FE7FF, true);
        dlgSensValue.setGravity(Gravity.END);
        sensHead.addView(dlgSensValue, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        right.addView(sensHead, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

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
        bp.topMargin = dp(4);
        right.addView(bar, bp);

        LinearLayout scaleRow = new LinearLayout(this);
        scaleRow.setOrientation(LinearLayout.HORIZONTAL);
        dlgLow = makeLabel("", 12f, 0xFF8FB3CC, false);
        dlgHigh = makeLabel("", 12f, 0xFF8FB3CC, false);
        dlgHigh.setGravity(Gravity.END);
        scaleRow.addView(dlgLow, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        scaleRow.addView(dlgHigh, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        right.addView(scaleRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        dlgSensHint = makeLabel("", 11.5f, 0xFF7FA2BE, false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = dp(4);
        right.addView(dlgSensHint, hp);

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
        arp.topMargin = dp(14);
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
        applyDialogStyle(dialog, 0.86f, 560);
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
        if (settingsView != null) {
            settingsView.setText(t("设置", "Settings"));
        }
        updateSettingsLanguage();
    }

    private void updateSettingsLanguage() {
        if (dlgTitle != null) dlgTitle.setText(t("设置", "Settings"));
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
        if (currentGameView instanceof GLSurfaceView) {
            ((GLSurfaceView) currentGameView).onResume();
        } else if (currentGameView instanceof VulkanView) {
            ((VulkanView) currentGameView).onResume();
        }
    }

    @Override
    protected void onDestroy() {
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
