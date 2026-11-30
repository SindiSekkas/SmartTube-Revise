package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.content.Context;
import android.text.TextUtils;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerManager;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter;

/**
 * The video a dialog is about. Presenters give the description and comments panels only text,
 * so the video's numbers, chapters and author are found among the videos such a dialog can be
 * opened for: the one playing and the one whose menu was opened last.
 */
final class DialogVideo {
    private DialogVideo() {
    }

    static Video withDescription(Context context, CharSequence description) {
        for (Video video : candidates(context)) {
            if (video != null && !TextUtils.isEmpty(description) && TextUtils.equals(video.description, description)) {
                return video;
            }
        }

        return null;
    }

    static Video withTitle(Context context, CharSequence title) {
        for (Video video : candidates(context)) {
            if (video != null && !TextUtils.isEmpty(title) &&
                    (TextUtils.equals(video.getTitleFull(), title) || TextUtils.equals(video.getTitle(), title))) {
                return video;
            }
        }

        return null;
    }

    /** Playback position of the video if it is the one playing, otherwise -1. */
    static long positionMs(Context context, Video video) {
        PlaybackPresenter playback = PlaybackPresenter.instance(context);
        PlayerManager player = playback.getPlayer();

        return video != null && video == playback.getVideo() && player != null ? player.getPositionMs() : -1;
    }

    private static Video[] candidates(Context context) {
        return new Video[] {PlaybackPresenter.instance(context).getVideo(), VideoMenuPresenter.sVideoHolder.get()};
    }
}
