package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;

import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.you.browse.CardPresenter.OnCardFocused;

/**
 * Shows playlists (an item without a video of its own) with the playlist card and everything else
 * with the video card.
 */
final class CardSelector extends PresenterSelector {
    private final Presenter mVideo;
    private final Presenter mPlaylist;

    CardSelector(VideoGroupPresenter presenter, OnCardFocused onFocused) {
        mVideo = new VideoCardPresenter(false, presenter, onFocused);
        mPlaylist = new PlaylistCardPresenter(presenter, onFocused);
    }

    @Override
    public Presenter getPresenter(Object item) {
        Video video = (Video) item;
        boolean playlist = !video.hasVideo() && (video.hasPlaylist() || video.itemType == MediaItem.TYPE_PLAYLIST);
        return playlist ? mPlaylist : mVideo;
    }

    @Override
    public Presenter[] getPresenters() {
        return new Presenter[] {mVideo, mPlaylist};
    }
}
