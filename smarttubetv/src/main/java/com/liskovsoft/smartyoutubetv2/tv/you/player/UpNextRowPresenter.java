package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.os.SystemClock;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.RowPresenter;
import com.liskovsoft.googlecommon.common.helpers.ServiceHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFormat;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * The first row under the player controls, PlayerUpNext.dc.html: what plays now with its progress,
 * the next video with "Watch now", and the buttons that open the comments and the description.
 * When a video ends with autoplay on, the next card counts down to the next video and offers
 * "Don't play"; its autoplay switch turns autoplay on and off for good (End.dc.html).
 */
public class UpNextRowPresenter extends RowPresenter {
    private static final long PROGRESS_UPDATE_MS = 500;

    public interface Listener {
        void onWatchNext();

        void onComments();

        void onDescription();

        void onSelectedChanged();

        void onCancelNext();

        void onAutoplayChanged(boolean enabled);
    }

    private final Listener mListener;

    static class ViewHolder extends RowPresenter.ViewHolder {
        final TextView mNowTitle;
        final TextView mNowPosition;
        final TextView mNowDuration;
        final View mNowProgress;
        final View mNextCard;
        final ImageView mNextThumb;
        final TextView mNextBadge;
        final TextView mNextTitle;
        final TextView mNextMeta;
        final TextView mAboutText;
        final TextView mNextLabel;
        final View mNextWatch;
        final View mNextCancel;
        final View mAutoplay;
        final View mAutoplayKnob;
        final TextView mAutoplayLabel;
        PlaybackControlsRow mControlsRow;
        UpNextRow mRow;
        private int mShownSeconds = -1;

        private final Runnable mUpdateProgress = new Runnable() {
            @Override
            public void run() {
                updateProgress();
                view.postDelayed(this, PROGRESS_UPDATE_MS);
            }
        };

        ViewHolder(View view) {
            super(view);
            mNowTitle = view.findViewById(R.id.you_player_now_title);
            mNowPosition = view.findViewById(R.id.you_player_now_position);
            mNowDuration = view.findViewById(R.id.you_player_now_duration);
            mNowProgress = view.findViewById(R.id.you_player_now_progress);
            mNextCard = view.findViewById(R.id.you_player_next_card);
            mNextThumb = view.findViewById(R.id.you_player_next_thumb);
            mNextBadge = view.findViewById(R.id.you_player_next_badge);
            mNextTitle = view.findViewById(R.id.you_player_next_title);
            mNextMeta = view.findViewById(R.id.you_player_next_meta);
            mAboutText = view.findViewById(R.id.you_player_about_text);
            mNextLabel = view.findViewById(R.id.you_player_next_label);
            mNextWatch = view.findViewById(R.id.you_player_next_watch);
            mNextCancel = view.findViewById(R.id.you_player_next_cancel);
            mAutoplay = view.findViewById(R.id.you_player_next_autoplay);
            mAutoplayKnob = view.findViewById(R.id.you_player_next_autoplay_knob);
            mAutoplayLabel = view.findViewById(R.id.you_player_next_autoplay_label);

            float radius = YouViews.dp(view.getContext(), 1.5f);
            YouViews.clipRound(view.findViewById(R.id.you_player_now_track), radius);
            YouViews.clipRound(view.findViewById(R.id.you_player_next_thumb_frame), view.getResources().getDimension(R.dimen.you_radius_thumb));
            mNowProgress.setPivotX(0);
        }

        void updateProgress() {
            if (mControlsRow == null) {
                return;
            }

            long position = Math.max(mControlsRow.getCurrentPosition(), 0);
            long duration = Math.max(mControlsRow.getDuration(), 0);
            mNowPosition.setText(ServiceHelper.millisToTimeText(position));
            mNowDuration.setText(" / " + ServiceHelper.millisToTimeText(duration));
            mNowProgress.setScaleX(duration > 0 ? Math.min(1f, (float) position / duration) : 0);
            updateCountdown();

            // The mode can also change in the player's menu while the card is there
            if (mAutoplay.isActivated() != isAutoplay(view)) {
                showAutoplay(!mAutoplay.isActivated(), true);
            }

            // On repeat the next video never comes: the switch says so instead of "Autoplay"
            boolean isRepeat = PlayerData.instance(view.getContext()).getPlaybackMode() == PlayerConstants.PLAYBACK_MODE_ONE;
            mAutoplayLabel.setText(isRepeat ? R.string.you_player_repeat : R.string.you_player_autoplay);
        }

        /** "Next in 8 s" while the next video counts down, "Up next" otherwise; the text changes once a second at most. */
        void updateCountdown() {
            long nextAt = mRow != null ? mRow.getNextAt() : 0;
            int seconds = nextAt > 0 ? (int) Math.max(0, (nextAt - SystemClock.uptimeMillis() + 999) / 1000) : -1;

            if (seconds == mShownSeconds) {
                return;
            }

            mShownSeconds = seconds;
            mNextLabel.setText(seconds >= 0
                    ? view.getContext().getString(R.string.you_player_next_in, seconds)
                    : view.getContext().getString(R.string.you_player_up_next));
        }

