package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * The Shorts layout of the player overlay, Shorts.dc.html ({@code R.layout.you_player_shorts}).
 * The subscribe button and the action column are control bars docked by the row presenter.
 */
public class ShortsOverlay {
    private final View mRoot;
    private final View mAvatar;
    private final TextView mChannel;
    private final TextView mTitle;
    private final TextView mMeta;
    private final View mProgress;
    private final View mHint;
    private final TextView mKeyPrevious;
    private final TextView mKeyNext;

    public ShortsOverlay(View root) {
        mRoot = root;
        mAvatar = root.findViewById(R.id.you_player_shorts_avatar);
        mChannel = root.findViewById(R.id.you_player_shorts_channel);
        mTitle = root.findViewById(R.id.you_player_shorts_title);
        mMeta = root.findViewById(R.id.you_player_shorts_meta);
        mProgress = root.findViewById(R.id.you_player_shorts_progress);
        mHint = root.findViewById(R.id.you_player_shorts_hint);
        mKeyPrevious = root.findViewById(R.id.you_player_shorts_key_previous);
        mKeyNext = root.findViewById(R.id.you_player_shorts_key_next);

        ((TextView) root.findViewById(R.id.you_player_shorts_wordmark)).setText(TopBarView.wordmark(root.getContext()));
        View frame = root.findViewById(R.id.you_player_shorts_frame);
        YouViews.clipRound(frame, YouViews.dp(root.getContext(), 16));
        mProgress.setPivotX(0);
        setProgress(0);
    }

    public void setVisible(boolean visible) {
        mRoot.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public ViewGroup getSubscribeDock() {
        return mRoot.findViewById(R.id.you_player_shorts_subscribe);
    }

    public ViewGroup getActionsDock() {
        return mRoot.findViewById(R.id.you_player_shorts_actions);
    }

    public void bind(Video video, String channelIconUrl) {
        CharSequence channel = video != null ? video.getAuthor() : null;
        mChannel.setText(channel);
        mTitle.setText(video != null ? video.getTitleFull() : null);
        mMeta.setText(PlayerTitlePresenter.videoMeta(video));
        ChannelAvatar.bind(mAvatar, channel, channelIconUrl);
        bindHint();
    }

    public void setChannelIcon(String channelIconUrl) {
        ChannelAvatar.bind(mAvatar, mChannel.getText(), channelIconUrl);
    }

    public void setProgress(float fraction) {
        mProgress.setScaleX(Math.max(0, Math.min(1, fraction)));
    }

    /** The hint names the keys that really switch Shorts: up and down, or left and right. */
    private void bindHint() {
        PlayerTweaksData tweaks = PlayerTweaksData.instance(mRoot.getContext());
        boolean upDown = tweaks.isQuickSkipShortsAltEnabled();
        boolean leftRight = tweaks.isQuickSkipShortsEnabled();
        mHint.setVisibility(upDown || leftRight ? View.VISIBLE : View.GONE);
        mKeyPrevious.setText(upDown ? "▲" : "◀");
        mKeyNext.setText(upDown ? "▼" : "▶");
    }
}
