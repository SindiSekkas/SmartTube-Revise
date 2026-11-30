package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.VideoCardView;

import java.util.List;

/**
 * Suggestion cards under the player, PlayerUpNext.dc.html: the shared {@link VideoCardView}.
 * In the row of the playing playlist (PlayerQueue.dc.html) the cards before the playing video are
 * dimmed and tagged "Watched", the playing one "Now" and the following one "Next".
 */
public class PlayerCardPresenter extends Presenter {
    private OnItemLongPressedListener mLongPressedListener;
    private Video mPlayingVideo;

    private static class CardViewHolder extends ViewHolder {
        final VideoCardView mCard;
        final View mDim;
        final TextView mTag;
        final TextView mTitle;

        CardViewHolder(View view) {
            super(view);
            mCard = (VideoCardView) view;
            ViewGroup thumb = view.findViewById(R.id.you_card_thumb_frame);
            LayoutInflater inflater = LayoutInflater.from(view.getContext());
            mDim = inflater.inflate(R.layout.you_player_card_dim, thumb, false);
            mTag = (TextView) inflater.inflate(R.layout.you_player_card_tag, thumb, false);
            thumb.addView(mDim, 1); // over the picture, under the duration badge
            thumb.addView(mTag);
            mTitle = view.findViewById(R.id.you_card_title);
        }
    }

    public void setOnItemViewLongPressedListener(OnItemLongPressedListener listener) {
        mLongPressedListener = listener;
    }

    /** The video in the player: marks where the playlist row stands. */
    public void setPlayingVideo(Video video) {
        mPlayingVideo = video;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        return new CardViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.you_card_video, parent, false));
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        CardViewHolder vh = (CardViewHolder) viewHolder;
        Video video = (Video) item;
        vh.mCard.bind(video);
        bindQueueState(vh, video);
        vh.view.setOnLongClickListener(v -> {
            if (mLongPressedListener != null) {
                mLongPressedListener.onItemLongPressed(viewHolder, item);
            }
            return true;
        });
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
        ((CardViewHolder) viewHolder).mCard.unbind();
        viewHolder.view.setOnLongClickListener(null);
    }

    private void bindQueueState(CardViewHolder vh, Video video) {
        int offset = offsetFromPlaying(video);
        boolean watched = offset < 0 && offset != Integer.MIN_VALUE;

        vh.mDim.setVisibility(watched ? View.VISIBLE : View.GONE);
        vh.mTitle.setTextColor(ContextCompat.getColor(vh.view.getContext(), watched ? R.color.you_text_caption : R.color.you_text));

        if (watched) {
            setTag(vh.mTag, R.string.you_player_tag_watched, R.drawable.you_player_tag_watched, R.color.you_text_secondary);
        } else if (offset == 0) {
            setTag(vh.mTag, R.string.you_player_tag_now, R.drawable.you_player_tag_now, R.color.you_on_accent);
        } else if (offset == 1) {
            setTag(vh.mTag, R.string.you_player_tag_next, R.drawable.you_player_tag_next, R.color.you_on_accent);
        } else {
            vh.mTag.setVisibility(View.GONE);
        }
    }

    private static void setTag(TextView tag, int text, int background, int color) {
        tag.setText(text);
        tag.setBackgroundResource(background);
        tag.setTextColor(ContextCompat.getColor(tag.getContext(), color));
        tag.setVisibility(View.VISIBLE);
    }

    /**
     * @return the card's position relative to the playing video in their row, or
     * {@link Integer#MIN_VALUE} unless a playlist plays and the row holds the playing video
     */
    private int offsetFromPlaying(Video video) {
        VideoGroup group = video.getGroup();
        if (mPlayingVideo == null || !mPlayingVideo.hasPlaylist() || group == null) {
            return Integer.MIN_VALUE;
        }

        List<Video> videos = group.getVideos();
        int playing = videos.indexOf(mPlayingVideo);
        return playing == -1 ? Integer.MIN_VALUE : videos.indexOf(video) - playing;
    }
}
