package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.annotation.TargetApi;
import android.os.Build;
import android.os.Bundle;
import android.text.format.Formatter;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.sharedutils.helpers.AppInfoHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AppUpdatePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppUpdateView;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.List;

/**
 * Update.dc.html: the offer of a new version over the dimmed screen, for {@link AppUpdatePresenter}.
 */
public class UpdateActivity extends MotherActivity implements AppUpdateView {
    /** The card has room for this many lines of the changelog. */
    private static final int MAX_CHANGES = 6;

    private AppUpdatePresenter mPresenter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.you_system_update);

        YouMotion.fadeIn(findViewById(R.id.you_system_update));

        mPresenter = AppUpdatePresenter.instance(this);
        findViewById(R.id.you_system_update_install).setOnClickListener(v -> mPresenter.installUpdate());
        findViewById(R.id.you_system_update_later).setOnClickListener(v -> finish());
        findViewById(R.id.you_system_update_skip).setOnClickListener(v -> mPresenter.skipVersion());
        findViewById(R.id.you_system_update_install).requestFocus();
        findViewById(R.id.you_system_update_permission).setVisibility(needsInstallPermission() ? View.VISIBLE : View.GONE);

        mPresenter.setView(this);
        mPresenter.onViewInitialized();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mPresenter.onViewDestroyed();
    }

    /** It faded in (YouMotion.fadeIn) and fades out the same way: the window has no animation of its own. */
    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, R.anim.you_dialog_exit);
    }

    /** The window stays translucent, as the manifest theme makes it. */
    @Override
    protected void initTheme() {
    }

    @Override
    public void showUpdate(String versionName, List<String> changelog, long sizeBytes, String source) {
        ((TextView) findViewById(R.id.you_system_update_title)).setText(getString(R.string.you_system_update_title, versionName));

        StringBuilder meta = new StringBuilder(AppInfoHelpers.getAppVersionName(this))
                .append(" → ").append(versionName)
                .append(" · ").append(Formatter.formatShortFileSize(this, sizeBytes));
        if (source != null) {
            meta.append(" · ").append(source.endsWith("github.com") ? "GitHub" : source);
        }
        ((TextView) findViewById(R.id.you_system_update_meta)).setText(meta);

        LinearLayout changes = findViewById(R.id.you_system_update_changes);
        changes.removeAllViews();
        for (int i = 0; changelog != null && i < Math.min(changelog.size(), MAX_CHANGES); i++) {
            changes.addView(createChange(changelog.get(i), i == 0));
        }
    }

    @Override
    public void close() {
        finish();
    }

    private View createChange(String change, boolean first) {
        YouText text = new YouText(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = YouViews.dp(this, first ? 7 : 6);
        text.setLayoutParams(lp);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setText(change);
        text.setTextColor(ContextCompat.getColor(this, R.color.you_text_soft));
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        text.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.you_dot_accent, 0, 0, 0);
        text.setCompoundDrawablePadding(YouViews.dp(this, 8));
        return text;
    }

    /** Android 8+ asks once for the right to install from this app. */
    private boolean needsInstallPermission() {
        return Build.VERSION.SDK_INT >= 26 && !canRequestPackageInstalls();
    }

    @TargetApi(26)
    private boolean canRequestPackageInstalls() {
        return getPackageManager().canRequestPackageInstalls();
    }
}
