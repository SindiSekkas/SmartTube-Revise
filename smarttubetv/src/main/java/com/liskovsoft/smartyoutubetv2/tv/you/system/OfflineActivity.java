package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.TextView;

import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.OfflineView;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.vineyard.NetworkUtil;
import com.liskovsoft.smartyoutubetv2.tv.you.onboarding.StyledText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;

import java.net.InetAddress;

import io.reactivex.disposables.Disposable;

/**
 * Offline.dc.html. Shown when the app starts without a network or the feed can't reach YouTube.
 * Checks again on a countdown or on "Retry now", then closes and reloads the feed.
 */
public class OfflineActivity extends MotherActivity implements OfflineView {
    private static final int RETRY_INTERVAL_S = 10;
    /** The host the feed failed to resolve: once it resolves, the feed can load. */
    private static final String PROBE_HOST = "www.youtube.com";

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mTick = this::tick;
    private TextView mStatus;
    private Disposable mProbe;
    private int mSecondsLeft;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.you_system_offline);

        mStatus = findViewById(R.id.you_system_status);
        ((TextView) findViewById(R.id.you_system_wordmark)).setText(TopBarView.wordmark(this));
        ((TextView) findViewById(R.id.you_system_check_network)).setText(StyledText.format(this,
                R.string.you_system_offline_check_network, getString(R.string.you_system_offline_check_network_path),
                YouFonts.BODY, R.color.you_text_secondary));

        findViewById(R.id.you_system_retry).setOnClickListener(v -> check());
        findViewById(R.id.you_system_network_settings).setOnClickListener(v -> openNetworkSettings());
        findViewById(R.id.you_system_retry).requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startCountdown();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacks(mTick);
        RxHelper.disposeActions(mProbe);
    }

    private void startCountdown() {
        mSecondsLeft = RETRY_INTERVAL_S;
        tick();
    }

    private void tick() {
        if (mSecondsLeft == 0) {
            check();
            return;
        }

        mStatus.setText(StyledText.format(this, R.string.you_system_offline_next_attempt,
                getString(R.string.you_system_offline_seconds, mSecondsLeft), YouFonts.MONO, R.color.you_text));
        mSecondsLeft--;
        mHandler.postDelayed(mTick, 1_000);
    }

    private void check() {
        mHandler.removeCallbacks(mTick);
        RxHelper.disposeActions(mProbe);

        if (!NetworkUtil.isNetworkConnected(this)) {
            startCountdown();
            return;
        }

        mStatus.setText(R.string.you_system_offline_checking);
        mProbe = RxHelper.execute(RxHelper.fromCallable(() -> InetAddress.getByName(PROBE_HOST)),
                address -> onOnline(),
                error -> startCountdown());
    }

    private void onOnline() {
        finish();
        BrowsePresenter.instance(this).refresh(false);
    }

    /** Wi-Fi settings where the TV has them, otherwise the main settings screen. */
    private void openNetworkSettings() {
        for (String action : new String[] {Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_SETTINGS}) {
            try {
                startActivity(new Intent(action));
                return;
            } catch (ActivityNotFoundException | SecurityException e) {
                // Try the next one
            }
        }
    }
}
