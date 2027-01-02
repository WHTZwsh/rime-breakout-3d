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
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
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

/** 双栏主题化设置界面：左侧分类列表，右侧对应选项。 */
public final class SettingsUi {
    public interface Host extends HudLayer.Host {
        int lang();
        /** 语言设置值：0 中文，1 English，2 跟随系统。 */
        default int langSetting() { return 1; }
        int rendererMode();
        boolean lighting();
        default float glow() { return GameCore.GLOW_DEFAULT; }
        default void applyGlow(float value) { }
        default float specular() { return GameCore.SPEC_DEFAULT; }
        default void applySpecular(float value) { }
        default float paddleHalfX() { return GameCore.PADDLE_HALF_X; }
        default void applyPaddleHalfX(float halfX) { }
        default boolean paddleTrail() { return true; }
        default void applyPaddleTrail(boolean value) { }
        default int paddleColor() { return GameCore.PADDLE_COLORS[0]; }
        default void applyPaddleColor(int argb) { }
        default float ballRadius() { return GameCore.BALL_RADIUS; }
        default void applyBallRadius(float radius) { }
        default int ballShape() { return 0; }
        default void applyBallShape(int shape) { }
        default int ballColor() { return GameCore.BALL_COLORS[0]; }
        default void applyBallColor(int argb) { }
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
        default void uninstallMod(String id) { }
        default void reloadMods() { }
        void showAbout();
        void dismissSettings();
        void onDialogOpened(Dialog dialog);
        void onModsChanged();
        default String aboutText() { return ""; }
        default String currentVersion() { return ""; }
        default String updateStatusText() { return ""; }
        default String githubUrl() { return ""; }
        default String releasesUrl() { return ""; }
        default void checkForUpdates(boolean manual) { }
        default void openUrl(String url) { }
        default boolean showFps() { return false; }
        default void applyShowFps(boolean value) { }
        default int fpsLimit() { return 60; }
        default void applyFpsLimit(int value) { }
        default boolean frameInterp() { return false; }
        default boolean uiInterp() { return true; }
        default void applyUiInterp(boolean value) { }
        default boolean antialias() { return false; }
        default void applyAntialias(boolean value) { }
        default int aaSamples() { return GameCore.AA_SAMPLES_DEFAULT; }
        default void applyAaSamples(int samples) { }
        default void applyFrameInterp(boolean value) { }
        default int renderQuality() { return 2; }
        default void applyRenderQuality(int value) { }
        default int appIcon() { return 0; }
        default void applyAppIcon(int value) { }
        default boolean parallelSolve() { return false; }
        default void applyParallelSolve(boolean value) { }
        default boolean meshFloor() { return false; }
        default void applyMeshFloor(boolean value) { }
        default boolean ballCcd() { return false; }
        default void applyBallCcd(boolean value) { }
        default boolean debugDraw() { return false; }
        default void applyDebugDraw(boolean value) { }
        default boolean aimGuide() { return true; }
        default void applyAimGuide(boolean value) { }
    }

    private static final int[] STROKE_COLORS = {0xFF0B1424, 0xFF000000, 0xFF6FE7FF, 0xFFFF5C8A, 0xFFFFE066};
    private static final String[] FONT_NAMES = {"圆润", "胖圆", "卡通"};
    private static final String[] FONT_NAMES_EN = {"Round", "Plump", "Chubby"};
    private static final String[] COLOR_NAMES = {"深蓝", "黑", "青", "粉", "金"};
    private static final String[] COLOR_NAMES_EN = {"Navy", "Black", "Cyan", "Pink", "Gold"};
    private static final String[] STYLE_TITLES = {"Hyper", "Classic", "Manga"};
    private static final String[] STYLE_SUBS = {"Hyper UI", "Clean Material 3", "Inked comic panels"};
    private static final int[] FPS_LIMITS = {30, 45, 60, 120, 0}; // 0 = 不限制
    private static final String[] FPS_LABELS_ZH = {"30", "45", "60", "120", "不限"};
    private static final String[] FPS_LABELS_EN = {"30", "45", "60", "120", "Max"};
    private static final String[] QUALITY_LABELS_ZH = {"流畅", "均衡", "高清", "超清"};
    private static final String[] QUALITY_LABELS_EN = {"Fast", "Balanced", "HD", "Ultra"};
    private static final String[] PADDLE_COLOR_NAMES_ZH = {"青", "白", "粉", "金", "绿", "紫"};
    private static final String[] PADDLE_COLOR_NAMES_EN = {"Cyan", "White", "Pink", "Gold", "Mint", "Violet"};
    private static final String[] BALL_SHAPE_NAMES_ZH = {
            "球体", "立方体", "八面体", "圆环", "圆柱体", "圆锥体", "胶囊体", "星形", "二十面体", "钻石"
    };
    private static final String[] BALL_SHAPE_NAMES_EN = {
            "Sphere", "Cube", "Octahedron", "Torus", "Cylinder", "Cone", "Capsule", "Star", "Icosahedron", "Diamond"
    };
    private static final String[] BALL_COLOR_NAMES_ZH = {"冰白", "青", "粉", "金", "绿", "紫", "橙", "红"};
    private static final String[] BALL_COLOR_NAMES_EN = {"Frost", "Cyan", "Pink", "Gold", "Mint", "Violet", "Amber", "Red"};
    private static final int BALL_SIZE_STEPS = 26; // 0.16–0.42，步进 0.01
    private static final float BALL_SIZE_STEP = 0.01f;
    private static final int PADDLE_LEN_STEPS = 20; // 半宽 0.55–1.55，步进 0.05
    private static final float PADDLE_LEN_STEP = 0.05f;
    private static final int GLOW_STEPS = 20; // 0–200%，步进 10%
    private static final float GLOW_STEP = 0.1f;
    private static final int SPEC_STEPS = 20;
    private static final float SPEC_STEP = 0.1f;
    private static final int[] AA_LEVELS = {2, 4, 8};
    private static final int AA_STEPS = 2;
    private static final String[] APP_ICON_NAMES_ZH = {"深色", "浅色"};
    private static final String[] APP_ICON_NAMES_EN = {"Dark", "Light"};
    private static final String[] APP_ICON_RES = {"ic_launcher_dark", "ic_launcher_light"};
    private static final int[] APP_ICON_FALLBACK = {0xFF1B1F27, 0xFFEDF2F7};
    private static final int[] APP_ICON_ORDER = {1, 0}; // 浅色在前，作为默认图标

    private static final int SECTION_APPEARANCE = 0;
    private static final int SECTION_DISPLAY = 1;
    private static final int SECTION_MODEL = 2;
    private static final int SECTION_CONTROLS = 3;
    private static final int SECTION_PHYSICS = 4;
    private static final int SECTION_GENERAL = 5;
    private static final int SECTION_POPUP = 6;
    private static final int SECTION_MODS = 7;
    private static final int SECTION_ABOUT = 8;
    private static final int SECTION_COUNT = 9;

    private final Context ctx;
    private final Host host;
    private final HudLayer hud;
    private Dialog dialog;
    private int selectedSection = SECTION_APPEARANCE;
    private int lastModsLang = Integer.MIN_VALUE;

    private TextView dlgTitle;
    private TextView[] navLabels;
    private View[] navItems;
    private View[] navBars;
    private TextView dlgDetailTitle;
    private LinearLayout detailContent;
    private Md3.MaxHeightScrollView detailScroll;

    private TextView dlgSecAppearance;
    private TextView dlgStyleLabel;
    private TextView dlgAccentLabel;
    private TextView[] dlgStyleTitles;
    private TextView[] dlgStyleSubs;
    private Md3.AccentDotView[] dlgAccentDots;
    private TextView dlgAppIconLabel;
    private TextView[] dlgAppIconOptions;
    private View[] dlgAppIconCells;
    private TextView dlgLangLabel;
    private TextView dlgRendererLabel;
    private TextView dlgSensLabel;
    private TextView dlgSensValue;
    private TextView dlgSensHint;
    private TextView dlgPaddleColorLabel;
    private TextView[] dlgPaddleColorPills;
    private TextView dlgBallAppearLabel;
    private TextView dlgBallShapeLabel;
    private TextView[] dlgBallShapePills;
    private TextView dlgBallColorLabel;
    private TextView[] dlgBallColorPills;
    private TextView dlgBallSizeLabel;
    private TextView dlgBallSizeValue;
    private SeekBar dlgBallSizeBar;
    private TextView dlgPaddleLenLabel;
    private TextView dlgPaddleLenValue;
    private SeekBar dlgPaddleLenBar;
    private TextView dlgLow;
    private TextView dlgHigh;
    private TextView dlgAboutStatus;
    private TextView dlgAboutCheckBtn;
    private TextView dlgAboutSubtitle;
    private TextView dlgAboutMsg;
    private TextView dlgCloseBtn;
    private TextView dlgBtnZh;
    private TextView dlgBtnEn;
    private TextView dlgBtnSys;
    private TextView dlgBtnGl;
    private TextView dlgBtnVk;
    private TextView dlgLightLabel;
    private Md3.Switch dlgLightSwitch;
    private TextView dlgGlowLabel;
    private TextView dlgGlowValue;
    private SeekBar dlgGlowBar;
    private TextView dlgSpecLabel;
    private TextView dlgSpecValue;
    private SeekBar dlgSpecBar;
    private TextView dlgTrailLabel;
    private Md3.Switch dlgTrailSwitch;
    private TextView dlgShowFpsLabel;
    private Md3.Switch dlgShowFpsSwitch;
    private TextView dlgFpsLimitLabel;
    private TextView[] dlgFpsLimitPills;
    private TextView dlgFrameInterpLabel;
    private Md3.Switch dlgFrameInterpSwitch;
    private TextView dlgUiInterpLabel;
    private Md3.Switch dlgUiInterpSwitch;
    private TextView dlgAaLabel;
    private Md3.Switch dlgAaSwitch;
    private TextView dlgAaStrengthLabel;
    private TextView dlgAaValue;
    private SeekBar dlgAaBar;
    private TextView dlgQualityLabel;
    private TextView[] dlgQualityPills;
    private TextView dlgUpdateLabel;
    private Md3.Switch dlgUpdateSwitch;
    private TextView dlgLivelyLabel;
    private Md3.Switch dlgLivelySwitch;
    private TextView dlgMeshFloorLabel;
    private Md3.Switch dlgMeshFloorSwitch;
    private TextView dlgCcdLabel;
    private Md3.Switch dlgCcdSwitch;
    private TextView dlgParallelLabel;
    private Md3.Switch dlgParallelSwitch;
    private TextView dlgAimLabel;
    private Md3.Switch dlgAimSwitch;
    private TextView dlgDebugLabel;
    private Md3.Switch dlgDebugSwitch;
    private TextView dlgPopupFontLabel;
    private TextView dlgPopupStrokeLabel;
    private TextView dlgPopupStrokeVal;
    private TextView dlgPopupColorLabel;
    private TextView[] dlgPopupFontPills;
    private TextView[] dlgPopupColorPills;
    private SeekBar dlgPopupStrokeBar;
    private TextView dlgImportMods;
    private TextView dlgModsFoldAll;
    private TextView dlgModsReload;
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

