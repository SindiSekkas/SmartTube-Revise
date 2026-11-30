package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.widget.LinearLayout;

import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ItemBridgeAdapter;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Channels section: a row of the subscribed channels and, below it, the uploads of the focused one.
 * The presenter sends the channels as group position 0 and the uploads as position 1.
 */
@SuppressLint("ViewConstructor")
final class ChannelsPane extends LinearLayout implements VideoSection {
    private static final int CHANNELS = 0;
    private static final int UPLOADS = 1;
    private final VideoGroupPresenter mPresenter;
    private final HorizontalGridView mChannels;
    private final VideoGroupObjectAdapter mChannelsAdapter;
    private final GridPane mUploads;
    private final Runnable mRestoreTask = this::restorePosition;
    private int mPendingIndex = -1;
    private Video mPendingItem;

    ChannelsPane(Context context, VideoGroupPresenter presenter) {
        super(context);
        mPresenter = presenter;
        setOrientation(VERTICAL);

        Resources res = getResources();
        int padH = res.getDimensionPixelSize(R.dimen.you_browse_pad_h);
        int top = res.getDimensionPixelSize(R.dimen.you_browse_grid_top);
        // Room under the names for a focused channel to grow into: this pane clips the row to its bounds.
        int growRoom = YouViews.dp(context, 5);

        mChannels = new HorizontalGridView(context);
        mChannels.setPadding(padH, 0, padH, growRoom);
        mChannels.setRowHeight(LayoutParams.WRAP_CONTENT);
        mChannels.setItemSpacing(res.getDimensionPixelSize(R.dimen.you_browse_card_spacing));
        Grids.alignToStart(mChannels);
        mChannelsAdapter = new VideoGroupObjectAdapter(new ChannelCardPresenter(presenter, presenter::onVideoItemSelected));
        mChannels.setAdapter(new ItemBridgeAdapter(mChannelsAdapter));

        LayoutParams channelsParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        channelsParams.topMargin = top;
        addView(mChannels, channelsParams);

        mUploads = GridPane.uploads(context, presenter);
        LayoutParams uploadsParams = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1);
        uploadsParams.topMargin = top - growRoom;
        addView(mUploads, uploadsParams);
    }

    @Override
    public void update(VideoGroup group) {
        if (group.getPosition() == CHANNELS) {
            updateChannels(group);
        } else if (group.getPosition() == UPLOADS) {
            mUploads.update(group);
        }
    }

    private void updateChannels(VideoGroup group) {
        int action = group.getAction();

        // Removals run unfrozen, so the channels around slide into place.
        if (action == VideoGroup.ACTION_REMOVE) {
            mChannelsAdapter.remove(group);
            return;
        }

        Grids.freeze(mChannels, true);

        if (action == VideoGroup.ACTION_SYNC) {
            mChannelsAdapter.sync(group);
        } else {
            // The uploads belong to a channel of the old list.
            if (action == VideoGroup.ACTION_REPLACE) {
                clear();
            }
            if (!group.isEmpty()) {
                mChannelsAdapter.add(group);
                restorePosition();
            }
        }

        Grids.freeze(mChannels, false);
    }

    @Override
    public int getPosition() {
        return mChannels.getSelectedPosition();
    }

    @Override
    public void setPosition(int index) {
        if (index < 0) {
            return;
        }

        mPendingIndex = index;

        if (index < mChannelsAdapter.size()) {
            mChannels.setSelectedPosition(index);
            mPendingIndex = -1;
        }
    }

    @Override
    public void selectItem(Video item) {
        if (item == null) {
            return;
        }

        mPendingItem = item;
        int index = mChannelsAdapter.indexOfAlt(item);

        if (index != -1) {
            mChannels.setSelectedPosition(index);
            mPendingItem = null;
        }
    }

    @Override
    public void clear() {
        mChannelsAdapter.clear();
        mUploads.clear();
    }

    @Override
    public boolean isEmpty() {
        return mChannelsAdapter.isEmpty() && mUploads.isEmpty();
    }

    /** Selects the remembered channel, loading more channels until it shows up. */
    private void restorePosition() {
        setPosition(mPendingIndex);
        selectItem(mPendingItem);

        if (mPendingIndex == -1) {
            return;
        }

        if (mPresenter.hasPendingActions()) {
            TickleManager.instance().runTask(mRestoreTask, 500);
        } else {
            mPresenter.onScrollEnd((Video) mChannelsAdapter.get(mChannelsAdapter.size() - 1));
        }
    }
}
