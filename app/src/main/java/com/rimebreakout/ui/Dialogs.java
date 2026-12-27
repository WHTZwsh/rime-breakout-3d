package com.rimebreakout.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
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
    }

    private final Context ctx;
    private final Host host;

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
        box.setBackground(Md3.rounded(ctx, Md3.SURFACE_CONTAINER_LOW, 28, Md3.OUTLINE, 1));
        box.setPadding(dp(24), dp(20), dp(24), dp(20));
        return box;
    }

    public Dialog showAbout() {
        final Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = shell();
        box.addView(Md3.label(ctx, t("关于", "About"), 20f, Md3.ON_SURFACE, true));
        TextView msg = Md3.label(ctx, host.aboutText(), 14.5f, Md3.ON_SURFACE_VARIANT, false);
        msg.setLineSpacing(dp(5), 1.0f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(14);
        box.addView(msg, mlp);

        TextView checkBtn = Md3.button(ctx, t("检测新版本", "Check for updates"), Md3.BUTTON_TONAL, 14f);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(16);
        box.addView(checkBtn, ulp);
        checkBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.checkForUpdates(true);
            }
        });

        LinearLayout bottom = new LinearLayout(ctx);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        TextView close = Md3.button(ctx, t("关闭", "Close"), Md3.BUTTON_FILLED, 14f);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.rightMargin = dp(10);
        bottom.addView(close, clp);

        Bitmap ghBitmap = null;
        try {
            InputStream is = ctx.getAssets().open("github_icon.png");
            ghBitmap = BitmapFactory.decodeStream(is);
            is.close();
        } catch (Exception e) {
            ghBitmap = null;
        }
        ImageView ghBtn = new ImageView(ctx);
        ghBtn.setBackground(Md3.rounded(ctx, Md3.SURFACE_CONTAINER_HIGH, 20, Md3.OUTLINE, 1));
        ghBtn.setPadding(dp(11), dp(11), dp(11), dp(11));
        ghBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (ghBitmap != null) {
            ghBtn.setImageBitmap(ghBitmap);
            ghBtn.setColorFilter(Md3.ON_SURFACE);
        } else {
            ghBtn.setImageResource(android.R.drawable.ic_menu_share);
            ghBtn.setColorFilter(Md3.ON_SURFACE);
        }
        ghBtn.setClickable(true);
        ghBtn.setFocusable(true);
        Md3.applyRipple(ghBtn);
        ghBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.openUrl(host.githubUrl());
            }
        });
        bottom.addView(ghBtn, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(12);
        box.addView(bottom, blp);

        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.setContentView(box);
        dialog.setCanceledOnTouchOutside(true);
        host.onDialogOpened(dialog);
        dialog.show();
        applyDialogWindow(dialog, 500, 0.78f);
        return dialog;
    }

    public Dialog showUpdate(final UpdateChecker.Result result) {
        final boolean hasUpdate = result.ok && result.hasUpdate;
        final Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = shell();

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
        box.addView(Md3.label(ctx, titleText, 20f, Md3.ON_SURFACE, true));
        TextView msg = Md3.label(ctx, msgText, 14.5f, Md3.ON_SURFACE_VARIANT, false);
        msg.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(14);
        box.addView(msg, mlp);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        if (hasUpdate) {
            TextView later = Md3.button(ctx, t("稍后", "Later"), Md3.BUTTON_OUTLINED, 14f);
            TextView update = Md3.button(ctx, t("前往更新", "Update"), Md3.BUTTON_FILLED, 14f);
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp1.rightMargin = dp(8);
            row.addView(later, lp1);
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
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
            TextView ok = Md3.button(ctx, t("确定", "OK"), Md3.BUTTON_FILLED, 14f);
            row.addView(ok, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            ok.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(20);
        box.addView(row, rlp);
        dialog.setContentView(box);
        dialog.setCanceledOnTouchOutside(true);
        host.onDialogOpened(dialog);
        dialog.show();
        applyDialogWindow(dialog, 480, 0.74f);
        return dialog;
    }

    private void applyDialogWindow(Dialog dialog, int maxDp, float fraction) {
        Window w = dialog.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = 0.6f;
        lp.gravity = Gravity.CENTER;
        w.setAttributes(lp);
        int screen = ctx.getResources().getDisplayMetrics().widthPixels;
        w.setLayout(Math.min(dp(maxDp), (int) (screen * fraction)), WindowManager.LayoutParams.WRAP_CONTENT);
    }
}