    public int selectedSection() {
        return selectedSection;
    }

    private String t(String zh, String en) {
        return host.t(zh, en);
    }

    private int dp(int v) {
        return Md3.dp(ctx, v);
    }

    private String sectionName(int i) {
        switch (i) {
            case SECTION_APPEARANCE: return t("外观与显示", "Appearance & display");
            case SECTION_DISPLAY: return t("画面", "Display");
            case SECTION_MODEL: return t("模型", "Model");
            case SECTION_CONTROLS: return t("操控", "Controls");
            case SECTION_PHYSICS: return t("物理", "Physics");
            case SECTION_GENERAL: return t("通用", "General");
            case SECTION_POPUP: return t("积分跳字", "Score popups");
            case SECTION_MODS: return t("模组", "Mods");
            case SECTION_ABOUT: return t("关于", "About");
            default: return t("设置", "Settings");
        }
    }

    private void clearDetailRefs() {
        dlgSecAppearance = null;
        dlgStyleLabel = null;
        dlgAccentLabel = null;
        dlgStyleTitles = null;
        dlgStyleSubs = null;
        dlgAccentDots = null;
        dlgAppIconLabel = null;
        dlgAppIconOptions = null;
        dlgAppIconCells = null;
        dlgLangLabel = null;
        dlgRendererLabel = null;
        dlgSensLabel = null;
        dlgSensValue = null;
        dlgSensHint = null;
        dlgLow = null;
        dlgHigh = null;
        dlgBtnZh = null;
        dlgBtnEn = null;
        dlgBtnSys = null;
        dlgBtnGl = null;
        dlgBtnVk = null;
        dlgLightLabel = null;
        dlgLightSwitch = null;
        dlgGlowLabel = null;
        dlgGlowValue = null;
        dlgGlowBar = null;
        dlgSpecLabel = null;
        dlgSpecValue = null;
        dlgSpecBar = null;
        dlgPaddleLenLabel = null;
        dlgPaddleLenValue = null;
        dlgPaddleLenBar = null;
        dlgTrailLabel = null;
        dlgTrailSwitch = null;
        dlgShowFpsLabel = null;
        dlgShowFpsSwitch = null;
        dlgFpsLimitLabel = null;
        dlgFpsLimitPills = null;
        dlgFrameInterpLabel = null;
        dlgFrameInterpSwitch = null;
        dlgUiInterpLabel = null;
        dlgUiInterpSwitch = null;
        dlgAaLabel = null;
        dlgAaSwitch = null;
        dlgAaStrengthLabel = null;
        dlgAaValue = null;
        dlgAaBar = null;
        dlgQualityLabel = null;
        dlgQualityPills = null;
        dlgUpdateLabel = null;
        dlgUpdateSwitch = null;
        dlgLivelyLabel = null;
        dlgLivelySwitch = null;
        dlgMeshFloorLabel = null;
        dlgMeshFloorSwitch = null;
        dlgCcdLabel = null;
        dlgCcdSwitch = null;
        dlgParallelLabel = null;
        dlgParallelSwitch = null;
        dlgAimLabel = null;
        dlgAimSwitch = null;
        dlgDebugLabel = null;
        dlgDebugSwitch = null;
        dlgPopupFontLabel = null;
        dlgPopupStrokeLabel = null;
        dlgPopupStrokeVal = null;
        dlgPopupColorLabel = null;
        dlgPopupFontPills = null;
        dlgPopupColorPills = null;
        dlgPopupStrokeBar = null;
        dlgAboutStatus = null;
        dlgAboutCheckBtn = null;
        dlgAboutSubtitle = null;
        dlgAboutMsg = null;
        popupPreview = null;
        dlgImportMods = null;
        dlgModsFoldAll = null;
        dlgModsReload = null;
        modsHost = null;
        if (hud != null) hud.clearPreview();
    }

    private void clearViewRefs() {
        dlgTitle = null;
        navLabels = null;
        navItems = null;
        navBars = null;
        dlgDetailTitle = null;
        detailContent = null;
        detailScroll = null;
        dlgCloseBtn = null;
        clearDetailRefs();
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
        selectedSection = SECTION_APPEARANCE;
        buildContent(d);
        host.onDialogOpened(d);
        Md3.showDialog(ctx, d, 680, 0.94f);
    }

    /** 直接打开设置左侧列表中的「关于」分区。 */
    public void showAboutSection() {
        final boolean wasShowing = dialog != null && dialog.isShowing();
        if (!wasShowing) show();
        if (dialog == null) return;
        if (selectedSection != SECTION_ABOUT) {
            selectSection(SECTION_ABOUT, dialog);
        }
        refreshAboutStatus();
    }

    /** 更新检测更新状态文案（由 MainActivity 在异步检测结束时调用）。 */
    public void refreshAboutStatus() {
        if (dlgAboutStatus != null) dlgAboutStatus.setText(host.updateStatusText());
    }

    /**
     * 主题切换：保持同一个 Dialog 窗口，仅重建内容视图并保留当前选中分区。
     */
    public void refreshTheme() {
        Dialog d = dialog;
        if (d == null) return;
        Motion.settleTree(Md3.dialogShell(d));
        clearViewRefs();
        buildContent(d);
        if (d.isShowing()) Md3.updateDialogLayout(ctx, d, 680, 0.94f);
    }

    @Deprecated
    public void reopen() {
        refreshTheme();
    }

