package com.rimebreakout.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.rimebreakout.UpdateChecker;

import java.io.InputStream;

/** MD3 风格「关于」与「检查更新」对话框。 */
public final class Dialogs {
    public interface Host extends HudLayer.Host {
        String aboutText();
        String currentVersion();
        String githubUrl();
        String releasesUrl();
        void checkForUpdates(boolean manual);
        void openUrl(String url);
        void onDialogOpened(Dialog dialog);
        default String updateStatusText() { return ""; }
    }

    private final Context ctx;
    private final Host host;
    private TextView aboutStatusView;

    public Dialogs(Context ctx, Host host) {
        this.ctx = ctx;
        this.host = host;
    }

    private String t(String zh, String en) {
        return host.t(zh, en);
    }

    private int dp(int v) {
        return Md3.dp(ctx, v);
    }

    private LinearLayout shell() {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Md3.shellBackground(ctx));
        int sh = Md3.dialogShadowPadPx(ctx);
        if (sh > 0) box.setPadding(0, 0, sh, sh);
        return box;
    }

    private Md3.MaxHeightScrollView boundedScroll(View child) {
        Md3.MaxHeightScrollView scroll = new Md3.MaxHeightScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(true);
        int screenH = ctx.getResources().getDisplayMetrics().heightPixels;
        // 只限制正文滚动区的最大高度（屏幕高度 62%），操作按钮放在滚动区外固定显示，绝不裁剪
        scroll.setMaxHeightPx(Math.max(dp(120), (int) (screenH * 0.62f)));
        scroll.addView(child, new android.widget.ScrollView.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    public void refreshAboutStatus() {
        if (aboutStatusView != null) aboutStatusView.setText(host.updateStatusText());
    }

    public Dialog showAbout() {
        final Dialog dialog = new Dialog(ctx, Md3.dialogTheme(ctx));
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = shell();

        // 顶部固定行：「关于」标题在左，实心主色「检测新版本」按钮在右，一打开就能直接看到
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(24), dp(20), dp(24), dp(8));
        TextView title = Md3.label(ctx, t("关于", "About"), Md3.DIALOG_TITLE_SP, Md3.ON_SURFACE, true);
        if (Md3.STYLE == Theme.STYLE_COMIC) title.setTypeface(Md3.display(ctx));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(title, tlp);
        TextView checkBtn = Md3.button(ctx, t("检测新版本", "Check for updates"), Md3.BUTTON_FILLED, 14f);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = dp(12);
        header.addView(checkBtn, ulp);
        box.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        checkBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.checkForUpdates(true);
            }
        });

        aboutStatusView = Md3.label(ctx, host.updateStatusText(), 12.5f, Md3.ON_SURFACE_VARIANT, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = dp(24);
        slp.rightMargin = dp(24);
        slp.bottomMargin = dp(6);
        box.addView(aboutStatusView, slp);
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface d) {
                aboutStatusView = null;
            }
        });

        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(8), dp(24), dp(8));

        TextView verView = Md3.label(ctx, t("当前版本：v", "Current version: v") + host.currentVersion(), 13.5f, Md3.PRIMARY, true);
        content.addView(verView);
        TextView msg = Md3.label(ctx, host.aboutText(), 14.5f, Md3.ON_SURFACE_VARIANT, false);
        msg.setLineSpacing(dp(5), 1.0f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(12);
        content.addView(msg, mlp);

        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        Md3.MaxHeightScrollView scroll = boundedScroll(content);
        box.addView(scroll, scrollLp);

        LinearLayout bottom = new LinearLayout(ctx);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(dp(24), dp(12), dp(24), dp(20));

        Bitmap ghBitmap = null;
        try {
            InputStream is = ctx.getAssets().open("github_icon.png");
            ghBitmap = BitmapFactory.decodeStream(is);
            is.close();
        } catch (Exception e) {
            ghBitmap = null;
        }
        ImageView ghBtn = new ImageView(ctx);
        ghBtn.setPadding(dp(10), dp(10), dp(10), dp(10));
        ghBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Md3.applyRoundedRipple(ghBtn, Md3.SURFACE_CONTAINER_HIGHEST, 0, 0, 20);
        if (ghBitmap != null) {
            ghBtn.setImageBitmap(ghBitmap);
            ghBtn.setColorFilter(Md3.ON_SURFACE);
        } else {
            ghBtn.setImageResource(android.R.drawable.ic_menu_share);
            ghBtn.setColorFilter(Md3.ON_SURFACE);
        }
        ghBtn.setClickable(true);
        ghBtn.setFocusable(true);
        ghBtn.setContentDescription("GitHub");
        ghBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.openUrl(host.githubUrl());
            }
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(44), dp(44));
        glp.rightMargin = dp(12);
        bottom.addView(ghBtn, glp);

        TextView close = Md3.button(ctx, t("关闭", "Close"), Md3.BUTTON_TEXT, 14f);
        View bottomSpacer = new View(ctx);
        bottom.addView(bottomSpacer, new LinearLayout.LayoutParams(0, 1, 1f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bottom.addView(close, clp);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        box.addView(bottom, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        host.onDialogOpened(dialog);
        Md3.finishDialog(ctx, dialog, box, 520, 0.86f);
        return dialog;
    }

    public Dialog showUpdate(final UpdateChecker.Result result) {
        final boolean hasUpdate = result.ok && result.hasUpdate;
        final Dialog dialog = new Dialog(ctx, Md3.dialogTheme(ctx));
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = shell();

        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(20), dp(24), dp(8));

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
        TextView dlgHead = Md3.label(ctx, titleText, Md3.DIALOG_TITLE_SP, Md3.ON_SURFACE, true);
        if (Md3.STYLE == Theme.STYLE_COMIC) dlgHead.setTypeface(Md3.display(ctx));
        content.addView(dlgHead);
        TextView msg = Md3.label(ctx, msgText, 14.5f, Md3.ON_SURFACE_VARIANT, false);
        msg.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(14);
        content.addView(msg, mlp);

        Md3.MaxHeightScrollView scroll = boundedScroll(content);
        box.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        row.setPadding(dp(24), dp(12), dp(24), dp(20));
        View rowSpacer = new View(ctx);
        row.addView(rowSpacer, new LinearLayout.LayoutParams(0, 1, 1f));
        if (hasUpdate) {
            TextView later = Md3.button(ctx, t("稍后", "Later"), Md3.BUTTON_TEXT, 14f);
            TextView update = Md3.button(ctx, t("前往更新", "Update"), Md3.BUTTON_FILLED, 14f);
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp1.rightMargin = dp(8);
            row.addView(later, lp1);
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp2.leftMargin = dp(8);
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
                    if (target == null || !target.startsWith("http")) target = host.releasesUrl();
                    host.openUrl(target);
                }
            });
        } else {
            TextView ok = Md3.button(ctx, t("确定", "OK"), Md3.BUTTON_TEXT, 14f);
            row.addView(ok, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            ok.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        }
        box.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        host.onDialogOpened(dialog);
        Md3.finishDialog(ctx, dialog, box, 480, 0.86f);
        return dialog;
    }
}
