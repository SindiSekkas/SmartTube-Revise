package com.liskovsoft.smartyoutubetv2.tv.you.player;

import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.Row;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

/**
 * Data of the row under the player controls ({@link UpNextRowPresenter}): the playing video,
 * the next one, and the controls row that knows the playback position.
 */
public class UpNextRow extends Row {
    private final PlaybackControlsRow mControlsRow;
    private Video mVideo;
    private Video mNextVideo;
    private long mNextAt;

    public UpNextRow(PlaybackControlsRow controlsRow) {
        mControlsRow = controlsRow;
    }

    PlaybackControlsRow getControlsRow() {
        return mControlsRow;
    }

    public Video getVideo() {
        return mVideo;
    }

    public void setVideo(Video video) {
        mVideo = video;
    }

    public Video getNextVideo() {
        return mNextVideo;
    }

    public void setNextVideo(Video nextVideo) {
        mNextVideo = nextVideo;
    }

    /** When the next video starts by itself, uptime ms; 0 while nothing counts down to it. */
    public long getNextAt() {
        return mNextAt;
    }

    public void setNextAt(long nextAt) {
        mNextAt = nextAt;
    }
}