        void showAutoplay(boolean enabled, boolean animate) {
            mAutoplay.setActivated(enabled);
            float x = enabled ? YouViews.dp(view.getContext(), 11) : 0;

            if (animate) {
                mAutoplayKnob.animate()
                        .translationX(x)
                        .setDuration(view.getResources().getInteger(R.integer.you_anim_focus))
                        .start();
            } else {
                mAutoplayKnob.animate().cancel();
                mAutoplayKnob.setTranslationX(x);
            }
        }
    }

    public UpNextRowPresenter(Listener listener) {
        mListener = listener;
        setHeaderPresenter(null);
        setSelectEffectEnabled(false);
        // Or the row passes its own "activated" down to the autoplay switch, which then shows on while it's off
        setSyncActivatePolicy(SYNC_ACTIVATED_CUSTOM);
    }

    @Override
    protected RowPresenter.ViewHolder createRowViewHolder(ViewGroup parent) {
        ViewHolder vh = new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.you_player_up_next, parent, false));
        vh.view.findViewById(R.id.you_player_next_watch).setOnClickListener(v -> mListener.onWatchNext());
        vh.mNextCancel.setOnClickListener(v -> {
            // The button goes away with the countdown: the focus moves on first.
            vh.mNextWatch.requestFocus();
            mListener.onCancelNext();
        });
        vh.mAutoplay.setOnClickListener(v -> {
            boolean enabled = !vh.mAutoplay.isActivated();
            vh.showAutoplay(enabled, true);
            mListener.onAutoplayChanged(enabled);
        });
        vh.view.findViewById(R.id.you_player_comments).setOnClickListener(v -> mListener.onComments());
        vh.view.findViewById(R.id.you_player_description).setOnClickListener(v -> mListener.onDescription());
        return vh;
    }

    @Override
    public boolean isUsingDefaultSelectEffect() {
        return false;
    }

    @Override
    protected void onBindRowViewHolder(RowPresenter.ViewHolder holder, Object item) {
        super.onBindRowViewHolder(holder, item);

        ViewHolder vh = (ViewHolder) holder;
        UpNextRow row = (UpNextRow) item;
        vh.mControlsRow = row.getControlsRow();
        vh.mRow = row;
        vh.mShownSeconds = -2; // the label is set anew
        vh.mNextCancel.setVisibility(row.getNextAt() > 0 ? View.VISIBLE : View.GONE);
        vh.showAutoplay(isAutoplay(vh.view), false);

        Video video = row.getVideo();
        vh.mNowTitle.setText(video != null ? video.getTitleFull() : null);
        vh.mAboutText.setText(video != null && !TextUtils.isEmpty(video.description)
                ? video.description : PlayerTitlePresenter.videoMeta(video));
        vh.updateProgress();

        Video next = row.getNextVideo();
        vh.mNextCard.setVisibility(next != null ? View.VISIBLE : View.GONE);
        if (next != null) {
            vh.mNextTitle.setText(next.getTitle());
            vh.mNextMeta.setText(YouFormat.meta(next.getSecondTitle()));
            vh.mNextBadge.setText(next.badge);
            vh.mNextBadge.setVisibility(TextUtils.isEmpty(next.badge) ? View.GONE : View.VISIBLE);
            Glide.with(vh.view.getContext().getApplicationContext())
                    .load(next.getCardImageUrl())
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .transition(DrawableTransitionOptions.withCrossFade(150))
                    .into(vh.mNextThumb);
        }
    }

    @Override
    protected void onUnbindRowViewHolder(RowPresenter.ViewHolder holder) {
        ViewHolder vh = (ViewHolder) holder;
        Glide.with(vh.view.getContext().getApplicationContext()).clear(vh.mNextThumb);
        vh.mControlsRow = null;
        vh.mRow = null;
        super.onUnbindRowViewHolder(holder);
    }

    @Override
    protected void onRowViewAttachedToWindow(RowPresenter.ViewHolder holder) {
        super.onRowViewAttachedToWindow(holder);
        ViewHolder vh = (ViewHolder) holder;
        vh.view.post(vh.mUpdateProgress);
    }

    @Override
    protected void onRowViewDetachedFromWindow(RowPresenter.ViewHolder holder) {
        ViewHolder vh = (ViewHolder) holder;
        vh.view.removeCallbacks(vh.mUpdateProgress);
        super.onRowViewDetachedFromWindow(holder);
    }

    private static boolean isAutoplay(View view) {
        return PlayerData.instance(view.getContext()).isAutoplayEnabled();
    }

    @Override
    protected void onRowViewSelected(RowPresenter.ViewHolder holder, boolean selected) {
        super.onRowViewSelected(holder, selected);
        mListener.onSelectedChanged();
    }
}
