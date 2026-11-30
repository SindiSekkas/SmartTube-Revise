package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Channel screen (Channel.dc.html). Connects ChannelPresenter to the {@link ChannelPage}.
 */
public class ChannelFragment extends Fragment implements ChannelView {
    private final List<VideoGroup> mPendingUpdates = new ArrayList<>();
    private ChannelPresenter mPresenter;
    private CrashRestorer mCrashRestorer;
    private ChannelPage mPage;
    private boolean mIsFragmentCreated;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mPresenter = ChannelPresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.you_channel_page, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mPage = new ChannelPage(view, mPresenter, true);

        for (VideoGroup group : mPendingUpdates) {
            update(group);
        }
        mPendingUpdates.clear();

        mPresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restoreHeader((index, video) -> setPosition(index));
        mCrashRestorer.restorePlayback();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        mCrashRestorer.persistHeaderIndex(outState, mPage != null ? mPage.getSelectedTab() : -1);
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mPage != null) {
            mPage.release();
        }
        mPresenter.onViewDestroyed();
    }

    public void onFinish() {
        mPresenter.onFinish();
    }

    @Override
    public void update(VideoGroup group) {
        if (mPage == null) {
            mPendingUpdates.add(group);
            return;
        }

        mPage.setChannel(mPresenter.getChannel(), mPresenter.getChannelId());
        mPage.update(group);
    }

    @Override
    public void setPosition(int index) {
        if (mPage != null) {
            mPage.setPosition(index);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        if (mPage != null) {
            mPage.showProgressBar(show);
        }
    }

    @Override
    public void clear() {
        if (mPage == null) {
            mPendingUpdates.clear();
            return;
        }

        mPage.setChannel(mPresenter.getChannel(), mPresenter.getChannelId());
        mPage.clear();
    }
}
