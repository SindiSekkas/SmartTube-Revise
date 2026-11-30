package com.liskovsoft.smartyoutubetv2.tv.ui.channel;

import android.os.Bundle;

import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.you.channel.ChannelFragment;

public class ChannelActivity extends LeanbackActivity {
    private ChannelFragment mFragment;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mFragment = (ChannelFragment) getSupportFragmentManager().findFragmentById(android.R.id.content);

        if (mFragment == null) {
            mFragment = new ChannelFragment();
            getSupportFragmentManager().beginTransaction().add(android.R.id.content, mFragment).commit();
        }
    }

    @Override
    public void finishReally() {
        super.finishReally();

        mFragment.onFinish();
    }
}
