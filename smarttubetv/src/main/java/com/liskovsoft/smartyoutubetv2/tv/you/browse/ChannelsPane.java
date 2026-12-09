package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;

import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ItemBridgeAdapter;

import com.liskovsoft.sharedutils.helpers.KeyHelpers;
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
 * Like the top-bar tabs, the uploads follow the focus after a short pause, so they don't reload for every
 * channel the remote walks past; going down into them before the pause is over keeps the shown ones.
 */
@SuppressLint("ViewConstructor")
final class ChannelsPane extends LinearLayout implements VideoSection {
    private static final int CHANNELS = 0;
    private static final int UPLOADS = 1;
    private static final long SELECT_DELAY_MS = 350;
    private final VideoGroupPresenter mPresenter;
    private final HorizontalGridView mChannels;
    private final VideoGroupObjectAdapter mChannelsAdapter;
    private final GridPane mUploads;
    private final Runnable mRestoreTask = this::restorePosition;
    private final Runnable mSelectTask = this::selectPendingChannel;
    private int mPendingIndex = -1;
    private Video mPendingItem;
    /** The channel whose uploads are shown or on their way. */
    private Video mSelected;
    /** The focused channel waiting out the pause. */
    private Video mPendingChannel;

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
        mChannelsAdapter = new VideoGroupObjectAdapter(new ChannelCardPresenter(presenter, this::onChannelFocused));
        mChannels.setAdapter(new ItemBridgeAdapter(mChannelsAdapter));
        // OK before the pause is over reports the focus before the click, in the presenter's order: with
        // uploads auto-load off, the click loads the uploads that the focus report clears.
        mChannels.setOnKeyInterceptListener(event -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && KeyHelpers.isConfirmKey(event.getKeyCode()) && mPendingChannel != null) {
                removeCallbacks(mSelectTask);
                selectPendingChannel();
            }
            return false;
        });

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
        removeCallbacks(mSelectTask);
        mPendingChannel = null;
        mSelected = null;
        mChannelsAdapter.clear();
        mUploads.clear();
    }

    @Override
    public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);

        // Down into the uploads before the pause is over: they stay those of the shown channel, and the row
        // goes back to it, so nothing changes under the focus.
        if (child == mUploads && mPendingChannel != null && mSelected != null) {
            removeCallbacks(mSelectTask);
            mPendingChannel = null;
            int index = mChannelsAdapter.indexOf(mSelected);
            if (index != -1) {
                mChannels.setSelectedPositionSmooth(index);
            }
        }
    }

    /**
     * Asks for the focused channel's uploads after the pause, or at once when none are shown yet; nothing
     * when they are already shown.
     */
    private void onChannelFocused(Video channel) {
        removeCallbacks(mSelectTask);
        mPendingChannel = channel.equals(mSelected) ? null : channel;

        if (mPendingChannel != null) {
            postDelayed(mSelectTask, mSelected == null ? 0 : SELECT_DELAY_MS);
        }
    }

    private void selectPendingChannel() {
        mSelected = mPendingChannel;
        mPendingChannel = null;
        mPresenter.onVideoItemSelected(mSelected);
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