    private void buildContent(final Dialog d) {
        final List<View> entrances = new ArrayList<>();
        int screenH = ctx.getResources().getDisplayMetrics().heightPixels;
        // 顶栏 + 底部操作栏 + 窗口边距；左右两栏共用同一滚动上限，避免横屏时互相挤占导致内容裁剪
        int maxScrollH = Math.max(dp(110),
                (int) (screenH * 0.92f) - dp(68) - dp(62) - dp(24));
        Md3.MaxHeightLinearLayout shell = new Md3.MaxHeightLinearLayout(ctx);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setMaxHeightPx((int) (screenH * 0.94f));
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

        LinearLayout split = new LinearLayout(ctx);
        split.setOrientation(LinearLayout.HORIZONTAL);
        split.setBaselineAligned(false);

        // ---------------- 左侧：可滚动分类列表 ----------------
        Md3.MaxHeightScrollView navScroll = new Md3.MaxHeightScrollView(ctx);
        navScroll.setMaxHeightPx(maxScrollH);
        navScroll.setBackground(Md3.navPanelBg(ctx));
        navScroll.setVerticalScrollBarEnabled(false);
        LinearLayout navPanel = new LinearLayout(ctx);
        navPanel.setOrientation(LinearLayout.VERTICAL);
        int navPad = Md3.STYLE == Theme.STYLE_COMIC ? dp(6) : dp(8);
        navPanel.setPadding(navPad, navPad, navPad, navPad);
        navLabels = new TextView[SECTION_COUNT];
        navItems = new View[SECTION_COUNT];
        navBars = new View[SECTION_COUNT];
        for (int i = 0; i < SECTION_COUNT; i++) {
            final int idx = i;
            boolean sel = selectedSection == idx;
            Md3.PressLinearLayout item = new Md3.PressLinearLayout(ctx);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setClickable(true);
            item.setFocusable(true);
            item.setBackground(Md3.navItemBg(ctx, sel));
            int sh = Md3.STYLE == Theme.STYLE_COMIC ? dp(3) : 0;
            item.setPadding(dp(10), dp(13), dp(8) + sh, dp(13) + sh);
            View bar = new View(ctx);
            bar.setBackgroundColor(sel ? Md3.PRIMARY : Color.TRANSPARENT);
            bar.setVisibility(Md3.navShowSelectionBar() ? View.VISIBLE : View.GONE);
            item.addView(bar, new LinearLayout.LayoutParams(dp(3), dp(18)));
            TextView lbl = Md3.label(ctx, "", 13f,
                    sel ? Md3.navSelectedTextColor() : Md3.ON_SURFACE_VARIANT, sel);
            if (Md3.STYLE == Theme.STYLE_COMIC) lbl.setTypeface(Md3.display(ctx));
            lbl.setSingleLine(false);
            lbl.setMaxLines(2);
            lbl.setLineSpacing(dp(2), 1f);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            llp.leftMargin = dp(8);
            item.addView(lbl, llp);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectSection(idx, d);
                }
            });
            navLabels[i] = lbl;
            navItems[i] = item;
            navBars[i] = bar;
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) ilp.topMargin = dp(6);
            navPanel.addView(item, ilp);
        }
        navScroll.addView(navPanel, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        split.addView(navScroll, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0.36f));

        View divider = new View(ctx);
        divider.setBackgroundColor(Md3.navDividerColor());
        split.addView(divider, new LinearLayout.LayoutParams(Md3.navDividerDp(ctx),
                LinearLayout.LayoutParams.MATCH_PARENT));

        // ---------------- 右侧：当前分区选项 ----------------
        LinearLayout detailPanel = new LinearLayout(ctx);
        detailPanel.setOrientation(LinearLayout.VERTICAL);
        detailScroll = new Md3.MaxHeightScrollView(ctx);
        detailScroll.setMaxHeightPx(maxScrollH);
        detailScroll.setVerticalScrollBarEnabled(true);
        detailScroll.setFillViewport(false);
        detailContent = new LinearLayout(ctx);
        detailContent.setOrientation(LinearLayout.VERTICAL);
        detailContent.setPadding(dp(10), dp(4), dp(12), dp(8));
        detailScroll.addView(detailContent, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        detailPanel.addView(detailScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        split.addView(detailPanel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0.64f));
        shell.addView(split, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout actionRow = new LinearLayout(ctx);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        actionRow.setPadding(dp(22), dp(6), dp(22), dp(16));
        dlgCloseBtn = Md3.button(ctx, "", Md3.BUTTON_FILLED, 14f);
        View actionSpacer = new View(ctx);
        actionRow.addView(actionSpacer, new LinearLayout.LayoutParams(0, 1, 1f));
        actionRow.addView(dlgCloseBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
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
        renderDetail(d, entrances);
        updateLanguage();
        if (d.isShowing() && Motion.enabled()) {
            for (int i = 0; i < entrances.size(); i++) {
                Motion.enterSubtle(entrances.get(i));
            }
        }
    }

    private void selectSection(final int idx, final Dialog d) {
        if (selectedSection == idx) return;
        Motion.settleTree(detailContent);
        selectedSection = idx;
        updateNavSelection();
        List<View> entrances = new ArrayList<>();
        renderDetail(d, entrances);
        updateLanguage();
        if (d.isShowing() && Motion.enabled()) {
            for (int i = 0; i < entrances.size(); i++) {
                Motion.enterSubtle(entrances.get(i));
            }
        }
    }

    private void updateNavSelection() {
        if (navItems == null) return;
        for (int i = 0; i < SECTION_COUNT; i++) {
            boolean sel = selectedSection == i;
            if (navItems[i] != null) navItems[i].setBackground(Md3.navItemBg(ctx, sel));
            if (navBars[i] != null) {
                navBars[i].setBackgroundColor(sel ? Md3.PRIMARY : Color.TRANSPARENT);
                navBars[i].setVisibility(Md3.navShowSelectionBar() ? View.VISIBLE : View.GONE);
            }
            if (navLabels[i] != null) {
                navLabels[i].setTextColor(sel ? Md3.navSelectedTextColor() : Md3.ON_SURFACE_VARIANT);
                navLabels[i].setTypeface(sel ? Md3.medium(ctx)
                        : (Md3.STYLE == Theme.STYLE_COMIC ? Md3.display(ctx) : android.graphics.Typeface.DEFAULT));
            }
        }
    }

    private void renderDetail(final Dialog d, List<View> entrances) {
        if (detailContent == null) return;
        Motion.settleTree(detailContent);
        clearDetailRefs();
        detailContent.removeAllViews();
        dlgDetailTitle = Md3.sectionTitle(ctx);
        dlgDetailTitle.setTextSize(Math.min(Md3.SECTION_TITLE_SP, 17f));
        LinearLayout header = Md3.sectionHeader(ctx, dlgDetailTitle);
        detailContent.addView(header, Md3.headerLp(ctx, 4));
        entrances.add(header);
        LinearLayout card;
        switch (selectedSection) {
            case SECTION_APPEARANCE: card = buildAppearanceCard(); break;
            case SECTION_DISPLAY: card = buildDisplayCard(); break;
            case SECTION_MODEL: card = buildModelCard(); break;
            case SECTION_CONTROLS: card = buildControlsCard(); break;
            case SECTION_PHYSICS: card = buildPhysicsCard(); break;
            case SECTION_GENERAL: card = buildGeneralCard(); break;
            case SECTION_POPUP: card = buildPopupCard(); break;
            case SECTION_ABOUT: card = buildAboutCard(); break;
            default: card = buildModsCard(); break;
        }
        detailContent.addView(card, Md3.cardLp(ctx, 8));
        entrances.add(card);
        if (detailScroll != null) {
            detailScroll.scrollTo(0, 0);
            detailScroll.post(new Runnable() {
                @Override
                public void run() {
                    if (detailScroll != null) detailScroll.scrollTo(0, 0);
                }
            });
        }
        dlgDetailTitle.setText(Md3.headerText(sectionName(selectedSection)));
    }

    // ------------------------------------------------------------------ 关于

    /** 关于页：上方官方游戏商标 + 字样，下方版本、说明、更新状态与检测更新/相关入口。 */
    private LinearLayout buildAboutCard() {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout brand = new LinearLayout(ctx);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setGravity(Gravity.CENTER_HORIZONTAL);
        brand.setPadding(dp(8), dp(10), dp(8), dp(14));
        ImageView logo = new ImageView(ctx);
        // 使用 1024x1024 高清商标资源，避免按密度选到小尺寸 mipmap 后被放大而模糊
        int iconId = ctx.getResources().getIdentifier("game_logo_hd", "drawable", ctx.getPackageName());
        if (iconId == 0) {
            iconId = ctx.getResources().getIdentifier("ic_launcher", "mipmap", ctx.getPackageName());
        }
        if (iconId != 0) logo.setImageResource(iconId);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setContentDescription(t("游戏商标", "Game logo"));
        logo.setTag("game_logo");
        brand.addView(logo, new LinearLayout.LayoutParams(dp(92), dp(92)));

        TextView name = Md3.label(ctx, "RIME BREAKOUT 3D", 18f, Md3.ON_SURFACE, true);
        if (Md3.STYLE == Theme.STYLE_COMIC) name.setTypeface(Md3.display(ctx));
        name.setAllCaps(false);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(8);
        brand.addView(name, nlp);

        dlgAboutSubtitle = Md3.label(ctx, t("霜砖 · 3D 打砖块", "Frost brick · 3D breakout"),
                12.5f, Md3.ON_SURFACE_VARIANT, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(2);
        brand.addView(dlgAboutSubtitle, slp);
        root.addView(brand, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout body = Md3.card(ctx);
        TextView ver = Md3.label(ctx, t("当前版本：v", "Current version: v") + host.currentVersion(),
                14f, Md3.PRIMARY, true);
        body.addView(ver);

        dlgAboutMsg = Md3.label(ctx, host.aboutText(), 14f, Md3.ON_SURFACE_VARIANT, false);
        dlgAboutMsg.setLineSpacing(dp(5), 1.0f);
        LinearLayout.LayoutParams mlp = Md3.cardLp(ctx, 12);
        body.addView(dlgAboutMsg, mlp);

        dlgAboutStatus = Md3.label(ctx, host.updateStatusText(), 12.5f, Md3.ON_SURFACE_VARIANT, false);
        dlgAboutStatus.setLineSpacing(dp(3), 1.0f);
        body.addView(dlgAboutStatus, Md3.cardLp(ctx, 12));

        dlgAboutCheckBtn = Md3.button(ctx, t("检测新版本", "Check for updates"), Md3.BUTTON_FILLED, 14f);
        body.addView(dlgAboutCheckBtn, Md3.cardLp(ctx, 12));
        dlgAboutCheckBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.checkForUpdates(true);
            }
        });

        LinearLayout links = new LinearLayout(ctx);
        links.setOrientation(LinearLayout.HORIZONTAL);
        links.setGravity(Gravity.CENTER_VERTICAL);
        TextView releaseLink = Md3.button(ctx, t("游戏发布页", "Releases"), Md3.BUTTON_TEXT, 13f);
        TextView engineLink = Md3.button(ctx, t("物理引擎", "Physics engine"), Md3.BUTTON_TEXT, 13f);
        links.addView(releaseLink, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        links.addView(engineLink, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        releaseLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.openUrl(host.releasesUrl());
            }
        });
        engineLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.openUrl(host.githubUrl());
            }
        });
        body.addView(links, Md3.cardLp(ctx, 8));

        root.addView(body, Md3.cardLp(ctx, 6));
        return root;
    }

    // ------------------------------------------------------------------ 外观与显示

    private LinearLayout buildAppearanceCard() {
        LinearLayout appearanceCard = Md3.card(ctx);
        dlgSecAppearance = Md3.sectionTitle(ctx);

        dlgStyleLabel = Md3.fieldLabel(ctx);
        appearanceCard.addView(dlgStyleLabel, Md3.cardLp(ctx, 2));

        LinearLayout styleList = new LinearLayout(ctx);
        styleList.setOrientation(LinearLayout.VERTICAL);
        dlgStyleTitles = new TextView[3];
        dlgStyleSubs = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            final boolean selected = host.uiStyle() == idx;
            LinearLayout cell = new LinearLayout(ctx);
            cell.setOrientation(LinearLayout.HORIZONTAL);
            cell.setGravity(Gravity.CENTER_VERTICAL);
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setBackground(Md3.optionCardBg(ctx, selected));
            int optSh = Md3.optionCardShadowPadPx(ctx);
            if (Md3.STYLE == Theme.STYLE_COMIC) {
                cell.setPadding(dp(3), dp(3), optSh + dp(3), optSh + dp(3));
            } else {
                cell.setClipToOutline(true);
                // 与卡片圆角留出安全间距，避免预览缩略图左上角/左下角被卡片轮廓裁切
                cell.setPadding(dp(6), dp(6), dp(6), dp(6));
            }

            FrameLayout previewWrap = new FrameLayout(ctx);
            Md3.StylePreviewView preview = new Md3.StylePreviewView(ctx, idx);
            previewWrap.addView(preview, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, dp(52)));
            if (selected) {
                Md3.CheckBadgeView badge = new Md3.CheckBadgeView(ctx);
                FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.TOP | Gravity.START);
                blp.leftMargin = dp(3);
                blp.topMargin = dp(3);
                previewWrap.addView(badge, blp);
            }
            cell.addView(previewWrap, new LinearLayout.LayoutParams(dp(82),
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout textBox = new LinearLayout(ctx);
            textBox.setOrientation(LinearLayout.VERTICAL);
            textBox.setPadding(dp(10), dp(6), dp(8), dp(6));
            TextView name = Md3.label(ctx, "", 13.5f, Md3.ON_SURFACE, true);
            if (Md3.STYLE == Theme.STYLE_COMIC) {
                name.setTypeface(Md3.display(ctx));
                name.setAllCaps(true);
                name.setLetterSpacing(0.03f);
            }
            name.setSingleLine(true);
            TextView sub = Md3.label(ctx, "", Md3.STYLE == Theme.STYLE_HYPER ? 10.5f : 11f,
                    Md3.ON_SURFACE_VARIANT, false);
            sub.setSingleLine(false);
            sub.setMaxLines(2);
            textBox.addView(name);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(2);
            textBox.addView(sub, slp);
            cell.addView(textBox, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.applyUiStyle(idx);
                }
            });
            dlgStyleTitles[i] = name;
            dlgStyleSubs[i] = sub;
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) clp.topMargin = dp(8);
            styleList.addView(cell, clp);
        }
        appearanceCard.addView(styleList, Md3.cardLp(ctx, 8));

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
            dot.setSizeDp(Md3.STYLE == Theme.STYLE_COMIC ? 36f : 32f);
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
            if (i > 0) dlp.leftMargin = dp(Md3.STYLE == Theme.STYLE_COMIC ? 4 : 8);
            accentRow.addView(dot, dlp);
        }
        appearanceCard.addView(scrollable(accentRow), Md3.cardLp(ctx, 8));

        dlgAppIconLabel = Md3.fieldLabel(ctx);
        appearanceCard.addView(dlgAppIconLabel, Md3.cardLp(ctx, 14));
        LinearLayout iconRow = new LinearLayout(ctx);
        iconRow.setOrientation(LinearLayout.HORIZONTAL);
        iconRow.setGravity(Gravity.CENTER_VERTICAL);
        dlgAppIconOptions = new TextView[2];
        dlgAppIconCells = new View[2];
        for (int i = 0; i < 2; i++) {
            final int idx = APP_ICON_ORDER[i];
            final boolean selected = host.appIcon() == idx;
            LinearLayout cell = new LinearLayout(ctx);
            cell.setOrientation(LinearLayout.HORIZONTAL);
            cell.setGravity(Gravity.CENTER_VERTICAL);
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setBackground(Md3.optionCardBg(ctx, selected));
            cell.setPadding(dp(8), dp(8), dp(8), dp(8));
            cell.setContentDescription(t("应用图标", "App icon") + " "
                    + (host.lang() == 1 ? APP_ICON_NAMES_EN[idx] : APP_ICON_NAMES_ZH[idx]));

            FrameLayout iconWrap = new FrameLayout(ctx);
            ImageView iconPreview = new ImageView(ctx);
            iconPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int resId = 0;
            try {
                resId = ctx.getResources().getIdentifier(APP_ICON_RES[idx], "mipmap", ctx.getPackageName());
            } catch (Throwable ignored) {
                resId = 0;
            }
            if (resId != 0) {
                iconPreview.setImageResource(resId);
            } else {
                iconPreview.setImageDrawable(new android.graphics.drawable.ColorDrawable(APP_ICON_FALLBACK[idx]));
            }
            iconWrap.addView(iconPreview, new FrameLayout.LayoutParams(dp(38), dp(38)));
            if (selected) {
                Md3.CheckBadgeView badge = new Md3.CheckBadgeView(ctx);
                FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.TOP | Gravity.START);
                iconWrap.addView(badge, blp);
            }
            cell.addView(iconWrap, new LinearLayout.LayoutParams(dp(42),
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView name = Md3.label(ctx, "", 13f, Md3.ON_SURFACE, true);
            name.setSingleLine(true);
            cell.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.applyAppIcon(idx);
                }
            });
            dlgAppIconOptions[i] = name;
            dlgAppIconCells[i] = cell;
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) clp.leftMargin = dp(8);
            iconRow.addView(cell, clp);
        }
        appearanceCard.addView(iconRow, Md3.cardLp(ctx, 8));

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
        appearanceCard.addView(Md3.rowToggle(ctx, dlgLivelyLabel, dlgLivelySwitch), Md3.cardLp(ctx, 12));
        return appearanceCard;
    }

    // ------------------------------------------------------------------ 画面

    private LinearLayout buildDisplayCard() {
        LinearLayout displayCard = Md3.card(ctx);
        dlgRendererLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgBtnGl = Md3.chip(ctx, "OpenGL", host.rendererMode() == 0, 11f);
        dlgBtnVk = Md3.chip(ctx, "Vulkan", host.rendererMode() == 1, 11f);
        dlgBtnGl.setPadding(dp(6), dp(7), dp(6), dp(7));
        dlgBtnVk.setPadding(dp(6), dp(7), dp(6), dp(7));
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
        displayCard.addView(Md3.rowScrollable(ctx, dlgRendererLabel, chipPair(44, dlgBtnGl, dlgBtnVk)),
                Md3.cardLp(ctx, 8));

        dlgLightLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgLightSwitch = new Md3.Switch(ctx, host.lighting());
        dlgLightSwitch.setContentDescription(t("动态光影", "Dynamic lighting"));
        dlgLightSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyLighting(isChecked);
            }
        });
        displayCard.addView(Md3.rowToggle(ctx, dlgLightLabel, dlgLightSwitch), Md3.cardLp(ctx, 6));

        LinearLayout glowHead = new LinearLayout(ctx);
        glowHead.setOrientation(LinearLayout.HORIZONTAL);
        glowHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgGlowLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        glowHead.addView(dlgGlowLabel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgGlowValue = Md3.label(ctx, glowText(host.glow()), 14f, Md3.PRIMARY, true);
        dlgGlowValue.setGravity(Gravity.END);
        glowHead.addView(dlgGlowValue);
        displayCard.addView(glowHead, Md3.cardLp(ctx, 10));

        dlgGlowBar = Md3.slider(ctx, GLOW_STEPS, glowProgress(host.glow()));
        dlgGlowBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = GameCore.clampGlow(progress * GLOW_STEP);
                host.applyGlow(v);
                if (dlgGlowValue != null) {
                    dlgGlowValue.setText(glowText(v));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        displayCard.addView(dlgGlowBar, Md3.cardLp(ctx, 2));

        LinearLayout specHead = new LinearLayout(ctx);
        specHead.setOrientation(LinearLayout.HORIZONTAL);
        specHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgSpecLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        specHead.addView(dlgSpecLabel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgSpecValue = Md3.label(ctx, specText(host.specular()), 14f, Md3.PRIMARY, true);
        dlgSpecValue.setGravity(Gravity.END);
        specHead.addView(dlgSpecValue);
        displayCard.addView(specHead, Md3.cardLp(ctx, 10));

        dlgSpecBar = Md3.slider(ctx, SPEC_STEPS, specProgress(host.specular()));
        dlgSpecBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = GameCore.clampSpecular(progress * SPEC_STEP);
                host.applySpecular(v);
                if (dlgSpecValue != null) {
                    dlgSpecValue.setText(specText(v));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        displayCard.addView(dlgSpecBar, Md3.cardLp(ctx, 2));

        dlgTrailLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgTrailSwitch = new Md3.Switch(ctx, host.paddleTrail());
        dlgTrailSwitch.setContentDescription(t("挡板滑动残影", "Paddle afterimage"));
        dlgTrailSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyPaddleTrail(isChecked);
            }
        });
        displayCard.addView(Md3.rowToggle(ctx, dlgTrailLabel, dlgTrailSwitch), Md3.cardLp(ctx, 6));

        dlgShowFpsLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgShowFpsSwitch = new Md3.Switch(ctx, host.showFps());
        dlgShowFpsSwitch.setContentDescription(t("显示帧率", "Show FPS"));
        dlgShowFpsSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyShowFps(isChecked);
            }
        });
        displayCard.addView(Md3.rowToggle(ctx, dlgShowFpsLabel, dlgShowFpsSwitch), Md3.cardLp(ctx, 6));

        dlgFpsLimitLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgFpsLimitPills = new TextView[FPS_LIMITS.length];
        for (int i = 0; i < FPS_LIMITS.length; i++) {
            final int limit = FPS_LIMITS[i];
            dlgFpsLimitPills[i] = Md3.chip(ctx, fpsLimitLabel(i), false, 10.5f);
            Md3.styleChip(dlgFpsLimitPills[i], host.fpsLimit() == limit, 10.5f);
            dlgFpsLimitPills[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.applyFpsLimit(limit);
                    for (int j = 0; j < dlgFpsLimitPills.length; j++) {
                        Md3.styleChip(dlgFpsLimitPills[j], FPS_LIMITS[j] == limit, 10.5f);
                    }
                }
            });
        }
        displayCard.addView(Md3.rowScrollable(ctx, dlgFpsLimitLabel, chipRow4(dlgFpsLimitPills)),
                Md3.cardLp(ctx, 8));

        dlgFrameInterpLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgFrameInterpSwitch = new Md3.Switch(ctx, host.frameInterp());
        dlgFrameInterpSwitch.setContentDescription(t("插帧", "Frame interpolation"));
        dlgFrameInterpSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyFrameInterp(isChecked);
            }
        });
        displayCard.addView(Md3.rowToggle(ctx, dlgFrameInterpLabel, dlgFrameInterpSwitch), Md3.cardLp(ctx, 6));

        dlgUiInterpLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgUiInterpSwitch = new Md3.Switch(ctx, host.uiInterp());
        dlgUiInterpSwitch.setContentDescription(t("界面插帧", "UI interpolation"));
        dlgUiInterpSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyUiInterp(isChecked);
            }
        });
        displayCard.addView(Md3.rowToggle(ctx, dlgUiInterpLabel, dlgUiInterpSwitch), Md3.cardLp(ctx, 6));

        dlgAaLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgAaSwitch = new Md3.Switch(ctx, host.antialias());
        dlgAaSwitch.setContentDescription(t("抗锯齿", "Anti-aliasing"));
        dlgAaSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyAntialias(isChecked);
            }
        });
        displayCard.addView(Md3.rowToggle(ctx, dlgAaLabel, dlgAaSwitch), Md3.cardLp(ctx, 6));

        LinearLayout aaHead = new LinearLayout(ctx);
        aaHead.setOrientation(LinearLayout.HORIZONTAL);
        aaHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgAaStrengthLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        aaHead.addView(dlgAaStrengthLabel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgAaValue = Md3.label(ctx, aaText(host.aaSamples()), 14f, Md3.PRIMARY, true);
        dlgAaValue.setGravity(Gravity.END);
        aaHead.addView(dlgAaValue);
        displayCard.addView(aaHead, Md3.cardLp(ctx, 10));

        dlgAaBar = Md3.slider(ctx, AA_STEPS, aaProgress(host.aaSamples()));
        dlgAaBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                int samples = aaFromProgress(progress);
                host.applyAaSamples(samples);
                if (dlgAaValue != null) {
                    dlgAaValue.setText(aaText(samples));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        displayCard.addView(dlgAaBar, Md3.cardLp(ctx, 2));

        dlgQualityLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgQualityPills = new TextView[QUALITY_LABELS_ZH.length];
        for (int i = 0; i < dlgQualityPills.length; i++) {
            final int q = i;
            dlgQualityPills[i] = Md3.chip(ctx, qualityLabel(i), false, 10.5f);
            Md3.styleChip(dlgQualityPills[i], host.renderQuality() == q, 10.5f);
            dlgQualityPills[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.applyRenderQuality(q);
                    for (int j = 0; j < dlgQualityPills.length; j++) {
                        Md3.styleChip(dlgQualityPills[j], j == q, 10.5f);
                    }
                }
            });
        }
        displayCard.addView(Md3.rowScrollable(ctx, dlgQualityLabel, chipRow4(dlgQualityPills)),
                Md3.cardLp(ctx, 8));
        return displayCard;
    }

    // ------------------------------------------------------------------ 物理（引擎 1.0 能力开关）

    private LinearLayout buildPhysicsCard() {
        LinearLayout card = Md3.card(ctx);
        dlgMeshFloorLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgMeshFloorSwitch = new Md3.Switch(ctx, host.meshFloor());
        dlgMeshFloorSwitch.setContentDescription(t("三角网格地面", "Triangle mesh floor"));
        dlgMeshFloorSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyMeshFloor(isChecked);
            }
        });
        card.addView(Md3.rowToggle(ctx, dlgMeshFloorLabel, dlgMeshFloorSwitch), Md3.cardLp(ctx, 8));

        dlgCcdLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgCcdSwitch = new Md3.Switch(ctx, host.ballCcd());
        dlgCcdSwitch.setContentDescription(t("连续碰撞检测", "Continuous collision"));
        dlgCcdSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyBallCcd(isChecked);
            }
        });
        card.addView(Md3.rowToggle(ctx, dlgCcdLabel, dlgCcdSwitch), Md3.cardLp(ctx, 6));

        dlgParallelLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgParallelSwitch = new Md3.Switch(ctx, host.parallelSolve());
        dlgParallelSwitch.setContentDescription(t("岛屿并行求解", "Island parallel solver"));
        dlgParallelSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyParallelSolve(isChecked);
            }
        });
        card.addView(Md3.rowToggle(ctx, dlgParallelLabel, dlgParallelSwitch), Md3.cardLp(ctx, 6));

        dlgAimLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgAimSwitch = new Md3.Switch(ctx, host.aimGuide());
        dlgAimSwitch.setContentDescription(t("瞄准辅助线", "Aim guide"));
        dlgAimSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyAimGuide(isChecked);
            }
        });
        card.addView(Md3.rowToggle(ctx, dlgAimLabel, dlgAimSwitch), Md3.cardLp(ctx, 6));

        dlgDebugLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgDebugSwitch = new Md3.Switch(ctx, host.debugDraw());
        dlgDebugSwitch.setContentDescription(t("物理调视线框", "Physics debug wireframe"));
        dlgDebugSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyDebugDraw(isChecked);
            }
        });
        card.addView(Md3.rowToggle(ctx, dlgDebugLabel, dlgDebugSwitch), Md3.cardLp(ctx, 6));
        return card;
    }

    // ------------------------------------------------------------------ 操控

    private LinearLayout buildModelCard() {
        LinearLayout modelCard = Md3.card(ctx);
        dlgPaddleColorLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        modelCard.addView(dlgPaddleColorLabel, Md3.cardLp(ctx, 2));
        modelCard.addView(buildPaddleColorGrid(), Md3.cardLp(ctx, 2));

        dlgBallAppearLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        modelCard.addView(dlgBallAppearLabel, Md3.cardLp(ctx, 16));

        dlgBallShapeLabel = Md3.label(ctx, "", 13f, Md3.ON_SURFACE_VARIANT, false);
        modelCard.addView(dlgBallShapeLabel, Md3.cardLp(ctx, 8));
        modelCard.addView(buildBallShapeGrid(), Md3.cardLp(ctx, 4));

        dlgBallColorLabel = Md3.label(ctx, "", 13f, Md3.ON_SURFACE_VARIANT, false);
        modelCard.addView(dlgBallColorLabel, Md3.cardLp(ctx, 10));
        modelCard.addView(buildBallColorGrid(), Md3.cardLp(ctx, 2));

        LinearLayout ballSizeHead = new LinearLayout(ctx);
        ballSizeHead.setOrientation(LinearLayout.HORIZONTAL);
        ballSizeHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgBallSizeLabel = Md3.label(ctx, "", 13f, Md3.ON_SURFACE_VARIANT, false);
        ballSizeHead.addView(dlgBallSizeLabel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgBallSizeValue = Md3.label(ctx, String.format(Locale.US, "%.2f", host.ballRadius()),
                13.5f, Md3.PRIMARY, true);
        dlgBallSizeValue.setGravity(Gravity.END);
        ballSizeHead.addView(dlgBallSizeValue);
        modelCard.addView(ballSizeHead, Md3.cardLp(ctx, 12));

        dlgBallSizeBar = Md3.slider(ctx, BALL_SIZE_STEPS, ballSizeProgress(host.ballRadius()));
        dlgBallSizeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = GameCore.clampBallRadius(GameCore.BALL_RADIUS_MIN + progress * BALL_SIZE_STEP);
                host.applyBallRadius(v);
                if (dlgBallSizeValue != null) {
                    dlgBallSizeValue.setText(String.format(Locale.US, "%.2f", v));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        modelCard.addView(dlgBallSizeBar, Md3.cardLp(ctx, 2));

        LinearLayout paddleLenHead = new LinearLayout(ctx);
        paddleLenHead.setOrientation(LinearLayout.HORIZONTAL);
        paddleLenHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgPaddleLenLabel = Md3.label(ctx, "", 13f, Md3.ON_SURFACE_VARIANT, false);
        paddleLenHead.addView(dlgPaddleLenLabel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgPaddleLenValue = Md3.label(ctx, paddleLenText(host.paddleHalfX()), 13.5f, Md3.PRIMARY, true);
        dlgPaddleLenValue.setGravity(Gravity.END);
        paddleLenHead.addView(dlgPaddleLenValue);
        modelCard.addView(paddleLenHead, Md3.cardLp(ctx, 12));

        dlgPaddleLenBar = Md3.slider(ctx, PADDLE_LEN_STEPS, paddleLenProgress(host.paddleHalfX()));
        dlgPaddleLenBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = GameCore.clampPaddleHalfX(GameCore.PADDLE_HALF_X_MIN + progress * PADDLE_LEN_STEP);
                host.applyPaddleHalfX(v);
                if (dlgPaddleLenValue != null) {
                    dlgPaddleLenValue.setText(paddleLenText(v));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        modelCard.addView(dlgPaddleLenBar, Md3.cardLp(ctx, 2));
        return modelCard;
    }

    private LinearLayout buildControlsCard() {
        LinearLayout controlsCard = Md3.card(ctx);
        LinearLayout sensHead = new LinearLayout(ctx);
        sensHead.setOrientation(LinearLayout.HORIZONTAL);
        sensHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgSensLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        sensHead.addView(dlgSensLabel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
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
        scaleRow.addView(dlgLow, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        scaleRow.addView(dlgHigh, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        controlsCard.addView(scaleRow, Md3.cardLp(ctx, 0));
        dlgSensHint = Md3.label(ctx, "", 11.5f, Md3.ON_SURFACE_VARIANT, false);
        controlsCard.addView(dlgSensHint, Md3.cardLp(ctx, 6));
        return controlsCard;
    }

    private static String specText(float value) {
        return Math.round(GameCore.clampSpecular(value) * 100f) + "%";
    }

    private static int specProgress(float value) {
        int p = Math.round(GameCore.clampSpecular(value) / SPEC_STEP);
        return Math.max(0, Math.min(SPEC_STEPS, p));
    }

    private String ballShapeName(int i) {
        return t(BALL_SHAPE_NAMES_ZH[i], BALL_SHAPE_NAMES_EN[i]);
    }

    private String ballColorName(int i) {
        return t(BALL_COLOR_NAMES_ZH[i], BALL_COLOR_NAMES_EN[i]);
    }

    private static int ballSizeProgress(float radius) {
        float v = GameCore.clampBallRadius(radius);
        int p = Math.round((v - GameCore.BALL_RADIUS_MIN) / BALL_SIZE_STEP);
        return Math.max(0, Math.min(BALL_SIZE_STEPS, p));
    }

    private static String glowText(float value) {
        return Math.round(GameCore.clampGlow(value) * 100f) + "%";
    }

    private static int glowProgress(float value) {
        int p = Math.round(GameCore.clampGlow(value) / GLOW_STEP);
        return Math.max(0, Math.min(GLOW_STEPS, p));
    }

    private static String aaText(int samples) {
        return GameCore.clampAaSamples(samples) + "×";
    }

    private static int aaProgress(int samples) {
        int s = GameCore.clampAaSamples(samples);
        return s >= 8 ? 2 : (s >= 4 ? 1 : 0);
    }

    private static int aaFromProgress(int progress) {
        return progress <= 0 ? AA_LEVELS[0] : (progress >= 2 ? AA_LEVELS[2] : AA_LEVELS[1]);
    }

    private static String paddleLenText(float halfX) {
        return String.format(Locale.US, "%.2f", GameCore.clampPaddleHalfX(halfX) * 2f);
    }

    private static int paddleLenProgress(float halfX) {
        float v = GameCore.clampPaddleHalfX(halfX);
        int p = Math.round((v - GameCore.PADDLE_HALF_X_MIN) / PADDLE_LEN_STEP);
        return Math.max(0, Math.min(PADDLE_LEN_STEPS, p));
    }

    /** 英文名较长者缩小字号，保证窄屏三列与漫画主题大写 / 字距下不截断。 */
    private float ballShapeChipSp(int idx) {
        if (host.lang() != 1) return 10.5f;
        int len = BALL_SHAPE_NAMES_EN[idx].length();
        if (len >= 11) return 8.0f;
        if (len >= 10) return 8.5f;
        if (len >= 8) return 9.0f;
        return 9.5f;
    }

    private void styleBallShapePill(TextView v, int idx) {
        if (v == null) return;
        Md3.styleChip(v, host.ballShape() == idx, ballShapeChipSp(idx));
        if (Md3.STYLE == Theme.STYLE_COMIC) {
            v.setLetterSpacing(host.lang() == 1 ? 0.01f : 0.03f);
        }
        v.setText(ballShapeName(idx));
        v.setContentDescription(ballShapeName(idx));
    }

    /** 球体形状网格：每行 3 项等宽排布（共 10 种形状），窄屏英文最长词也不截断。 */
    private LinearLayout buildBallShapeGrid() {
        LinearLayout grid = new LinearLayout(ctx);
        grid.setOrientation(LinearLayout.VERTICAL);
        dlgBallShapePills = new TextView[Math.min(GameCore.BALL_SHAPES, BALL_SHAPE_NAMES_ZH.length)];
        int cols = 3;
        int sh = dp(Md3.CHIP_SHADOW_DP);
        int gap = dp(5);
        for (int i = 0; i < dlgBallShapePills.length; i += cols) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int j = i; j < i + cols; j++) {
                if (j < dlgBallShapePills.length) {
                    final int idx = j;
                    TextView pill = Md3.chip(ctx, ballShapeName(idx), host.ballShape() == idx, ballShapeChipSp(idx));
                    pill.setMinWidth(0);
                    pill.setSingleLine(true);
                    pill.setPadding(dp(2), dp(6), dp(2) + sh, dp(6) + sh);
                    pill.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            host.applyBallShape(idx);
                            if (dlgBallShapePills != null) {
                                for (int k = 0; k < dlgBallShapePills.length; k++) {
                                    styleBallShapePill(dlgBallShapePills[k], k);
                                }
                            }
                        }
                    });
                    styleBallShapePill(pill, idx);
                    dlgBallShapePills[j] = pill;
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (j > i) lp.leftMargin = gap;
                    row.addView(pill, lp);
                } else {
                    View spacer = new View(ctx);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
                    if (j > i) lp.leftMargin = gap;
                    row.addView(spacer, lp);
                }
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) rlp.topMargin = gap;
            grid.addView(row, rlp);
        }
        return grid;
    }

    private void styleBallColorPill(TextView v, int idx) {
        if (v == null) return;
        int color = GameCore.BALL_COLORS[idx];
        boolean selected = host.ballColor() == color;
        v.setBackground(Md3.rounded(ctx, color, Math.max(4, Md3.optionCardRadiusDp() - 4), 0x33000000, 1));
        v.setTextColor(Theme.contrastOn(color));
        v.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        v.setText((selected ? "✓ " : "") + ballColorName(idx));
        v.setSingleLine(true);
        v.setContentDescription(t("球体颜色 ", "Ball color ") + ballColorName(idx));
    }

    private LinearLayout buildBallColorGrid() {
        LinearLayout grid = new LinearLayout(ctx);
        grid.setOrientation(LinearLayout.VERTICAL);
        dlgBallColorPills = new TextView[GameCore.BALL_COLORS.length];
        int cols = 4;
        for (int i = 0; i < dlgBallColorPills.length; i += cols) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int j = i; j < Math.min(i + cols, dlgBallColorPills.length); j++) {
                final int idx = j;
                TextView pill = new TextView(ctx);
                pill.setGravity(Gravity.CENTER);
                pill.setTextSize(11f);
                pill.setPadding(dp(3), dp(7), dp(3), dp(7));
                styleBallColorPill(pill, idx);
                pill.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        host.applyBallColor(GameCore.BALL_COLORS[idx]);
                        if (dlgBallColorPills != null) {
                            for (int k = 0; k < dlgBallColorPills.length; k++) {
                                styleBallColorPill(dlgBallColorPills[k], k);
                            }
                        }
                    }
                });
                dlgBallColorPills[j] = pill;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (j > i) lp.leftMargin = dp(5);
                row.addView(pill, lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) rlp.topMargin = dp(5);
            grid.addView(row, rlp);
        }
        return grid;
    }

    private String paddleColorName(int i) {
        return t(PADDLE_COLOR_NAMES_ZH[i], PADDLE_COLOR_NAMES_EN[i]);
    }

    private void stylePaddlePill(TextView v, int idx) {
        int color = GameCore.PADDLE_COLORS[idx];
        boolean selected = host.paddleColor() == color;
        v.setBackground(Md3.rounded(ctx, color, Math.max(4, Md3.optionCardRadiusDp() - 4), 0x33000000, 1));
        v.setTextColor(Theme.contrastOn(color));
        v.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        v.setText((selected ? "✓ " : "") + paddleColorName(idx));
        v.setSingleLine(true);
        v.setContentDescription(paddleColorName(idx));
    }

    private LinearLayout buildPaddleColorGrid() {
        LinearLayout grid = new LinearLayout(ctx);
        grid.setOrientation(LinearLayout.VERTICAL);
        dlgPaddleColorPills = new TextView[GameCore.PADDLE_COLORS.length];
        for (int i = 0; i < dlgPaddleColorPills.length; i += 3) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int j = i; j < Math.min(i + 3, dlgPaddleColorPills.length); j++) {
                final int idx = j;
                TextView pill = new TextView(ctx);
                pill.setGravity(Gravity.CENTER);
                pill.setTextSize(11.5f);
                pill.setPadding(dp(4), dp(7), dp(4), dp(7));
                stylePaddlePill(pill, idx);
                pill.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        host.applyPaddleColor(GameCore.PADDLE_COLORS[idx]);
                        for (int k = 0; k < dlgPaddleColorPills.length; k++) {
                            stylePaddlePill(dlgPaddleColorPills[k], k);
                        }
                    }
                });
                dlgPaddleColorPills[j] = pill;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (j > i) lp.leftMargin = dp(6);
                row.addView(pill, lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) rlp.topMargin = dp(6);
            grid.addView(row, rlp);
        }
        return grid;
    }

    // ------------------------------------------------------------------ 通用

    private LinearLayout buildGeneralCard() {
        LinearLayout generalCard = Md3.card(ctx);
        dlgLangLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        int langSetting = host.langSetting();
        dlgBtnZh = Md3.chip(ctx, "中文", langSetting == 0, 11f);
        dlgBtnEn = Md3.chip(ctx, "English", langSetting == 1, 11f);
        dlgBtnSys = Md3.chip(ctx, t("跟随系统", "System"), langSetting == 2, 11f);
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
        dlgBtnSys.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.applyLanguage(2);
            }
        });
        generalCard.addView(Md3.rowScrollable(ctx, dlgLangLabel,
                evenChipRow(dlgBtnZh, dlgBtnEn, dlgBtnSys)), Md3.cardLp(ctx, 8));

        dlgUpdateLabel = Md3.label(ctx, "", 14f, Md3.ON_SURFACE, false);
        dlgUpdateSwitch = new Md3.Switch(ctx, host.updateCheckOnStart());
        dlgUpdateSwitch.setContentDescription(t("进入游戏时检测更新", "Check for updates on launch"));
        dlgUpdateSwitch.setOnCheckedChangeListener(new Md3.Switch.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(Md3.Switch view, boolean isChecked) {
                host.applyUpdateCheckOnStart(isChecked);
            }
        });
        generalCard.addView(Md3.rowToggle(ctx, dlgUpdateLabel, dlgUpdateSwitch), Md3.cardLp(ctx, 6));
        return generalCard;
    }

    // ------------------------------------------------------------------ 积分跳字

    private LinearLayout buildPopupCard() {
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

        dlgPopupFontLabel = Md3.label(ctx, "", 13f, Md3.ON_SURFACE, false);
        dlgPopupFontPills = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView pill = Md3.chip(ctx, fontName(i), host.popupFont() == idx, 11.5f);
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
        }
        popupCard.addView(dlgPopupFontLabel, Md3.cardLp(ctx, 10));
        popupCard.addView(evenChipRow(dlgPopupFontPills), Md3.cardLp(ctx, 6));

        LinearLayout strokeHead = new LinearLayout(ctx);
        strokeHead.setOrientation(LinearLayout.HORIZONTAL);
        strokeHead.setGravity(Gravity.CENTER_VERTICAL);
        dlgPopupStrokeLabel = Md3.label(ctx, "", 13f, Md3.ON_SURFACE, false);
        strokeHead.addView(dlgPopupStrokeLabel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dlgPopupStrokeVal = Md3.label(ctx, String.format(Locale.US, "%.1f", host.popupStrokeWidth()), 13f, Md3.PRIMARY, true);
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

        dlgPopupColorLabel = Md3.label(ctx, "", 13f, Md3.ON_SURFACE, false);
        dlgPopupColorPills = new TextView[STROKE_COLORS.length];
        for (int i = 0; i < STROKE_COLORS.length; i++) {
            final int idx = i;
            TextView pill = Md3.chip(ctx, colorName(i), host.popupStrokeColor() == STROKE_COLORS[idx], 9.5f);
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
        }
        popupCard.addView(dlgPopupColorLabel, Md3.cardLp(ctx, 10));
        popupCard.addView(evenChipRow(dlgPopupColorPills), Md3.cardLp(ctx, 6));
        return popupCard;
    }

    // ------------------------------------------------------------------ 模组

    private LinearLayout buildModsCard() {
        LinearLayout modsCard = Md3.card(ctx);
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);

        dlgImportMods = Md3.button(ctx, "", Md3.BUTTON_TONAL, 12f);
        dlgImportMods.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.pickModPackage();
            }
        });
        actions.addView(dlgImportMods, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f));

        dlgModsFoldAll = Md3.button(ctx, "", Md3.BUTTON_TONAL, 12f);
        dlgModsFoldAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ModRuntime rt = host.mods();
                if (rt == null) return;
                boolean anyExpanded = false;
                for (ModRuntime.Mod m : rt.mods()) if (!m.folded) { anyExpanded = true; break; }
                for (ModRuntime.Mod m : rt.mods()) rt.setFolded(m.id, anyExpanded);
                rebuildModsUi();
            }
        });
        LinearLayout.LayoutParams fal = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        fal.leftMargin = dp(6);
        actions.addView(dlgModsFoldAll, fal);

        dlgModsReload = Md3.button(ctx, "", Md3.BUTTON_TONAL, 12f);
        dlgModsReload.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.reloadMods();
                rebuildModsUi();
            }
        });
        LinearLayout.LayoutParams ral = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ral.leftMargin = dp(6);
        actions.addView(dlgModsReload, ral);
        modsCard.addView(actions, Md3.cardLp(ctx, 6));

        modsHost = new LinearLayout(ctx);
        modsHost.setOrientation(LinearLayout.VERTICAL);
        modsCard.addView(modsHost, Md3.cardLp(ctx, 10));
        rebuildModsUi();
        return modsCard;
    }

    private HorizontalScrollView scrollable(View child) {
        HorizontalScrollView hs = new HorizontalScrollView(ctx);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(child, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        return hs;
    }

    public void refreshPreview() {
        hud.refreshPopupPreview(popupPreview);
    }

    private LinearLayout chipPair(int minWidthDp, TextView a, TextView b) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        a.setMinWidth(dp(minWidthDp));
        b.setMinWidth(dp(minWidthDp));
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.12f);
        p1.rightMargin = dp(6);
        row.addView(a, p1);
        row.addView(b, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0.88f));
        return row;
    }

    /** 等分紧凑 chip 行：覆盖 Md3.chip 默认大内边距并强制单行，保证窄栏下文案不换行/裁切。 */
    private LinearLayout evenChipRow(TextView... chips) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int sh = dp(Md3.CHIP_SHADOW_DP);
        for (int i = 0; i < chips.length; i++) {
            chips[i].setMinWidth(0);
            chips[i].setSingleLine(true);
            chips[i].setPadding(dp(3), dp(6), dp(3) + sh, dp(6) + sh);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(3);
            row.addView(chips[i], lp);
        }
        return row;
    }

    private LinearLayout chipRow4(TextView... chips) {
        return evenChipRow(chips);
    }

    private String fpsLimitLabel(int i) {
        return host.lang() == 1 ? FPS_LABELS_EN[i] : FPS_LABELS_ZH[i];
    }

    private String qualityLabel(int i) {
        return host.lang() == 1 ? QUALITY_LABELS_EN[i] : QUALITY_LABELS_ZH[i];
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
            Md3.styleChip(dlgPopupFontPills[i], host.popupFont() == i, 11.5f);
        }
    }

    private void updateColorPills() {
        if (dlgPopupColorPills == null) return;
        for (int i = 0; i < dlgPopupColorPills.length; i++) {
            Md3.styleChip(dlgPopupColorPills[i], host.popupStrokeColor() == STROKE_COLORS[i], 9.5f);
        }
    }

    public void updateLanguage() {
        if (dlgTitle != null) dlgTitle.setText(Md3.headerText(t("设置", "Settings")));
        if (navLabels != null) {
            for (int i = 0; i < SECTION_COUNT; i++) {
                if (navLabels[i] != null) navLabels[i].setText(Md3.headerText(sectionName(i)));
            }
        }
        if (dlgDetailTitle != null) dlgDetailTitle.setText(Md3.headerText(sectionName(selectedSection)));
        if (dlgSecAppearance != null) dlgSecAppearance.setText(Md3.headerText(t("外观与显示", "Appearance & display")));
        if (dlgStyleLabel != null) dlgStyleLabel.setText(Md3.headerText("Personality"));
        if (dlgAccentLabel != null) dlgAccentLabel.setText(Md3.headerText(t("主题色", "Accent")));
        if (dlgAppIconLabel != null) dlgAppIconLabel.setText(Md3.headerText(t("应用图标", "App icon")));
        if (dlgAppIconOptions != null && dlgAppIconCells != null) {
            for (int i = 0; i < 2; i++) {
                int idx = APP_ICON_ORDER[i];
                String name = host.lang() == 1 ? APP_ICON_NAMES_EN[idx] : APP_ICON_NAMES_ZH[idx];
                if (dlgAppIconOptions[i] != null) dlgAppIconOptions[i].setText(name);
                if (dlgAppIconCells[i] != null) {
                    dlgAppIconCells[i].setBackground(Md3.optionCardBg(ctx, host.appIcon() == idx));
                    dlgAppIconCells[i].setContentDescription(t("应用图标", "App icon") + " " + name);
                }
            }
        }
        if (dlgStyleTitles != null && dlgStyleSubs != null) {
            for (int i = 0; i < 3; i++) {
                if (dlgStyleTitles[i] != null) {
                    dlgStyleTitles[i].setText(STYLE_TITLES[i]);
                    dlgStyleTitles[i].setAllCaps(Md3.STYLE == Theme.STYLE_COMIC);
                }
                if (dlgStyleSubs[i] != null) dlgStyleSubs[i].setText(STYLE_SUBS[i]);
            }
        }
        if (dlgLightLabel != null) dlgLightLabel.setText(t("动态光影", "Dynamic lighting"));
        if (dlgLightSwitch != null) {
            dlgLightSwitch.setCheckedSilently(host.lighting());
            dlgLightSwitch.setContentDescription(t("动态光影", "Dynamic lighting"));
        }
        if (dlgGlowLabel != null) dlgGlowLabel.setText(t("发光强度", "Glow intensity"));
        if (dlgGlowValue != null) dlgGlowValue.setText(glowText(host.glow()));
        if (dlgGlowBar != null) {
            int p = glowProgress(host.glow());
            if (dlgGlowBar.getProgress() != p) dlgGlowBar.setProgress(p);
        }
        if (dlgTrailLabel != null) dlgTrailLabel.setText(t("挡板滑动残影", "Paddle afterimage"));
        if (dlgTrailSwitch != null) {
            dlgTrailSwitch.setCheckedSilently(host.paddleTrail());
            dlgTrailSwitch.setContentDescription(t("挡板滑动残影", "Paddle afterimage"));
        }
        if (dlgShowFpsLabel != null) dlgShowFpsLabel.setText(t("显示帧率", "Show FPS"));
        if (dlgShowFpsSwitch != null) {
            dlgShowFpsSwitch.setCheckedSilently(host.showFps());
            dlgShowFpsSwitch.setContentDescription(t("显示帧率", "Show FPS"));
        }
        if (dlgFpsLimitLabel != null) dlgFpsLimitLabel.setText(t("帧率上限", "Frame rate limit"));
        if (dlgFpsLimitPills != null) {
            for (int i = 0; i < dlgFpsLimitPills.length; i++) {
                dlgFpsLimitPills[i].setText(fpsLimitLabel(i));
                Md3.styleChip(dlgFpsLimitPills[i], host.fpsLimit() == FPS_LIMITS[i], 10.5f);
            }
        }
        if (dlgSpecLabel != null) dlgSpecLabel.setText(t("反光强度", "Specular intensity"));
        if (dlgSpecValue != null) dlgSpecValue.setText(specText(host.specular()));
        if (dlgSpecBar != null) {
            int p = specProgress(host.specular());
            if (dlgSpecBar.getProgress() != p) dlgSpecBar.setProgress(p);
        }
        if (dlgUiInterpLabel != null) dlgUiInterpLabel.setText(t("界面插帧", "UI interpolation"));
        if (dlgUiInterpSwitch != null) {
            dlgUiInterpSwitch.setCheckedSilently(host.uiInterp());
            dlgUiInterpSwitch.setContentDescription(t("界面插帧", "UI interpolation"));
        }
        if (dlgFrameInterpLabel != null) dlgFrameInterpLabel.setText(t("插帧", "Frame interpolation"));
        if (dlgFrameInterpSwitch != null) {
            dlgFrameInterpSwitch.setCheckedSilently(host.frameInterp());
            dlgFrameInterpSwitch.setContentDescription(t("插帧", "Frame interpolation"));
        }
        if (dlgMeshFloorLabel != null) dlgMeshFloorLabel.setText(t("三角网格地面", "Triangle mesh floor"));
        if (dlgMeshFloorSwitch != null) {
            dlgMeshFloorSwitch.setCheckedSilently(host.meshFloor());
            dlgMeshFloorSwitch.setContentDescription(t("三角网格地面", "Triangle mesh floor"));
        }
        if (dlgCcdLabel != null) dlgCcdLabel.setText(t("连续碰撞检测", "Continuous collision"));
        if (dlgCcdSwitch != null) {
            dlgCcdSwitch.setCheckedSilently(host.ballCcd());
            dlgCcdSwitch.setContentDescription(t("连续碰撞检测", "Continuous collision"));
        }
        if (dlgParallelLabel != null) dlgParallelLabel.setText(t("岛屿并行求解", "Island parallel solver"));
        if (dlgParallelSwitch != null) {
            dlgParallelSwitch.setCheckedSilently(host.parallelSolve());
            dlgParallelSwitch.setContentDescription(t("岛屿并行求解", "Island parallel solver"));
        }
        if (dlgAimLabel != null) dlgAimLabel.setText(t("瞄准辅助线", "Aim guide"));
        if (dlgAimSwitch != null) {
            dlgAimSwitch.setCheckedSilently(host.aimGuide());
            dlgAimSwitch.setContentDescription(t("瞄准辅助线", "Aim guide"));
        }
        if (dlgDebugLabel != null) dlgDebugLabel.setText(t("物理调视线框", "Physics debug wireframe"));
        if (dlgDebugSwitch != null) {
            dlgDebugSwitch.setCheckedSilently(host.debugDraw());
            dlgDebugSwitch.setContentDescription(t("物理调视线框", "Physics debug wireframe"));
        }
        if (dlgAaLabel != null) dlgAaLabel.setText(t("抗锯齿", "Anti-aliasing"));
        if (dlgAaSwitch != null) {
            dlgAaSwitch.setCheckedSilently(host.antialias());
            dlgAaSwitch.setContentDescription(t("抗锯齿", "Anti-aliasing"));
        }
        if (dlgAaStrengthLabel != null) dlgAaStrengthLabel.setText(t("抗锯齿强度", "AA strength"));
        if (dlgAaValue != null) dlgAaValue.setText(aaText(host.aaSamples()));
        if (dlgAaBar != null) {
            int p = aaProgress(host.aaSamples());
            if (dlgAaBar.getProgress() != p) dlgAaBar.setProgress(p);
        }
        if (dlgQualityLabel != null) dlgQualityLabel.setText(t("渲染清晰度", "Render quality"));
        if (dlgQualityPills != null) {
            for (int i = 0; i < dlgQualityPills.length; i++) {
                dlgQualityPills[i].setText(qualityLabel(i));
                Md3.styleChip(dlgQualityPills[i], host.renderQuality() == i, 10.5f);
            }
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
        if (dlgPopupFontLabel != null) dlgPopupFontLabel.setText(t("字体", "Font"));
        if (dlgPopupStrokeLabel != null) dlgPopupStrokeLabel.setText(t("描边粗细", "Stroke width"));
        if (dlgPopupColorLabel != null) dlgPopupColorLabel.setText(t("描边颜色", "Stroke color"));
        if (dlgPopupStrokeVal != null) dlgPopupStrokeVal.setText(String.format(Locale.US, "%.1f", host.popupStrokeWidth()));
        if (dlgPopupFontPills != null) {
            for (int i = 0; i < dlgPopupFontPills.length; i++) {
                dlgPopupFontPills[i].setText(fontName(i));
                Md3.styleChip(dlgPopupFontPills[i], host.popupFont() == i, 11.5f);
            }
        }
        if (dlgPopupColorPills != null) {
            for (int i = 0; i < dlgPopupColorPills.length; i++) {
                dlgPopupColorPills[i].setText(colorName(i));
                Md3.styleChip(dlgPopupColorPills[i], host.popupStrokeColor() == STROKE_COLORS[i], 9.5f);
            }
        }
        if (dlgImportMods != null) dlgImportMods.setText(t("导入模组 (.zip)", "Import mod (.zip)"));
        if (dlgModsFoldAll != null) dlgModsFoldAll.setText(t("全部展开", "Expand all"));
        if (dlgModsReload != null) dlgModsReload.setText(t("重载", "Reload"));
        if (dlgLangLabel != null) dlgLangLabel.setText(t("语言", "Language"));
        if (dlgRendererLabel != null) dlgRendererLabel.setText(t("渲染器", "Renderer"));
        if (dlgSensLabel != null) dlgSensLabel.setText(t("灵敏度", "Sensitivity"));
        if (dlgSensHint != null) dlgSensHint.setText(t("同时缩放触摸范围与挡板速度", "Scales touch range and paddle speed"));
        if (dlgPaddleColorLabel != null) dlgPaddleColorLabel.setText(t("挡板颜色", "Paddle color"));
        if (dlgPaddleColorPills != null) {
            for (int i = 0; i < dlgPaddleColorPills.length; i++) {
                stylePaddlePill(dlgPaddleColorPills[i], i);
            }
        }
        if (dlgBallAppearLabel != null) dlgBallAppearLabel.setText(t("球体外观", "Ball appearance"));
        if (dlgBallShapeLabel != null) dlgBallShapeLabel.setText(t("形状", "Shape"));
        if (dlgBallShapePills != null) {
            for (int i = 0; i < dlgBallShapePills.length; i++) {
                styleBallShapePill(dlgBallShapePills[i], i);
            }
        }
        if (dlgBallColorLabel != null) dlgBallColorLabel.setText(t("颜色", "Color"));
        if (dlgBallColorPills != null) {
            for (int i = 0; i < dlgBallColorPills.length; i++) {
                styleBallColorPill(dlgBallColorPills[i], i);
            }
        }
        if (dlgBallSizeLabel != null) dlgBallSizeLabel.setText(t("大小", "Size"));
        if (dlgBallSizeValue != null) dlgBallSizeValue.setText(String.format(Locale.US, "%.2f", host.ballRadius()));
        if (dlgBallSizeBar != null) {
            int p = ballSizeProgress(host.ballRadius());
            if (dlgBallSizeBar.getProgress() != p) dlgBallSizeBar.setProgress(p);
        }
        if (dlgPaddleLenLabel != null) dlgPaddleLenLabel.setText(t("滑块长度", "Paddle length"));
        if (dlgPaddleLenValue != null) dlgPaddleLenValue.setText(paddleLenText(host.paddleHalfX()));
        if (dlgPaddleLenBar != null) {
            int p = paddleLenProgress(host.paddleHalfX());
            if (dlgPaddleLenBar.getProgress() != p) dlgPaddleLenBar.setProgress(p);
        }
        if (dlgLow != null) dlgLow.setText(t("低", "Low"));
        if (dlgHigh != null) dlgHigh.setText(t("高", "High"));
        if (dlgAboutStatus != null) dlgAboutStatus.setText(host.updateStatusText());
        if (dlgAboutCheckBtn != null) dlgAboutCheckBtn.setText(t("检测新版本", "Check for updates"));
        if (dlgAboutSubtitle != null) dlgAboutSubtitle.setText(t("霜砖 · 3D 打砖块", "Frost brick · 3D breakout"));
        if (dlgAboutMsg != null) dlgAboutMsg.setText(host.aboutText());
        if (dlgCloseBtn != null) dlgCloseBtn.setText(t("关闭", "Close"));
        if (dlgBtnZh != null) {
            dlgBtnZh.setText("中文");
            Md3.styleChip(dlgBtnZh, host.langSetting() == 0, 11f);
        }
        if (dlgBtnEn != null) {
            dlgBtnEn.setText("English");
            Md3.styleChip(dlgBtnEn, host.langSetting() == 1, 11f);
        }
        if (dlgBtnSys != null) {
            dlgBtnSys.setText(t("跟随系统", "System"));
            Md3.styleChip(dlgBtnSys, host.langSetting() == 2, 11f);
        }
        if (dlgBtnGl != null) {
            dlgBtnGl.setText("OpenGL");
            Md3.styleChip(dlgBtnGl, host.rendererMode() == 0, 11f);
        }
        if (dlgBtnVk != null) {
            dlgBtnVk.setText("Vulkan");
            Md3.styleChip(dlgBtnVk, host.rendererMode() == 1, 11f);
        }
        rebuildModsUi();
    }

    // ------------------------------------------------------------------ 模组设置分区

    public void rebuildModsUi() {
        if (modsHost == null || host.mods() == null) return;
        final ModRuntime rt = host.mods();
        modsHost.removeAllViews();
        List<ModRuntime.Mod> list = rt.mods();
        TextView summary = Md3.label(ctx,
                t("模组 API v" + rt.apiVersion() + " · " + list.size() + " 个模组 · 加载 " + rt.lastLoadMs() + " ms",
                        "Mod API v" + rt.apiVersion() + " · " + list.size() + " mods · loaded in " + rt.lastLoadMs() + " ms"),
                11.5f, Md3.ON_SURFACE_VARIANT, false);
        summary.setPadding(0, dp(2), 0, dp(4));
        modsHost.addView(summary);
        if (list.isEmpty()) {
            TextView empty = Md3.label(ctx,
                    t("暂无模组。将模组目录放入 files/rime/mods/ 后点击「重载」或导入 .zip 包。",
                            "No mods yet. Place a mod folder under files/rime/mods/ and tap Reload, or import a .zip package."),
                    12.5f, Md3.ON_SURFACE_VARIANT, false);
            empty.setLineSpacing(dp(3), 1.0f);
            modsHost.addView(empty);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            modsHost.addView(buildModBlock(list.get(i)), Md3.cardLp(ctx, 8));
        }
        updateFoldAllLabel();
    }

    private void updateFoldAllLabel() {
        ModRuntime rt = host.mods();
        if (dlgModsFoldAll == null || rt == null) return;
        boolean anyExpanded = false;
        for (ModRuntime.Mod m : rt.mods()) if (!m.folded) { anyExpanded = true; break; }
        dlgModsFoldAll.setText(anyExpanded ? t("全部收起", "Collapse all") : t("全部展开", "Expand all"));
    }

    private LinearLayout buildModBlock(final ModRuntime.Mod m) {
        final ModRuntime rt = host.mods();
        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setBackground(Md3.rounded(ctx, Md3.SURFACE_CONTAINER_HIGH, Md3.RADIUS_PREVIEW));
        block.setPadding(dp(12), dp(10), dp(12), dp(10));

        final boolean[] folded = {rt.isFolded(m.id)};
        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        final TextView chevron = Md3.label(ctx, folded[0] ? "▸" : "▾", 14f, Md3.PRIMARY, true);
        chevron.setPadding(dp(0), dp(4), dp(8), dp(4));
        head.addView(chevron, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        String name = m.failed ? m.id : m.manifest.displayName(host.lang());
        TextView title = Md3.label(ctx, name, 13.5f, m.failed ? Md3.ERROR : Md3.ON_SURFACE, true);
        title.setSingleLine(true);
        texts.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        String sub = m.manifest.version
                + (m.manifest.author.isEmpty() ? "" : " · " + m.manifest.author)
                + (m.manifest.category.isEmpty() ? "" : " · " + m.manifest.category)
                + (m.builtin ? t(" · 内置", " · built-in") : "")
                + (m.assets.isEmpty() ? "" : " · " + m.assets.size() + t(" 资源", " assets"));
        TextView subView = Md3.label(ctx, sub, 11f, Md3.ON_SURFACE_VARIANT, false);
        subView.setSingleLine(true);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(2);
        texts.addView(subView, subLp);
        head.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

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

        final LinearLayout details = new LinearLayout(ctx);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setVisibility(folded[0] ? View.GONE : View.VISIBLE);
        block.addView(details, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        View.OnClickListener foldClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                folded[0] = !folded[0];
                rt.setFolded(m.id, folded[0]);
                chevron.setText(folded[0] ? "▸" : "▾");
                details.setVisibility(folded[0] ? View.GONE : View.VISIBLE);
                updateFoldAllLabel();
            }
        };
        chevron.setOnClickListener(foldClick);
        texts.setOnClickListener(foldClick);
        title.setOnClickListener(foldClick);
        subView.setOnClickListener(foldClick);

        String desc = m.manifest.displayDescription(host.lang());
        if (!desc.isEmpty()) {
            TextView dv = Md3.label(ctx, desc, 12f, Md3.ON_SURFACE_VARIANT, false);
            dv.setLineSpacing(dp(3), 1.0f);
            dv.setPadding(0, dp(8), 0, 0);
            details.addView(dv);
        }
        if (m.failed) {
            TextView err = Md3.label(ctx, t("加载失败: ", "Failed: ") + m.error, 12f, Md3.ERROR, false);
            err.setLineSpacing(dp(2), 1.0f);
            err.setPadding(0, dp(6), 0, 0);
            details.addView(err);
        }
        if (m.warnings.length() > 0) {
            TextView warn = Md3.label(ctx, t("警告: ", "Warning: ") + m.warnings, 11.5f, Md3.TERTIARY, false);
            warn.setLineSpacing(dp(2), 1.0f);
            warn.setPadding(0, dp(6), 0, 0);
            details.addView(warn);
        }
        TextView meta = Md3.label(ctx,
                t("清单 " + m.manifestFile + " · API v" + m.manifest.apiVersion + " · " + m.loadStage + " " + m.loadMs + "ms",
                        "manifest " + m.manifestFile + " · API v" + m.manifest.apiVersion + " · " + m.loadStage + " " + m.loadMs + "ms"),
                10.5f, Md3.ON_SURFACE_VARIANT, false);
        meta.setPadding(0, dp(5), 0, 0);
        details.addView(meta);

        List<ModRuntime.SettingItem> items = rt.settingsFor(m.id);
        if (!items.isEmpty()) {
            List<String> groups = new ArrayList<>();
            for (ModRuntime.SettingItem it : items) {
                String g = it.group == null ? "" : it.group.trim();
                if (!groups.contains(g)) groups.add(g);
            }
            for (int gi = 0; gi < groups.size(); gi++) {
                String g = groups.get(gi);
                if (!g.isEmpty()) {
                    TextView sec = Md3.label(ctx, g, 11.5f, Md3.ON_SURFACE_VARIANT, true);
                    sec.setPadding(0, dp(10), 0, 0);
                    details.addView(sec);
                }
                for (ModRuntime.SettingItem it : items) {
                    String ig = it.group == null ? "" : it.group.trim();
                    if (!ig.equals(g)) continue;
                    View row = buildSettingRow(m, it);
                    if (row != null) {
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        rlp.topMargin = dp(6);
                        details.addView(row, rlp);
                    }
                }
            }
        }
        if (!m.builtin && !m.dir.isEmpty()) {
            TextView un = Md3.button(ctx, t("卸载模组", "Uninstall mod"), Md3.BUTTON_TONAL, 11.5f);
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            ulp.topMargin = dp(10);
            un.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.uninstallMod(m.id);
                    rebuildModsUi();
                }
            });
            details.addView(un, ulp);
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
        TextView name = Md3.label(ctx, label, 12.5f, Md3.ON_SURFACE, false);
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
            final List<String> values = it.optionValues;
            final List<String> labels = host.lang() == 1 && it.optionLabelsEn.size() == values.size()
                    ? it.optionLabelsEn : it.optionLabels;
            final TextView[] pills = new TextView[values.size()];
            for (int k = 0; k < values.size(); k++) {
                final int idx = k;
                String txt = k < labels.size() ? labels.get(k) : values.get(k);
                boolean sel = ModRuntime.str(cur, "").equals(values.get(k));
                pills[k] = Md3.chip(ctx, txt, sel, 11f);
                pills[k].setPadding(dp(8), dp(6), dp(8), dp(6));
                pills[k].setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        rt.setSetting(m.id, it.key, values.get(idx));
                        for (int q = 0; q < pills.length; q++) Md3.styleChip(pills[q], q == idx, 11f);
                    }
                });
            }
            LinearLayout wrap = wrapChips(pills);
            row.addView(wrap, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f));
            return row;
        }
        if ("text".equals(it.type)) {
            final EditText ed = new EditText(ctx);
            ed.setText(ModRuntime.str(cur, ""));
            ed.setTextSize(12.5f);
            ed.setTextColor(Md3.ON_SURFACE);
            ed.setHintTextColor(Md3.ON_SURFACE_VARIANT);
            ed.setSingleLine(true);
            ed.setBackground(Md3.editTextBg(ctx));
            ed.setPadding(dp(10), dp(8), dp(10), dp(8));
            ed.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    rt.setSetting(m.id, it.key, ed.getText().toString());
                    return true;
                }
            });
            row.addView(ed, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            return row;
        }
        double val = ModRuntime.dbl(cur, it.def);
        double lo = Math.min(it.min, it.max);
        final double range = Math.abs(it.max - it.min);
        final double minV = lo;
        int steps = 100;
        SeekBar bar = Md3.slider(ctx, steps,
                range <= 0.0 ? 0 : (int) Math.round((val - minV) / range * steps));
        final TextView valView = Md3.label(ctx, formatSlider(it, val), 12f, Md3.PRIMARY, true);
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
        row.addView(box, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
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

    /** 模组选项 chip 自动换行并等分，避免横向滚动导致裁切。 */
    private LinearLayout wrapChips(TextView[] chips) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout line = null;
        int count = 0;
        double width = 0.0;
        for (TextView chip : chips) {
            double w = estimateChipDp(chip.getText().toString());
            if (line == null || count >= 3 || width + w > 168.0) {
                line = new LinearLayout(ctx);
                line.setOrientation(LinearLayout.HORIZONTAL);
                line.setGravity(Gravity.END);
                root.addView(line, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                count = 0;
                width = 0.0;
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (count > 0) lp.leftMargin = dp(4);
            line.addView(chip, lp);
            count++;
            width += w + 4.0;
        }
        return root;
    }

    private static double estimateChipDp(String s) {
        double w = 16.0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            w += (c > 0x2E80) ? 11.5 : 6.5;
        }
        return w;
    }
}
