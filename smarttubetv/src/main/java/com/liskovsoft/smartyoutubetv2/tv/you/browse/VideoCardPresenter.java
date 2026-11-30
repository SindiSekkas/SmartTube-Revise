package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.content.Context;
import android.content.res.Resources;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.MeasureSpec;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.VideoCardView;

/**
 * The video card of Main.dc.html, or its 9:16 variant for Shorts (Shorts.dc.html proportions,
 * six across). Every card is as tall as one with a two-line title, so a row never changes height
 * while it scrolls and the rows of a grid stay lined up whatever the titles are.
 */
final class VideoCardPresenter extends CardPresenter {
    private static final SparseIntArray sFullHeights = new SparseIntArray();
    private final boolean mShorts;

    VideoCardPresenter(boolean shorts, VideoGroupPresenter presenter, OnCardFocused onFocused) {
        super(presenter, onFocused);
        mShorts = shorts;
    }

    /** Height of a card whose title takes both lines, the tallest a card gets. */
    static int fullHeight(Context context, boolean shorts) {
        int key = shorts ? 1 : 0;
        int height = sFullHeights.get(key);

        if (height == 0) {
            VideoCardView probe = inflate(context, new FrameLayout(context), shorts);
            ((TextView) probe.findViewById(R.id.you_card_title)).setText("\n");
            probe.measure(MeasureSpec.makeMeasureSpec(probe.getLayoutParams().width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            height = probe.getMeasuredHeight();
            sFullHeights.put(key, height);
        }

        return height;
    }

    @Override
    protected View createView(ViewGroup parent) {
        VideoCardView card = inflate(parent.getContext(), parent, mShorts);
        card.setMinimumHeight(fullHeight(parent.getContext(), mShorts));
        return card;
    }

    @Override
    protected void bind(View view, Video video) {
        ((VideoCardView) view).bind(video);
    }

    @Override
    protected void unbind(View view) {
        ((VideoCardView) view).unbind();
    }

    private static VideoCardView inflate(Context context, ViewGroup parent, boolean shorts) {
        VideoCardView card = (VideoCardView) LayoutInflater.from(context).inflate(R.layout.you_card_video, parent, false);

        if (shorts) {
            Resources res = context.getResources();
            View ring = card.findViewById(R.id.you_card_ring);
            card.getLayoutParams().width = res.getDimensionPixelSize(R.dimen.you_browse_shorts_width);
            ring.getLayoutParams().height = res.getDimensionPixelSize(R.dimen.you_browse_shorts_thumb_height)
                    + ring.getPaddingTop() + ring.getPaddingBottom();
        }

        return card;
    }
}
