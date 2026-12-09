package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.content.Context;
import android.graphics.PorterDuff;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.VerticalGridView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFormat;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.Random;

/**
 * Playlist page of Playlist.dc.html (you_playlist_page.xml). "Play all" starts the first video, which
 * plays on through the playlist; "Shuffle" starts a random one and turns on the player's shuffle mode,
 * the one its repeat button cycles through.
 */
public class PlaylistPage implements ChannelUploadsView {
    private final Context mContext;
    private final View mRoot;
    private final VideoGroupPresenter mPresenter;
    private final PlaylistRowPresenter mRows;
    private final CardGrid mList;
    private final ImageView mCover;
    private final View mCoverBack;
    private final View mCoverMiddle;
    private final TextView mTitle;
    private final TextView mOwner;
    private final TextView mCount;
    private final View mPlayAll;
    private final View mSkeleton;
    private Video mPlaylist;
    private VideoGroupObjectAdapter mAdapter;
    private boolean mLoading;

    public PlaylistPage(View root, VideoGroupPresenter presenter) {
        mContext = root.getContext();
        mRoot = root;
        mPresenter = presenter;
        mRows = new PlaylistRowPresenter(presenter);
        mCover = root.findViewById(R.id.you_playlist_cover);
        mCoverBack = root.findViewById(R.id.you_playlist_cover_back);
        mCoverMiddle = root.findViewById(R.id.you_playlist_cover_middle);
        mTitle = root.findViewById(R.id.you_playlist_title);
        mOwner = root.findViewById(R.id.you_playlist_owner);
        mCount = root.findViewById(R.id.you_playlist_count);
        mPlayAll = root.findViewById(R.id.you_playlist_play_all);
        mSkeleton = root.findViewById(R.id.you_playlist_skeleton);

        VerticalGridView list = root.findViewById(R.id.you_playlist_list);
        // 4 dp between the rows, each carrying 4 dp of ring space above and below.
        list.setVerticalSpacing(-YouViews.dp(mContext, 4));
        mList = new CardGrid(list, presenter);

        YouViews.clipRound(mCover, YouViews.dp(mContext, 12));
        mPlayAll.setOnClickListener(v -> playFrom(0));
        root.findViewById(R.id.you_playlist_shuffle).setOnClickListener(v -> shuffle());
        PageChrome.bindTopBar(root, PageChrome.backLabel(root, null), null);
    }

    /**
     * The playlist item the page was opened from, read from the presenter before each change. Until the
     * first page of the playlist arrives, the header shows what the item tells.
     */
    public void setPlaylist(Video playlist) {
        mPlaylist = playlist;

        if (mAdapter == null) {
            bindInfo(null);
        }
    }

    @Override
    public void update(VideoGroup group) {
        int action = group.getAction();

        if (action == VideoGroup.ACTION_REPLACE) {
            clear();
        } else if (action == VideoGroup.ACTION_REMOVE) {
            if (mAdapter != null) {
                mAdapter.remove(group);
            }
            return;
        } else if (action == VideoGroup.ACTION_REMOVE_AUTHOR) {
            if (mAdapter != null) {
                mAdapter.removeAuthor(group);
            }
            return;
        } else if (action == VideoGroup.ACTION_SYNC) {
            if (mAdapter != null) {
                mAdapter.sync(group);
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        if (mAdapter == null) {
            mAdapter = new VideoGroupObjectAdapter(group, mRows);
            mList.setAdapter(mAdapter, ViewUtil.GRID_SCROLL_CONTINUE_NUM);
            // Posted: the first content may arrive before the page is attached to the window.
            mPlayAll.post(mPlayAll::requestFocus);
        } else {
            mAdapter.add(group);
        }

        bindInfo(group);
        updateSkeleton();
    }

    @Override
    public void showProgressBar(boolean show) {
        // Presenters may call it from a background thread.
        mRoot.post(() -> {
            mLoading = show;
            updateSkeleton();
        });
    }

    @Override
    public void clear() {
        mAdapter = null;
        mList.setAdapter(null, 0);
        mTitle.setText(null);
        setLine(mOwner, null);
        setLine(mCount, null);
        Glide.with(mContext.getApplicationContext()).clear(mCover);
        updateSkeleton();
    }

    /** Placeholder rows while the list is empty and loading, as on the channel page (States.dc.html). */
    private void updateSkeleton() {
        YouMotion.setShown(mSkeleton, mLoading && mAdapter == null);
    }

    /** @param group the loaded videos, or null before the first page: the header then shows what the item tells */
    private void bindInfo(VideoGroup group) {
        String title = group != null && !TextUtils.isEmpty(group.getTitle()) ? group.getTitle() : mPlaylist != null ? mPlaylist.getTitle() : null;

        PageChrome.bindTopBar(mRoot, PageChrome.backLabel(mRoot, mPlaylist), null);
        mTitle.setText(title);
        setLine(mOwner, mPlaylist != null ? YouFormat.meta(mPlaylist.getSecondTitle()) : null);
        setLine(mCount, createCount(group));

        int[] tint = YouDrawables.tintFor(mContext, title);
        mCoverBack.getBackground().mutate().setColorFilter(tint[0], PorterDuff.Mode.SRC_IN);
        mCoverMiddle.getBackground().mutate().setColorFilter(ColorUtils.blendARGB(tint[0], tint[1], 0.12f), PorterDuff.Mode.SRC_IN);

        String cover = mPlaylist != null && mPlaylist.getCardImageUrl() != null ? mPlaylist.getCardImageUrl() :
                mAdapter != null ? ((Video) mAdapter.get(0)).getCardImageUrl() : null;
        Glide.with(mContext.getApplicationContext())
                .load(cover)
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .transition(DrawableTransitionOptions.withCrossFade(150))
                .into(mCover);
    }

    private static void setLine(TextView line, CharSequence text) {
        line.setText(text);
        line.setVisibility(TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
    }

    /** "12 videos · 4 h 18 min" once the whole playlist is loaded, the count from the playlist card before that. */
    private CharSequence createCount(VideoGroup group) {
        boolean complete = group != null && (group.getMediaGroup() == null || group.getMediaGroup().getNextPageKey() == null);

        if (!complete) {
            return mPlaylist != null ? mPlaylist.badge : null;
        }

        String count = mContext.getResources().getQuantityString(R.plurals.you_playlist_videos, mAdapter.size(), mAdapter.size());
        long totalMs = 0;

        for (Video video : mAdapter.getAll()) {
            if (video.getDurationMs() <= 0) {
                return count;
            }
            totalMs += video.getDurationMs();
        }

        long minutes = totalMs / 60_000;
        String duration = minutes >= 60 ?
                mContext.getString(R.string.you_playlist_hours_minutes, (int) (minutes / 60), (int) (minutes % 60)) :
                mContext.getString(R.string.you_playlist_minutes, (int) minutes);
        return count + " · " + duration;
    }

    private void playFrom(int index) {
        if (mAdapter != null && index < mAdapter.size()) {
            mPresenter.onVideoItemClicked((Video) mAdapter.get(index));
        }
    }

    private void shuffle() {
        if (mAdapter == null || mAdapter.size() == 0) {
            return;
        }

        PlayerData.instance(mContext).setPlaybackMode(PlayerConstants.PLAYBACK_MODE_SHUFFLE);
        playFrom(new Random().nextInt(mAdapter.size()));
    }
}
