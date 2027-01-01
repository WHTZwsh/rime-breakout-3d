package com.rimebreakout.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.rimebreakout.GameCore;
import com.rimebreakout.ScorePopupView;
import com.rimebreakout.mod.ModRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 主题化设置界面：外观与显示（风格 + 主题色）、画面、操控、通用、积分跳字与模组。 */
public final class SettingsUi {
    public interface Host extends HudLayer.Host {
        int lang();
        int rendererMode();
        boolean lighting();
        default boolean paddleTrail() { return true; }
        default void applyPaddleTrail(boolean value) { }
        float sens();
        int popupFont();
        void applyRenderer(int mode);
        void applyLighting(boolean value);
        void applyLanguage(int value);
        void setSensitivity(float value);
        void setPopupFont(int value);
        void setPopupStrokeWidth(float value);
        void setPopupStrokeColor(int value);
        default int uiStyle() { return Theme.STYLE_MD3; }
        default int uiAccent() { return 0; }
        default boolean updateCheckOnStart() { return true; }
        default boolean livelyMotion() { return false; }
        default void applyUiStyle(int style) { }
        default void applyAccent(int accent) { }
        default void applyUpdateCheckOnStart(boolean value) { }
        default void applyLivelyMotion(boolean value) { }
        ModRuntime mods();
        void pickModPackage();
        void showAbout();
        void dismissSettings();
        void onDialogOpened(Dialog dialog);
        void onModsChanged();
    }

    private static final int[] STROKE_COLORS = {0xFF0B1424, 0xFF000000, 0xFF6FE7FF, 0xFFFF5C8A, 0xFFFFE066};
    private static final String[] FONT_NAMES = {"圆润", "胖圆", "卡通"};
    private static final String[] FONT_NAMES_EN = {"Round", "Plump", "Chubby"};
    private static final String[] COLOR_NAMES = {"深蓝", "黑", "青", "粉", "金"};
    private static final String[] COLOR_NAMES_EN = {"Navy", "Black", "Cyan", "Pink", "Gold"};
    private static final String[] STYLE_TITLES = {"Hyper", "Classic", "Manga"};
    private static final String[] STYLE_SUBS = {"Hyper UI", "Clean Material 3", "Inked comic panels"};

    private final Context ctx;
    private final Host host;
    private final HudLayer hud;
    private Dialog dialog;

    private TextView dlgTitle;
    private TextView dlgSecAppearance;
    private TextView dlgStyleLabel;
    private TextView dlgAccentLabel;
    private TextView[] dlgStyleTitles;
    private TextView[] dlgStyleSubs;
    private Md3.AccentDotView[] dlgAccentDots;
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
    private Md3.Switch dlgLightSwitch;
    private TextView dlgTrailLabel;
    private Md3.Switch dlgTrailSwitch;
    private TextView dlgUpdateLabel;
    private Md3.Switch dlgUpdateSwitch;
    private TextView dlgLivelyLabel;
    private Md3.Switch dlgLivelySwitch;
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
    private ScorePopupView popupPreview;

    public SettingsUi(Context ctx, Host host, HudLayer hud) {
        this.ctx = ctx;
        this.host = host;
        this.hud = hud;
    }

    public Dialog dialog() {
        return dialog;
    }

    private String t(String zh, String en) {
        return host.t(zh, en);
    }

    private int dp(int v) {
        return Md3.dp(ctx, v);
    }

    private void clearViewRefs() {
        dlgTitle = null;
        dlgSecAppearance = null;
        dlgStyleLabel = null;
        dlgAccentLabel = null;
        dlgStyleTitles = null;
        dlgStyleSubs = null;
        dlgAccentDots = null;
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
        dlgLightSwitch = null;
        dlgTrailLabel = null;
        dlgTrailSwitch = null;
        dlgUpdateLabel = null;
        dlgUpdateSwitch = null;
        dlgLivelyLabel = null;
        dlgLivelySwitch = null;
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
        hud.clearPreview();
    }

    public void closeDialogRefs() {
        if (dialog != null) Motion.settleTree(Md3.dialogShell(dialog));
        Motion.cancelAll();
        dialog = null;
        clearViewRefs();
    }

    public void show() {
        if (dialog != null && dialog.isShowing()) return;
        final Dialog d = new Dialog(ctx, Md3.dialogTheme(ctx));
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog = d;
        buildContent(d);
        host.onDialogOpened(d);
        Md3.showDialog(ctx, d, 620, 0.88f);
    }

