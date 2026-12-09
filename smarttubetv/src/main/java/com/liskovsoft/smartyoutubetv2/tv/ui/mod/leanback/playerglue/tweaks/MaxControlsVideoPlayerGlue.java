package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import androidx.leanback.media.PlayerAdapter;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.PlaybackRowPresenter;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.LiveStateProvider;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.PlayerView;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.framedrops.PlaybackTransportControlGlue;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips.TooltipCompatHandler;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter.TopEdgeFocusListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter.ViewHolder;
import com.liskovsoft.smartyoutubetv2.tv.you.player.PlayerTitlePresenter;

import java.lang.ref.WeakReference;
import java.util.List;

public abstract class MaxControlsVideoPlayerGlue<T extends PlayerAdapter>
        extends PlaybackTransportControlGlue<T> implements TopEdgeFocusListener, PlayerView {
    private Video mVideo;
    private String mChannelIconUrl;
    private int mLeftInset;
    private int mRightInset;
    private LiveStateProvider mLiveStateProvider;
    private WeakReference<PlaybackTransportRowPresenter.ViewHolder> mTransportViewHolder;
    private WeakReference<PlayerTitlePresenter.ViewHolder> mTitleViewHolder;

    /**
     * Constructor for the glue.
     *
     * @param context context
     * @param impl    Implementation to underlying media player.
     */
    public MaxControlsVideoPlayerGlue(Context context, T impl) {
        super(context, impl);
    }

    @Override
    protected PlaybackRowPresenter onCreateRowPresenter() {
        final PlayerTitlePresenter titlePresenter = new PlayerTitlePresenter() {
            @Override
            public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
                super.onBindViewHolder(viewHolder, item);
                mTitleViewHolder = new WeakReference<>((PlayerTitlePresenter.ViewHolder) viewHolder);
            }
        };

        PlaybackTransportRowPresenter rowPresenter = new PlaybackTransportRowPresenter() {
            @Override
            protected void onBindRowViewHolder(RowPresenter.ViewHolder vh, Object item) {
                super.onBindRowViewHolder(vh, item);
                vh.setOnKeyListener(MaxControlsVideoPlayerGlue.this);

                ViewHolder viewHolder = (ViewHolder) vh;
                mTransportViewHolder = new WeakReference<>(viewHolder);

                viewHolder.setTopEdgeFocusListener(MaxControlsVideoPlayerGlue.this);
                viewHolder.setDateVisibility(isControlsVisible());
                viewHolder.setSideInsets(mLeftInset, mRightInset);
                applyVideo(viewHolder);
                // Don't uncomment
                // Reset to defaults
                //viewHolder.setSeekPreviewTitle(null);
                // Don't uncomment
                //viewHolder.setSeekBarSegments(null);
            }
            @Override
            protected void onUnbindRowViewHolder(RowPresenter.ViewHolder vh) {
                super.onUnbindRowViewHolder(vh);
                vh.setOnKeyListener(null);
            }
        };
        rowPresenter.setDescriptionPresenter(titlePresenter);
        return rowPresenter;
    }

    @Override
    public void setControlsVisibility(boolean show) {
        ViewHolder vh = getTransportViewHolder();

        // The panel shows the thumb where the video is, not sliding from where it was hidden
        if (vh != null) {
            vh.mProgressBar.setScrubAnimated(false);
        }

        super.setControlsVisibility(show);

        if (vh != null) {
            vh.setDateVisibility(show);
            vh.mProgressBar.setScrubAnimated(show);
        }

        if (!show) {
            // A button tooltip fades out with the panel instead of staying over the video
            TooltipCompatHandler.hideActive();
        }
    }

    @Override
    public void setVideo(Video video) {
        mVideo = video;

        // The title block and the layout (regular, live, Shorts) depend on the video
        if (getHost() != null) {
            getHost().notifyPlaybackRowChanged();
        }
    }

    public Video getVideo() {
        return mVideo;
    }

    public String getChannelIconUrl() {
        return mChannelIconUrl;
    }

    public void setChannelIcon(String iconUrl) {
        mChannelIconUrl = iconUrl;

        if (getTitleViewHolder() != null) {
            getTitleViewHolder().setChannelIcon(iconUrl);
        }
        if (getTransportViewHolder() != null) {
            getTransportViewHolder().getShorts().setChannelIcon(iconUrl);
        }
    }

    /** Keeps the overlay clear of a side panel such as the live chat. Insets are in px. */
    public void setSideInsets(int left, int right) {
        mLeftInset = left;
        mRightInset = right;

        if (getTransportViewHolder() != null) {
            getTransportViewHolder().setSideInsets(left, right);
        }
    }

    protected boolean isShorts() {
        return mVideo != null && mVideo.isShorts;
    }

    protected boolean isLive() {
        return mVideo != null && mVideo.isLive;
    }

    /** True while a live stream plays noticeably behind its live edge (the same state as the "behind by" label). */
    protected boolean isBehindLiveEdge() {
        ViewHolder vh = getTransportViewHolder();
        return isLive() && !isSeekBlocked() && vh != null && vh.mIsBehindLive;
    }

    private void applyVideo(ViewHolder viewHolder) {
        viewHolder.setLive(isLive());
        viewHolder.setShorts(isShorts(), isControlsVisible());
        viewHolder.getShorts().bind(mVideo, mChannelIconUrl);
    }

    @Override
    public void play() {
        super.play();

        if (getTransportViewHolder() != null) {
            getTransportViewHolder().setPlay(true);
        }
    }

    @Override
    public void pause() {
        super.pause();

        if (getTransportViewHolder() != null) {
            getTransportViewHolder().setPlay(false);
        }
    }

    @Override
    protected void onUpdateControlsVisibility() {
        super.onUpdateControlsVisibility();

        if (isControlsVisible()) {
            updateLiveEndingTime();
        }
    }

    @Override
    protected void onUpdateProgress() {
        super.onUpdateProgress();

        if (isControlsVisible()) {
            updateLiveEndingTime();
        }
    }

    public void setSeekPreviewTitle(String title) {
        if (getTransportViewHolder() != null) { // the chapter title when show seeking ui
            getTransportViewHolder().setSeekPreviewTitle(title);
        }
    }

    public void setSeekBarSegments(List<SeekBarSegment> segments) {
        if (getTransportViewHolder() != null) {
            getTransportViewHolder().setSeekBarSegments(segments);
        }
    }

    public void setLiveStateProvider(LiveStateProvider provider) {
        mLiveStateProvider = provider;
    }

    @Override
    public boolean isSeekBlocked() {
        return mLiveStateProvider != null && mLiveStateProvider.isSeekBlocked();
    }

    /**
     * Show only the window that YouTube lets to watch, not the absolute stream time.
     * Blocked bar (no rewind) shows the live edge as is.
     */
    @Override
    protected long getTimelineOffsetMs() {
        return mLiveStateProvider != null && !isSeekBlocked() ? mLiveStateProvider.getLiveStartMs() : 0;
    }

    private void updateLiveEndingTime() {
        // The blocked bar has its own duration (see pinProgressToEnd)
        if (mVideo == null || isSeekBlocked()) {
            return;
        }

        long providedDurationMs = mLiveStateProvider != null ? mLiveStateProvider.getLiveDurationMs() : -1;
        boolean hasProvidedDuration = providedDurationMs > 0;
        long liveDurationMs = hasProvidedDuration
                ? Math.max(providedDurationMs - getTimelineOffsetMs(), getCurrentPosition()) : mVideo.getLiveDurationMs();

        if (liveDurationMs <= 0) {
            return;
        }

        PlaybackControlsRow controlsRow = getControlsRow();
        PlayerAdapter playerAdapter = getPlayerAdapter();

        if (controlsRow == null || playerAdapter == null) {
            return;
        }

        // Apply duration on videos with uncommon length.
        if (hasProvidedDuration || playerAdapter.getDuration() > Video.MAX_LIVE_DURATION_MS) {
            controlsRow.setDuration(
                    playerAdapter.isPrepared() ? liveDurationMs : -1);
        }
    }

    private ViewHolder getTransportViewHolder() {
        return mTransportViewHolder != null ? mTransportViewHolder.get() : null;
    }

    private PlayerTitlePresenter.ViewHolder getTitleViewHolder() {
        return mTitleViewHolder != null ? mTitleViewHolder.get() : null;
    }

    public abstract void onTopEdgeFocused();
}
