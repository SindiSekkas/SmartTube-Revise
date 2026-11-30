package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFormat;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Numbered row of Playlist.dc.html. Unlike the cards it doesn't grow on focus: it gets a raised
 * fill and the ring instead.
 */
public class PlaylistRowView extends LinearLayout {
    private YouText mNumber;
    private ImageView mThumb;
    private YouText mBadge;
    private View mProgress;
    private View mProgressFill;
    private YouText mTitle;
    private YouText mMeta;

    public PlaylistRowView(Context context) {
        super(context);
    }

    public PlaylistRowView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mNumber = findViewById(R.id.you_playlist_row_number);
        mThumb = findViewById(R.id.you_playlist_row_thumb);
        mBadge = findViewById(R.id.you_playlist_row_badge);
        mProgress = findViewById(R.id.you_playlist_row_progress);
        mProgressFill = findViewById(R.id.you_playlist_row_progress_fill);
        mTitle = findViewById(R.id.you_playlist_row_title);
        mMeta = findViewById(R.id.you_playlist_row_meta);

        YouViews.clipRound(findViewById(R.id.you_playlist_row_thumb_frame), YouViews.dp(getContext(), 7));
    }

    public void bind(Video video, int number) {
        mNumber.setText(String.valueOf(number));
        mTitle.setText(video.getTitle());
        mMeta.setText(YouFormat.meta(video.getSecondTitle()));
        setContentDescription(video.getTitle());

        String badge = video.isLive ? getResources().getString(R.string.you_badge_live) : video.badge;
        mBadge.setVisibility(TextUtils.isEmpty(badge) ? GONE : VISIBLE);
        mBadge.setText(badge);
        mBadge.setBackgroundResource(video.isLive ? R.drawable.you_badge_live : R.drawable.you_badge);
        mBadge.setTextColor(ContextCompat.getColor(getContext(), video.isLive ? R.color.you_on_accent : R.color.you_text));

        float watched = Math.min(video.percentWatched, 100f);
        mProgress.setVisibility(watched > 0 ? VISIBLE : GONE);
        ViewGroup.LayoutParams lp = mProgressFill.getLayoutParams();
        lp.width = Math.round(YouViews.dp(getContext(), 112) * watched / 100f);
        mProgressFill.setLayoutParams(lp);

        Glide.with(getContext().getApplicationContext()).clear(mThumb);
        Glide.with(getContext().getApplicationContext())
                .load(video.getCardImageUrl())
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .transition(DrawableTransitionOptions.withCrossFade(150))
                .into(mThumb);
    }

    public void unbind() {
        Glide.with(getContext().getApplicationContext()).clear(mThumb);
        mThumb.setImageDrawable(null);
    }
}