    /**
     * 主题切换：保持同一个 Dialog 窗口，仅重建内容视图。
     * 不再 dismiss + show，因此不会出现旧面板异步回调覆盖新状态、点击无效或 UI 打不开。
     */
    public void refreshTheme() {
        Dialog d = dialog;
        if (d == null) return;
        Motion.settleTree(Md3.dialogShell(d));
        clearViewRefs();
        buildContent(d);
        if (d.isShowing()) Md3.updateDialogLayout(ctx, d, 620, 0.88f);
    }

    @Deprecated
    public void reopen() {
        refreshTheme();
    }

    private void addSection(LinearLayout content, List<View> entrances, TextView title, int topDp) {
        content.addView(Md3.sectionHeader(ctx, title), Md3.headerLp(ctx, topDp));
        entrances.add(content.getChildAt(content.getChildCount() - 1));
    }

    private void addCard(LinearLayout content, List<View> entrances, LinearLayout card) {
        content.addView(card, Md3.cardLp(ctx, 8));
        entrances.add(card);
    }

    private void buildContent(final Dialog d) {
        final List<View> entrances = new ArrayList<>();
        LinearLayout shell = new LinearLayout(ctx);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(Md3.shellBackground(ctx));
        shell.setClipToOutline(false);
        int shellShadow = Md3.dialogShadowPadPx(ctx);
        if (shellShadow > 0) {
            shell.setPadding(0, 0, shellShadow, shellShadow);
        }

        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(22), dp(Md3.STYLE == Theme.STYLE_HYPER ? 14 : 12), dp(12), dp(Md3.STYLE == Theme.STYLE_HYPER ? 6 : 8));
        dlgTitle = Md3.label(ctx, "", Md3.DIALOG_TITLE_SP, Md3.ON_SURFACE, true);
        if (Md3.STYLE == Theme.STYLE_COMIC) {
            dlgTitle.setTypeface(Md3.display(ctx));
            dlgTitle.setLetterSpacing(0.02f);
        }
        topBar.addView(dlgTitle, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        View closeIcon = new Md3.CloseIconView(ctx);
        closeIcon.setContentDescription(t("关闭", "Close"));
        closeIcon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        topBar.addView(closeIcon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        shell.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(4), dp(16), dp(12));

        // ---------------- 外观与显示：界面风格 + 强调色（参考 M3 / Comic 主题选择器） ----------------
        dlgSecAppearance = Md3.sectionTitle(ctx);
        addSection(content, entrances, dlgSecAppearance, 8);
        LinearLayout appearanceCard = Md3.card(ctx);

        dlgStyleLabel = Md3.fieldLabel(ctx);
        appearanceCard.addView(dlgStyleLabel, Md3.cardLp(ctx, 2));

        LinearLayout styleGrid = new LinearLayout(ctx);
        styleGrid.setOrientation(LinearLayout.VERTICAL);
        dlgStyleTitles = new TextView[3];
        dlgStyleSubs = new TextView[3];
        LinearLayout styleRow1 = new LinearLayout(ctx);
        styleRow1.setOrientation(LinearLayout.HORIZONTAL);
        styleRow1.setBaselineAligned(false);
        LinearLayout styleRow2 = new LinearLayout(ctx);
        styleRow2.setOrientation(LinearLayout.HORIZONTAL);
        styleRow2.setBaselineAligned(false);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            final boolean selected = host.uiStyle() == idx;
            LinearLayout cell = new LinearLayout(ctx);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setBackground(Md3.optionCardBg(ctx, selected));
            int optSh = Md3.optionCardShadowPadPx(ctx);
            if (Md3.STYLE == Theme.STYLE_COMIC) {
                // 预留墨线与硬阴影空间，避免预览图盖住卡片描边
                cell.setPadding(dp(3), dp(3), optSh + dp(3), optSh + dp(3));
            } else {
                cell.setClipToOutline(true);
            }

            FrameLayout previewWrap = new FrameLayout(ctx);
            Md3.StylePreviewView preview = new Md3.StylePreviewView(ctx, idx);
            previewWrap.addView(preview, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, dp(Md3.STYLE == Theme.STYLE_COMIC ? 84 : 86)));
            if (selected) {
                Md3.CheckBadgeView badge = new Md3.CheckBadgeView(ctx);
                FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.TOP | Gravity.START);
                blp.leftMargin = dp(Md3.STYLE == Theme.STYLE_COMIC ? 4 : 8);
                blp.topMargin = dp(Md3.STYLE == Theme.STYLE_COMIC ? 4 : 8);
                previewWrap.addView(badge, blp);
            }
            cell.addView(previewWrap, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout textBox = new LinearLayout(ctx);
            textBox.setOrientation(LinearLayout.VERTICAL);
            textBox.setPadding(dp(10), dp(7), dp(8), dp(Md3.STYLE == Theme.STYLE_COMIC ? 8 : 10));
            TextView name = Md3.label(ctx, "", 13.5f, Md3.ON_SURFACE, true);
            if (Md3.STYLE == Theme.STYLE_COMIC) {
                name.setTypeface(Md3.display(ctx));
                name.setAllCaps(true);
                name.setLetterSpacing(0.03f);
            }
            name.setSingleLine(true);
            TextView sub = Md3.label(ctx, "", Md3.STYLE == Theme.STYLE_HYPER ? 11.5f : 12f,
                    Md3.ON_SURFACE_VARIANT, false);
            sub.setSingleLine(true);
            textBox.addView(name);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(2);
            textBox.addView(sub, slp);
            cell.addView(textBox, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.applyUiStyle(idx);
                }
            });
            dlgStyleTitles[i] = name;
            dlgStyleSubs[i] = sub;
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i == 1) {
                clp.leftMargin = dp(8);
                styleRow1.addView(cell, clp);
            } else if (i == 0) {
                styleRow1.addView(cell, clp);
            } else {
                styleRow2.addView(cell, clp);
                View spacer = new View(ctx);
                LinearLayout.LayoutParams slp2 = new LinearLayout.LayoutParams(0, 1, 1f);
                slp2.leftMargin = dp(8);
                styleRow2.addView(spacer, slp2);
            }
        }
        styleGrid.addView(styleRow1, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        r2lp.topMargin = dp(8);
        styleGrid.addView(styleRow2, r2lp);
        appearanceCard.addView(styleGrid, Md3.cardLp(ctx, 8));

        dlgAccentLabel = Md3.fieldLabel(ctx);
        appearanceCard.addView(dlgAccentLabel, Md3.cardLp(ctx, 14));
        LinearLayout accentRow = new LinearLayout(ctx);
        accentRow.setOrientation(LinearLayout.HORIZONTAL);
        accentRow.setGravity(Gravity.CENTER_VERTICAL);
        dlgAccentDots = new Md3.AccentDotView[5];
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            int dotColor = Theme.accentColor(host.uiStyle(), i);
            Md3.AccentDotView dot = new Md3.AccentDotView(ctx, dotColor, host.uiAccent() == idx);
            dot.setContentDescription(host.lang() == 1 ? Theme.ACCENT_NAMES_EN[i] : Theme.ACCENT_NAMES[i]);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.applyAccent(idx);
                }
            });
            dlgAccentDots[i] = dot;
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) dlp.leftMargin = dp(Md3.STYLE == Theme.STYLE_COMIC ? 10 : 12);
            accentRow.addView(dot, dlp);
        }
        appearanceCard.addView(accentRow, Md3.cardLp(ctx, 8));

        dlgLivelyLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgLivelySwitch = new Md3.Switch(ctx, host.livelyMotion());
        dlgLivelySwitch.setContentDescription(t("灵动视效", "Lively motion"));
        dlgLivelySwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyLivelyMotion(isChecked);
                if (isChecked) Motion.celebrate(dlgLivelyLabel);
            }
        });
        appearanceCard.addView(Md3.row(ctx, dlgLivelyLabel, dlgLivelySwitch), Md3.cardLp(ctx, 12));
        addCard(content, entrances, appearanceCard);

        // ---------------- 画面 ----------------
        dlgSecDisplay = Md3.sectionTitle(ctx);
        addSection(content, entrances, dlgSecDisplay, 16);
        LinearLayout displayCard = Md3.card(ctx);
        dlgRendererLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgBtnGl = Md3.chip(ctx, "OpenGL", host.rendererMode() == 0, 13f);
        dlgBtnVk = Md3.chip(ctx, "Vulkan", host.rendererMode() == 1, 13f);
        dlgBtnGl.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.applyRenderer(0);
            }
        });
        dlgBtnVk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.applyRenderer(1);
            }
        });
        displayCard.addView(Md3.row(ctx, dlgRendererLabel, chipPair(76, dlgBtnGl, dlgBtnVk)), Md3.cardLp(ctx, 8));

        dlgLightLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgLightSwitch = new Md3.Switch(ctx, host.lighting());
        dlgLightSwitch.setContentDescription(t("动态光影", "Dynamic lighting"));
        dlgLightSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyLighting(isChecked);
            }
        });
        displayCard.addView(Md3.row(ctx, dlgLightLabel, dlgLightSwitch), Md3.cardLp(ctx, 6));

        dlgTrailLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgTrailSwitch = new Md3.Switch(ctx, host.paddleTrail());
        dlgTrailSwitch.setContentDescription(t("挡板滑动残影", "Paddle afterimage"));
        dlgTrailSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyPaddleTrail(isChecked);
            }
        });
        displayCard.addView(Md3.row(ctx, dlgTrailLabel, dlgTrailSwitch), Md3.cardLp(ctx, 6));
        addCard(content, entrances, displayCard);

        // ---------------- 操控 ----------------
        dlgSecControls = Md3.sectionTitle(ctx);
        addSection(content, entrances, dlgSecControls, 16);
        LinearLayout controlsCard = Md3.card(ctx);
        LinearLayout sensHead = new LinearLayout(ctx);
        sensHead.setOrientation(LinearLayout.HORIZONTAL);
        sensHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgSensLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        sensHead.addView(dlgSensLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgSensValue = Md3.label(ctx, String.format(Locale.US, "%.1f×", host.sens()), 14f, Md3.PRIMARY, true);
        dlgSensValue.setGravity(Gravity.END);
        sensHead.addView(dlgSensValue);
        controlsCard.addView(sensHead, Md3.cardLp(ctx, 8));

        SeekBar sensBar = Md3.slider(ctx,
                Math.round((GameCore.SENS_MAX - GameCore.SENS_MIN) / 0.1f),
                Math.round((host.sens() - GameCore.SENS_MIN) / 0.1f));
        sensBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = GameCore.SENS_MIN + progress * 0.1f;
                v = Math.max(GameCore.SENS_MIN, Math.min(GameCore.SENS_MAX, Math.round(v * 10f) / 10f));
                host.setSensitivity(v);
                if (dlgSensValue != null) dlgSensValue.setText(String.format(Locale.US, "%.1f×", v));
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        controlsCard.addView(sensBar, Md3.cardLp(ctx, 2));
        LinearLayout scaleRow = new LinearLayout(ctx);
        scaleRow.setOrientation(LinearLayout.HORIZONTAL);
        dlgLow = Md3.label(ctx, "", 11.5f, Md3.ON_SURFACE_VARIANT, false);
        dlgHigh = Md3.label(ctx, "", 11.5f, Md3.ON_SURFACE_VARIANT, false);
        dlgHigh.setGravity(Gravity.END);
        scaleRow.addView(dlgLow, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        scaleRow.addView(dlgHigh, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        controlsCard.addView(scaleRow, Md3.cardLp(ctx, 0));
        dlgSensHint = Md3.label(ctx, "", 11.5f, Md3.ON_SURFACE_VARIANT, false);
        controlsCard.addView(dlgSensHint, Md3.cardLp(ctx, 6));
        addCard(content, entrances, controlsCard);

        // ---------------- 通用 ----------------
        dlgSecGeneral = Md3.sectionTitle(ctx);
        addSection(content, entrances, dlgSecGeneral, 16);
        LinearLayout generalCard = Md3.card(ctx);
        dlgLangLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgBtnZh = Md3.chip(ctx, "中文", host.lang() == 0, 13f);
        dlgBtnEn = Md3.chip(ctx, "English", host.lang() == 1, 13f);
        dlgBtnZh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.applyLanguage(0);
            }
        });
        dlgBtnEn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.applyLanguage(1);
            }
        });
        generalCard.addView(Md3.row(ctx, dlgLangLabel, chipPair(72, dlgBtnZh, dlgBtnEn)), Md3.cardLp(ctx, 8));

        dlgUpdateLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgUpdateSwitch = new Md3.Switch(ctx, host.updateCheckOnStart());
        dlgUpdateSwitch.setContentDescription(t("进入游戏时检测更新", "Check for updates on launch"));
        dlgUpdateSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyUpdateCheckOnStart(isChecked);
            }
        });
        generalCard.addView(Md3.row(ctx, dlgUpdateLabel, dlgUpdateSwitch), Md3.cardLp(ctx, 6));
        addCard(content, entrances, generalCard);

        // ---------------- 积分跳字 ----------------
        dlgSecPopup = Md3.sectionTitle(ctx);
        addSection(content, entrances, dlgSecPopup, 16);
        LinearLayout popupCard = Md3.card(ctx);
        popupPreview = new ScorePopupView(ctx);
        FrameLayout previewBox = new FrameLayout(ctx);
        previewBox.setBackground(Md3.rounded(ctx, Md3.SURFACE_CONTAINER_HIGHEST, Md3.RADIUS_PREVIEW));
        previewBox.addView(popupPreview, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        LinearLayout.LayoutParams pvlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
        pvlp.topMargin = dp(8);
        popupCard.addView(previewBox, pvlp);
        refreshPreview();
        hud.bindPreview(popupPreview);

        dlgPopupFontLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgPopupFontPills = new TextView[3];
        LinearLayout fontRow = new LinearLayout(ctx);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView pill = Md3.chip(ctx, fontName(i), host.popupFont() == idx, 12f);
            pill.setMinWidth(dp(56));
            pill.setPadding(dp(10), dp(8), dp(10) + dp(Md3.CHIP_SHADOW_DP), dp(8) + dp(Md3.CHIP_SHADOW_DP));
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.setPopupFont(idx);
                    updateFontPills();
                    hud.markStyleDirty();
                    refreshPreview();
                }
            });
            dlgPopupFontPills[i] = pill;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(6);
            fontRow.addView(pill, lp);
        }
        popupCard.addView(Md3.row(ctx, dlgPopupFontLabel, fontRow), Md3.cardLp(ctx, 8));

        LinearLayout strokeHead = new LinearLayout(ctx);
        strokeHead.setOrientation(LinearLayout.HORIZONTAL);
        strokeHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgPopupStrokeLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        strokeHead.addView(dlgPopupStrokeLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgPopupStrokeVal = Md3.label(ctx, String.format(Locale.US, "%.1f", host.popupStrokeWidth()), 14f, Md3.PRIMARY, true);
        strokeHead.addView(dlgPopupStrokeVal);
        popupCard.addView(strokeHead, Md3.cardLp(ctx, 8));
        dlgPopupStrokeBar = Md3.slider(ctx, 120, Math.round(host.popupStrokeWidth() * 10f));
        dlgPopupStrokeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = Math.max(0f, Math.min(12f, progress / 10f));
                host.setPopupStrokeWidth(v);
                if (dlgPopupStrokeVal != null) dlgPopupStrokeVal.setText(String.format(Locale.US, "%.1f", v));
                hud.markStyleDirty();
                refreshPreview();
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        popupCard.addView(dlgPopupStrokeBar, Md3.cardLp(ctx, 0));

        dlgPopupColorLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgPopupColorPills = new TextView[STROKE_COLORS.length];
        LinearLayout colorRow = new LinearLayout(ctx);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < STROKE_COLORS.length; i++) {
            final int idx = i;
            TextView pill = Md3.chip(ctx, colorName(i), host.popupStrokeColor() == STROKE_COLORS[idx], 11f);
            pill.setMinWidth(dp(42));
            pill.setPadding(dp(8), dp(8), dp(8) + dp(Md3.CHIP_SHADOW_DP), dp(8) + dp(Md3.CHIP_SHADOW_DP));
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.setPopupStrokeColor(STROKE_COLORS[idx]);
                    updateColorPills();
                    hud.markStyleDirty();
                    refreshPreview();
                }
            });
            dlgPopupColorPills[i] = pill;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(4);
            colorRow.addView(pill, lp);
        }
        popupCard.addView(Md3.row(ctx, dlgPopupColorLabel, colorRow), Md3.cardLp(ctx, 8));
        addCard(content, entrances, popupCard);

        // ---------------- 模组 ----------------
        dlgSecMods = Md3.sectionTitle(ctx);
        addSection(content, entrances, dlgSecMods, 16);
        LinearLayout modsCard = Md3.card(ctx);
        dlgImportMods = Md3.button(ctx, "", Md3.BUTTON_TONAL, 13f);
        dlgImportMods.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.pickModPackage();
            }
        });
        modsCard.addView(dlgImportMods, Md3.cardLp(ctx, 8));
        modsHost = new LinearLayout(ctx);
        modsHost.setOrientation(LinearLayout.VERTICAL);
        modsCard.addView(modsHost, Md3.cardLp(ctx, 10));
        rebuildModsUi();
        addCard(content, entrances, modsCard);

        int screenH = ctx.getResources().getDisplayMetrics().heightPixels;
        int maxScrollH = Math.max(dp(100), (int) (screenH * 0.86f) - dp(148));
        Md3.MaxHeightScrollView scroll = new Md3.MaxHeightScrollView(ctx);
        scroll.setMaxHeightPx(maxScrollH);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setFillViewport(false);
        scroll.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout actionRow = new LinearLayout(ctx);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        actionRow.setPadding(dp(22), dp(6), dp(22), dp(16));
        dlgAboutBtn = Md3.button(ctx, "", Md3.BUTTON_TEXT, 14f);
        dlgCloseBtn = Md3.button(ctx, "", Md3.BUTTON_FILLED, 14f);
        View actionSpacer = new View(ctx);
        actionRow.addView(actionSpacer, new LinearLayout.LayoutParams(0, 1, 1f));
        LinearLayout.LayoutParams abp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        abp.rightMargin = dp(8);
        actionRow.addView(dlgAboutBtn, abp);
        actionRow.addView(dlgCloseBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        dlgAboutBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.showAbout();
            }
        });
        dlgCloseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        shell.addView(actionRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        entrances.add(actionRow);

        d.setContentView(shell);
        updateLanguage();
        if (d.isShowing() && Motion.enabled()) {
            for (int i = 0; i < entrances.size(); i++) {
                Motion.enterSubtle(entrances.get(i));
            }
        }
    }

    public void refreshPreview() {
        hud.refreshPopupPreview(popupPreview);
    }

    private LinearLayout chipPair(int minWidthDp, TextView a, TextView b) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        a.setMinWidth(dp(minWidthDp));
        b.setMinWidth(dp(minWidthDp));
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p1.rightMargin = dp(8);
        row.addView(a, p1);
        row.addView(b, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private String fontName(int i) {
        return host.lang() == 1 ? FONT_NAMES_EN[i] : FONT_NAMES[i];
    }

    private String colorName(int i) {
        return host.lang() == 1 ? COLOR_NAMES_EN[i] : COLOR_NAMES[i];
    }

    private void updateFontPills() {
        if (dlgPopupFontPills == null) return;
        for (int i = 0; i < dlgPopupFontPills.length; i++) {
            Md3.styleChip(dlgPopupFontPills[i], host.popupFont() == i, 12f);
        }
    }

    private void updateColorPills() {
        if (dlgPopupColorPills == null) return;
        for (int i = 0; i < dlgPopupColorPills.length; i++) {
            Md3.styleChip(dlgPopupColorPills[i], host.popupStrokeColor() == STROKE_COLORS[i], 11f);
        }
    }

    public void updateLanguage() {
        if (dlgTitle != null) dlgTitle.setText(Md3.headerText(t("设置", "Settings")));
        if (dlgSecAppearance != null) dlgSecAppearance.setText(Md3.headerText(t("外观与显示", "Appearance & display")));
        if (dlgStyleLabel != null) dlgStyleLabel.setText(Md3.headerText("Personality"));
        if (dlgAccentLabel != null) dlgAccentLabel.setText(Md3.headerText(t("主题色", "Accent")));
        if (dlgStyleTitles != null && dlgStyleSubs != null) {
            for (int i = 0; i < 3; i++) {
                if (dlgStyleTitles[i] != null) {
                    dlgStyleTitles[i].setText(STYLE_TITLES[i]);
                    dlgStyleTitles[i].setAllCaps(Md3.STYLE == Theme.STYLE_COMIC);
                }
                if (dlgStyleSubs[i] != null) dlgStyleSubs[i].setText(STYLE_SUBS[i]);
            }
        }
        if (dlgSecDisplay != null) dlgSecDisplay.setText(Md3.headerText(t("画面", "Display")));
        if (dlgSecControls != null) dlgSecControls.setText(Md3.headerText(t("操控", "Controls")));
        if (dlgSecGeneral != null) dlgSecGeneral.setText(Md3.headerText(t("通用", "General")));
        if (dlgLightLabel != null) dlgLightLabel.setText(t("动态光影", "Dynamic lighting"));
        if (dlgLightSwitch != null) {
            dlgLightSwitch.setCheckedSilently(host.lighting());
            dlgLightSwitch.setContentDescription(t("动态光影", "Dynamic lighting"));
        }
        if (dlgTrailLabel != null) dlgTrailLabel.setText(t("挡板滑动残影", "Paddle afterimage"));
        if (dlgTrailSwitch != null) {
            dlgTrailSwitch.setCheckedSilently(host.paddleTrail());
            dlgTrailSwitch.setContentDescription(t("挡板滑动残影", "Paddle afterimage"));
        }
        if (dlgUpdateLabel != null) dlgUpdateLabel.setText(t("进入游戏时检测更新", "Check for updates on launch"));
        if (dlgUpdateSwitch != null) {
            dlgUpdateSwitch.setCheckedSilently(host.updateCheckOnStart());
            dlgUpdateSwitch.setContentDescription(t("进入游戏时检测更新", "Check for updates on launch"));
        }
        if (dlgLivelyLabel != null) dlgLivelyLabel.setText(t("灵动视效", "Lively motion"));
        if (dlgLivelySwitch != null) {
            dlgLivelySwitch.setCheckedSilently(host.livelyMotion());
            dlgLivelySwitch.setContentDescription(t("灵动视效", "Lively motion"));
        }
        if (dlgSecPopup != null) dlgSecPopup.setText(Md3.headerText(t("积分跳字", "Score popups")));
        if (dlgPopupFontLabel != null) dlgPopupFontLabel.setText(t("字体", "Font"));
        if (dlgPopupStrokeLabel != null) dlgPopupStrokeLabel.setText(t("描边粗细", "Stroke width"));
        if (dlgPopupColorLabel != null) dlgPopupColorLabel.setText(t("描边颜色", "Stroke color"));
        if (dlgPopupStrokeVal != null) dlgPopupStrokeVal.setText(String.format(Locale.US, "%.1f", host.popupStrokeWidth()));
        if (dlgPopupFontPills != null) {
            for (int i = 0; i < dlgPopupFontPills.length; i++) {
                dlgPopupFontPills[i].setText(fontName(i));
                Md3.styleChip(dlgPopupFontPills[i], host.popupFont() == i, 12f);
            }
        }
        if (dlgPopupColorPills != null) {
            for (int i = 0; i < dlgPopupColorPills.length; i++) {
                dlgPopupColorPills[i].setText(colorName(i));
                Md3.styleChip(dlgPopupColorPills[i], host.popupStrokeColor() == STROKE_COLORS[i], 11f);
            }
        }
        if (dlgSecMods != null) dlgSecMods.setText(Md3.headerText(t("模组", "Mods")));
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
            Md3.styleChip(dlgBtnZh, host.lang() == 0, 13f);
        }
        if (dlgBtnEn != null) {
            dlgBtnEn.setText("English");
            Md3.styleChip(dlgBtnEn, host.lang() == 1, 13f);
        }
        if (dlgBtnGl != null) {
            dlgBtnGl.setText("OpenGL");
            Md3.styleChip(dlgBtnGl, host.rendererMode() == 0, 13f);
        }
        if (dlgBtnVk != null) {
            dlgBtnVk.setText("Vulkan");
            Md3.styleChip(dlgBtnVk, host.rendererMode() == 1, 13f);
        }
        rebuildModsUi();
    }

    // ------------------------------------------------------------------ 模组设置分区

    public void rebuildModsUi() {
        if (modsHost == null || host.mods() == null) return;
        modsHost.removeAllViews();
        List<ModRuntime.Mod> list = host.mods().mods();
        if (list.isEmpty()) {
            TextView empty = Md3.label(ctx,
                    t("暂无模组。将模组目录放入 files/rime/mods/ 后重启即可加载。",
                            "No mods yet. Place a mod folder under files/rime/mods/ and restart to load."),
                    12.5f, Md3.ON_SURFACE_VARIANT, false);
            empty.setLineSpacing(dp(3), 1.0f);
            modsHost.addView(empty);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            modsHost.addView(buildModBlock(list.get(i)), Md3.cardLp(ctx, i == 0 ? 2 : 10));
        }
    }

    private LinearLayout buildModBlock(final ModRuntime.Mod m) {
        final ModRuntime rt = host.mods();
        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setBackground(Md3.rounded(ctx, Md3.SURFACE_CONTAINER_HIGH, Md3.RADIUS_PREVIEW));
        block.setPadding(dp(16), dp(14), dp(16), dp(16));

        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        String name = m.failed ? m.id : m.manifest.displayName(host.lang());
        TextView title = Md3.label(ctx, name, 15f, Md3.ON_SURFACE, true);
        title.setSingleLine(true);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final Md3.Switch toggle = new Md3.Switch(ctx, m.enabled);
        toggle.setContentDescription(m.enabled ? t("已启用", "Enabled") : t("已关闭", "Off"));
        toggle.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                if (m.failed || m.placeholder) return;
                rt.setEnabled(m.id, isChecked);
                view.setContentDescription(isChecked ? t("已启用", "Enabled") : t("已关闭", "Off"));
                host.onModsChanged();
            }
        });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = dp(8);
        head.addView(toggle, tlp);
        block.addView(head, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        String sub = m.manifest.version
                + (m.manifest.author.isEmpty() ? "" : " · " + m.manifest.author)
                + (m.builtin ? t(" · 内置", " · built-in") : "");
        TextView subView = Md3.label(ctx, sub, 11.5f, Md3.ON_SURFACE_VARIANT, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(3);
        block.addView(subView, subLp);

        String desc = m.manifest.displayDescription(host.lang());
        if (!desc.isEmpty()) {
            TextView dv = Md3.label(ctx, desc, 12.5f, Md3.ON_SURFACE_VARIANT, false);
            dv.setLineSpacing(dp(3), 1.0f);
            dv.setPadding(0, dp(6), 0, 0);
            block.addView(dv);
        }
        if (m.failed) {
            TextView err = Md3.label(ctx, t("加载失败: ", "Failed: ") + m.error, 12f, Md3.ERROR, false);
            err.setLineSpacing(dp(2), 1.0f);
            err.setPadding(0, dp(6), 0, 0);
            block.addView(err);
            return block;
        }
        if (m.warnings.length() > 0) {
            TextView warn = Md3.label(ctx, t("警告: ", "Warning: ") + m.warnings, 11.5f, Md3.TERTIARY, false);
            warn.setLineSpacing(dp(2), 1.0f);
            warn.setPadding(0, dp(6), 0, 0);
            block.addView(warn);
        }

        List<ModRuntime.SettingItem> items = rt.settingsFor(m.id);
        if (items.isEmpty()) return block;
        TextView sec = Md3.label(ctx, t("模组设置", "Mod settings"), 11.5f, Md3.ON_SURFACE_VARIANT, true);
        sec.setPadding(0, dp(10), 0, 0);
        block.addView(sec);
        for (ModRuntime.SettingItem it : items) {
            View row = buildSettingRow(m, it);
            if (row != null) {
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = dp(6);
                block.addView(row, rlp);
            }
        }
        return block;
    }

    private View buildSettingRow(final ModRuntime.Mod m, final ModRuntime.SettingItem it) {
        final ModRuntime rt = host.mods();
        final String label = host.lang() == 1 ? it.labelEn : it.label;
        Object cur = m.settings.get(it.key);
        if ("label".equals(it.type)) {
            TextView lv = Md3.label(ctx, "§ " + label, 12f, Md3.ON_SURFACE_VARIANT, false);
            lv.setLineSpacing(dp(2), 1.0f);
            return lv;
        }
        if ("button".equals(it.type)) {
            TextView btn = Md3.button(ctx, label, Md3.BUTTON_TONAL, 12.5f);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    rt.setSetting(m.id, it.key, 1);
                    Toast.makeText(ctx, label, Toast.LENGTH_SHORT).show();
                }
            });
            return btn;
        }
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = Md3.label(ctx, label, 13.5f, Md3.ON_SURFACE, false);
        row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if ("toggle".equals(it.type)) {
            final Md3.Switch sw = new Md3.Switch(ctx, ModRuntime.boolOf(cur));
            sw.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                    rt.setSetting(m.id, it.key, isChecked);
                }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.leftMargin = dp(8);
            row.addView(sw, plp);
            return row;
        }
        if ("choice".equals(it.type)) {
            LinearLayout opts = new LinearLayout(ctx);
            opts.setOrientation(LinearLayout.HORIZONTAL);
            opts.setGravity(Gravity.END);
            final List<String> values = it.optionValues;
            final List<String> labels = host.lang() == 1 && it.optionLabelsEn.size() == values.size()
                    ? it.optionLabelsEn : it.optionLabels;
            final TextView[] pills = new TextView[values.size()];
            for (int k = 0; k < values.size(); k++) {
                final int idx = k;
                String txt = k < labels.size() ? labels.get(k) : values.get(k);
                boolean sel = ModRuntime.str(cur, "").equals(values.get(k));
                pills[k] = Md3.chip(ctx, txt, sel, 11.5f);
                pills[k].setPadding(dp(10), dp(7), dp(10) + dp(Md3.CHIP_SHADOW_DP), dp(7) + dp(Md3.CHIP_SHADOW_DP));
                pills[k].setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        rt.setSetting(m.id, it.key, values.get(idx));
                        for (int q = 0; q < pills.length; q++) Md3.styleChip(pills[q], q == idx, 11.5f);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                if (k > 0) lp.leftMargin = dp(4);
                opts.addView(pills[k], lp);
            }
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            olp.leftMargin = dp(8);
            row.addView(opts, olp);
            return row;
        }
        if ("text".equals(it.type)) {
            final EditText ed = new EditText(ctx);
            ed.setText(ModRuntime.str(cur, ""));
            ed.setTextSize(13f);
            ed.setTextColor(Md3.ON_SURFACE);
            ed.setHintTextColor(Md3.ON_SURFACE_VARIANT);
            ed.setSingleLine(true);
            ed.setBackground(Md3.editTextBg(ctx));
            ed.setPadding(dp(12), dp(8), dp(12), dp(8));
            ed.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    rt.setSetting(m.id, it.key, ed.getText().toString());
                    return true;
                }
            });
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(dp(180), LinearLayout.LayoutParams.WRAP_CONTENT);
            elp.leftMargin = dp(8);
            row.addView(ed, elp);
            return row;
        }
        double val = ModRuntime.dbl(cur, it.def);
        double lo = Math.min(it.min, it.max);
        final double range = Math.abs(it.max - it.min);
        final double minV = lo;
        int steps = 100;
        SeekBar bar = Md3.slider(ctx, steps,
                range <= 0.0 ? 0 : (int) Math.round((val - minV) / range * steps));
        final TextView valView = Md3.label(ctx, formatSlider(it, val), 12.5f, Md3.PRIMARY, true);
        valView.setGravity(Gravity.END);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                double raw = minV + (bar.getMax() == 0 ? 0.0 : range * (double) progress / (double) bar.getMax());
                double stepped = stepSnap(it, raw);
                rt.setSetting(m.id, it.key, stepped);
                valView.setText(formatSlider(it, stepped));
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(valView);
        box.addView(bar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(180), LinearLayout.LayoutParams.WRAP_CONTENT);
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
}
