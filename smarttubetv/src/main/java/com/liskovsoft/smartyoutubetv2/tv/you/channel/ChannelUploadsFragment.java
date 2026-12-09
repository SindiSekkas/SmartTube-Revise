package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;

import java.util.ArrayList;
import java.util.List;

/**
 * Playlist or uploads screen. ChannelUploadsPresenter opens both: a playlist gets the page of
 * Playlist.dc.html ({@link PlaylistPage}), the uploads of a channel the channel page without tabs
 * ({@link ChannelPage}).
 */
public class ChannelUploadsFragment extends Fragment implements ChannelUploadsView {
    private final List<VideoGroup> mPendingUpdates = new ArrayList<>();
    private ChannelUploadsPresenter mPresenter;
    private FrameLayout mContainer;
    private ChannelPage mChannelPage;
    private PlaylistPage mPlaylistPage;
    private boolean mIsFragmentCreated;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        mIsFragmentCreated = true;
        mPresenter = ChannelUploadsPresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return new FrameLayout(inflater.getContext());
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mContainer = (FrameLayout) view;

        for (VideoGroup group : mPendingUpdates) {
            update(group);
        }
        mPendingUpdates.clear();

        mPresenter.onViewInitialized();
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
        if (mChannelPage != null) {
            mChannelPage.release();
        }
        mPresenter.onViewDestroyed();
    }

    public void onFinish() {
        mPresenter.onFinish();
    }

    @Override
    public void update(VideoGroup group) {
        if (mContainer == null) {
            mPendingUpdates.add(group);
            return;
        }

        getPage().update(group);
    }

    @Override
    public void showProgressBar(boolean show) {
        // The page comes with the loading rather than with the first content, so its header and the
        // skeleton stand there while the network answers.
        ChannelUploadsView page = show && mContainer != null && mPresenter.getChannel() != null ? getPage() :
                mChannelPage != null ? mChannelPage : mPlaylistPage;
        if (page != null) {
            page.showProgressBar(show);
        }
    }

    @Override
    public void clear() {
        if (mContainer == null) {
            mPendingUpdates.clear();
            return;
        }

        // The page is picked again with the next content: the presenter sets the new item only after clearing.
        ChannelUploadsView page = mChannelPage != null ? mChannelPage : mPlaylistPage;
        if (page != null) {
            page.clear();
        }
    }

    private ChannelUploadsView getPage() {
        Video item = mPresenter.getChannel();

        if (item != null && item.hasPlaylist()) {
            if (mPlaylistPage == null) {
                showPage(R.layout.you_playlist_page);
                mPlaylistPage = new PlaylistPage(mContainer.getChildAt(0), mPresenter);
            }
            mPlaylistPage.setPlaylist(item);
            return mPlaylistPage;
        }

        if (mChannelPage == null) {
            showPage(R.layout.you_channel_page);
            mChannelPage = new ChannelPage(mContainer.getChildAt(0), mPresenter, false);
        }
        mChannelPage.setChannel(item, item != null ? item.channelId : null);
        return mChannelPage;
    }

    private void showPage(int layoutResId) {
        if (mChannelPage != null) {
            mChannelPage.release();
        }

        mChannelPage = null;
        mPlaylistPage = null;
        mContainer.removeAllViews();
        LayoutInflater.from(getContext()).inflate(layoutResId, mContainer, true);
        YouMotion.fadeIn(mContainer.getChildAt(0));
    }
}
