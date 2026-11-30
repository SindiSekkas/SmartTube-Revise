package com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads;

import android.os.Bundle;

import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.you.channel.ChannelUploadsFragment;

public class ChannelUploadsActivity extends LeanbackActivity {
    private ChannelUploadsFragment mFragment;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mFragment = (ChannelUploadsFragment) getSupportFragmentManager().findFragmentById(android.R.id.content);

        if (mFragment == null) {
            mFragment = new ChannelUploadsFragment();
            getSupportFragmentManager().beginTransaction().add(android.R.id.content, mFragment).commit();
        }
    }

    @Override
    public void finishReally() {
        super.finishReally();

        mFragment.onFinish();
    }
}
