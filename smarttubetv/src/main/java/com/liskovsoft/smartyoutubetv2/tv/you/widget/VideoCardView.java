package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Video card from Main.dc.html: thumbnail with duration badge and watch progress, two lines of
 * title and one line of channel and views. Grows by 4 % and shows the accent ring when focused.
 */
public class VideoCardView extends LinearLayout {
    private ImageView mThumb;
    private YouText mBadge;
    private View mProgress;
    private View mProgressFill;
    private YouText mTitle;
    private YouText mMeta;

    public VideoCardView(Context context) {
        super(context);
    }

    public VideoCardView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mThumb = findViewById(R.id.you_card_thumb);
        mBadge = findViewById(R.id.you_card_badge);
        mProgress = findViewById(R.id.you_card_progress);
        mProgressFill = findViewById(R.id.you_card_progress_fill);
        mTitle = findViewById(R.id.you_card_title);
        mMeta = findViewById(R.id.you_card_meta);

        // The fill spans the bar and is scaled down to the watched part: no layout to wait for, so a
        // recycled card never shows the last video's progress for a frame.
        mProgressFill.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
        mProgressFill.setPivotX(0);

        YouViews.clipRound(findViewById(R.id.you_card_thumb_frame), getResources().getDimension(R.dimen.you_radius_thumb));
        YouFocus.scaleFromTop(this);
    }

    public void bind(Video video) {
        mTitle.setText(video.getTitle());
        mMeta.setText(YouFormat.meta(video.getSecondTitle()));
        bindBadge(video);
        bindProgress(video.percentWatched);
        loadThumb(video.getCardImageUrl());
        setContentDescription(video.getTitle());
    }

    /** Releases the image so a recycled card never shows the previous video. */
    public void unbind() {
        Glide.with(getContext().getApplicationContext()).clear(mThumb);
        mThumb.setImageDrawable(null);
    }

    private void bindBadge(Video video) {
        String text = video.isLive ? getResources().getString(R.string.you_badge_live) : video.badge;

        if (TextUtils.isEmpty(text)) {
            mBadge.setVisibility(View.GONE);
            return;
        }

        mBadge.setText(text);
        mBadge.setBackgroundResource(video.isLive ? R.drawable.you_badge_live : R.drawable.you_badge);
        mBadge.setTextColor(getResources().getColor(video.isLive ? R.color.you_on_accent : R.color.you_text));
        mBadge.setVisibility(View.VISIBLE);
    }

    private void bindProgress(float percentWatched) {
        if (percentWatched <= 0) {
            mProgress.setVisibility(View.GONE);
            return;
        }

        mProgress.setVisibility(View.VISIBLE);
        mProgressFill.setScaleX(Math.min(percentWatched, 100f) / 100f);
    }

    private void loadThumb(String url) {
        if (TextUtils.isEmpty(url)) {
            mThumb.setImageDrawable(null);
            return;
        }

        Glide.with(getContext().getApplicationContext())
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .transition(DrawableTransitionOptions.withCrossFade(150))
                .into(mThumb);
    }
}
