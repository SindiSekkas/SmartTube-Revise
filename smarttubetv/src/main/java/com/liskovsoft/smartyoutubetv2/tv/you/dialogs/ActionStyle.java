package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.content.Context;
import android.text.TextUtils;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * How an action looks in menus and settings. Presenters hand over only the action's title, so
 * the well-known titles are matched to an icon, and the ones that remove something are drawn in
 * the warning colour (VideoMenu.dc.html, Settings.dc.html).
 */
final class ActionStyle {
    private static final int[][] ICONS = {
            {R.string.add_video_to_watch_later, R.drawable.you_ic_clock},
            {R.string.dialog_add_to_playlist, R.drawable.you_ic_playlist_add},
            {R.string.add_video_to_new_playlist, R.drawable.you_ic_playlist_add},
            {R.string.add_to_playback_queue, R.drawable.you_ic_playlist_add},
            {R.string.action_playback_queue, R.drawable.you_ic_menu},
            {R.string.open_channel, R.drawable.you_ic_user},
            {R.string.open_channel_uploads, R.drawable.you_ic_user},
            {R.string.mark_as_watched, R.drawable.you_ic_check},
            {R.string.not_interested, R.drawable.you_ic_eye_off},
            {R.string.not_recommend_channel, R.drawable.you_ic_ban},
            {R.string.dialog_block_channel, R.drawable.you_ic_ban},
            {R.string.dialog_unblock_channel, R.drawable.you_ic_ban},
            {R.string.open_comments, R.drawable.you_ic_comment},
            {R.string.play_video, R.drawable.you_ic_play},
            {R.string.play_video_incognito, R.drawable.you_ic_play},
            {R.string.return_to_background_video, R.drawable.you_ic_play},
            {R.string.play_from_start, R.drawable.you_ic_replay},
            {R.string.play_next, R.drawable.you_ic_skip_next},
            {R.string.subscribe_to_channel, R.drawable.you_ic_bell},
            {R.string.unsubscribe_from_channel, R.drawable.you_ic_bell},
            {R.string.subscribe_unsubscribe_from_channel, R.drawable.you_ic_bell},
            {R.string.set_stream_reminder, R.drawable.you_ic_bell},
            {R.string.unset_stream_reminder, R.drawable.you_ic_bell},
            {R.string.pin_unpin_from_sidebar, R.drawable.you_ic_pin},
            {R.string.pin_unpin_playlist, R.drawable.you_ic_pin},
            {R.string.pin_unpin_channel, R.drawable.you_ic_pin},
            {R.string.pin_playlist, R.drawable.you_ic_pin},
            {R.string.pin_channel, R.drawable.you_ic_pin},
            {R.string.unpin_from_sidebar, R.drawable.you_ic_pin}
    };

    private static final int[] DESTRUCTIVE = {
            R.string.not_recommend_channel,
            R.string.dialog_block_channel,
            R.string.unsubscribe_from_channel,
            R.string.remove_from_history,
            R.string.remove_from_subscriptions,
            R.string.remove_from_playback_queue,
            R.string.action_playlist_remove,
            R.string.remove_playlist,
            R.string.clear_history,
            R.string.clear_search_history,
            R.string.remove_from_search_history,
            R.string.dialog_remove_account,
            R.string.dialog_remove_all_devices
    };

    private ActionStyle() {
    }

    /** The icon of a known action, or 0. */
    static int iconFor(Context context, CharSequence title) {
        for (int[] pair : ICONS) {
            if (TextUtils.equals(context.getString(pair[0]), title)) {
                return pair[1];
            }
        }

        return 0;
    }

    static boolean isDestructive(Context context, CharSequence title) {
        for (int resId : DESTRUCTIVE) {
            if (TextUtils.equals(context.getString(resId), title)) {
                return true;
            }
        }

        return false;
    }
}
