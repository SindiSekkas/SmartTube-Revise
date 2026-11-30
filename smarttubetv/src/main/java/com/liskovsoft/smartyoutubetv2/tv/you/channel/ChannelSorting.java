package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.List;

import io.reactivex.disposables.Disposable;

/**
 * The sort control of Channel.dc.html (Latest, Popular, Oldest). The orders come from the channel's
 * videos tab; ChannelPresenter offers the same list only as a dialog, so the control loads it here
 * and hands the sorted videos back the way the presenter's dialog does.
 */
public class ChannelSorting {
    private static final String TAG = ChannelSorting.class.getSimpleName();

    public interface Callback {
        void onSorted(MediaGroup videos);
    }

    private final LinearLayout mSegments;
    private final Callback mCallback;
    private final ContentService mContentService = YouTubeServiceManager.instance().getContentService();
    private Disposable mOptionsAction;
    private Disposable mSortAction;
    private boolean mAvailable;
    private boolean mShown;

    public ChannelSorting(LinearLayout segments, Callback callback) {
        mSegments = segments;
        mCallback = callback;
    }

    public void load(String channelId) {
        clear();

        if (channelId == null) {
            return;
        }

        mOptionsAction = mContentService.getChannelSortingOptionsObserve(channelId)
                .subscribe(this::showOptions, error -> Log.e(TAG, "load error: %s", error.getMessage()));
    }

    /** Shows the control while the videos tab is open and the channel offers more than one order. */
    public void setShown(boolean shown) {
        mShown = shown;
        updateVisibility();
    }

    public void clear() {
        RxHelper.disposeActions(mOptionsAction, mSortAction);
        mSegments.removeAllViews();
        mAvailable = false;
        updateVisibility();
    }

    private void updateVisibility() {
        YouMotion.setShown(mSegments, mShown && mAvailable);
    }

    private void showOptions(List<MediaGroup> options) {
        mSegments.removeAllViews();

        for (int i = 0; i < options.size(); i++) {
            MediaGroup option = options.get(i);
            View segment = createSegment(option.getTitle(), i);
            segment.setOnClickListener(v -> sort(segment, option));
            mSegments.addView(segment);
        }

        select(mSegments.getChildAt(0));
        mAvailable = options.size() > 1;
        updateVisibility();
    }

    private void sort(View segment, MediaGroup option) {
        if (segment.isSelected()) {
            return;
        }

        select(segment);
        RxHelper.disposeActions(mSortAction);
        mSortAction = mContentService.continueGroupObserve(option)
                .subscribe(mCallback::onSorted, error -> Log.e(TAG, "sort error: %s", error.getMessage()));
    }

    private void select(View selected) {
        for (int i = 0; i < mSegments.getChildCount(); i++) {
            YouText segment = (YouText) mSegments.getChildAt(i);
            segment.setSelected(segment == selected);
            segment.setFace(segment == selected ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);
        }
    }

    private View createSegment(CharSequence title, int index) {
        Context context = mSegments.getContext();
        YouText segment = new YouText(context);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        // 3 dp between the visible options; each carries 5 dp of ring space on both sides.
        lp.leftMargin = index > 0 ? -YouViews.dp(context, 7) : 0;
        segment.setLayoutParams(lp);
        segment.setGravity(Gravity.CENTER);
        segment.setPadding(YouViews.dp(context, 17), 0, YouViews.dp(context, 17), 0);
        segment.setText(title);
        segment.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        segment.setTextColor(ContextCompat.getColorStateList(context, R.color.you_tab_text));
        segment.setBackgroundResource(R.drawable.you_channel_segment_bg);
        segment.setFocusable(true);
        return segment;
    }
}
