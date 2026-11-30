package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;

import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

/**
 * Grid sections (Subscriptions, History, My videos, playlists as a grid): four columns of the cards of
 * Main.dc.html with 28 dp between the rows, or six columns of Shorts. Also the uploads under the
 * channels of {@link ChannelsPane}.
 */
@SuppressLint("ViewConstructor")
final class GridPane extends VerticalGridView implements VideoSection {
    private static final int RESTORE_MAX_SIZE = 10_000;
    private final VideoGroupPresenter mPresenter;
    private final VideoGroupObjectAdapter mAdapter;
    private final boolean mShorts;
    private final boolean mReportsSelection;
    private final Runnable mRestoreTask = this::restorePosition;
    private int mPendingIndex = -1;
    private Video mPendingItem;

    private GridPane(Context context, VideoGroupPresenter presenter, boolean shorts, boolean reportsSelection) {
        super(context);
        mPresenter = presenter;
        mShorts = shorts;
        mReportsSelection = reportsSelection;
        mAdapter = shorts ? new VideoGroupObjectAdapter(new VideoCardPresenter(true, presenter, this::onCardFocused))
                : new VideoGroupObjectAdapter(new CardSelector(presenter, this::onCardFocused));

        Resources res = getResources();
        int padH = res.getDimensionPixelSize(R.dimen.you_browse_pad_h);
        setPadding(padH, 0, padH, res.getDimensionPixelSize(R.dimen.you_browse_grid_gap));
        int columns = shorts ? 6 : 4;
        setNumColumns(columns);
        setHorizontalSpacing(res.getDimensionPixelSize(R.dimen.you_browse_card_spacing));
        setVerticalSpacing(res.getDimensionPixelSize(R.dimen.you_browse_grid_gap));
        Grids.alignToStart(this);
        Grids.exitUpFromFirstRow(this, columns);
        setAdapter(new ItemBridgeAdapter(mAdapter));
    }

    static GridPane videos(Context context, VideoGroupPresenter presenter) {
        return new GridPane(context, presenter, false, true);
    }

    static GridPane shorts(Context context, VideoGroupPresenter presenter) {
        return new GridPane(context, presenter, true, true);
    }

    /**
     * Uploads of the channel picked in the Channels section. Their focus isn't reported: the presenter
     * keeps the channel as the current item there.
     */
    static GridPane uploads(Context context, VideoGroupPresenter presenter) {
        return new GridPane(context, presenter, false, false);
    }

    @Override
    public void update(VideoGroup group) {
        int action = group.getAction();

        // Fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        if ((action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REPLACE) && isComputingLayout()) {
            return;
        }

        // Removals run unfrozen, so the cards around slide into place.
        if (action == VideoGroup.ACTION_REMOVE) {
            mAdapter.remove(group);
            return;
        }

        if (action == VideoGroup.ACTION_REMOVE_AUTHOR) {
            mAdapter.removeAuthor(group);
            return;
        }

        Grids.freeze(this, true);

        if (action == VideoGroup.ACTION_SYNC) {
            mAdapter.sync(group);
        } else {
            if (action == VideoGroup.ACTION_REPLACE) {
                mAdapter.clear();
            }
            if (!group.isEmpty()) {
                mAdapter.add(group);
                restorePosition();
            }
        }

        Grids.freeze(this, false);
    }

    @Override
    public int getPosition() {
        return getSelectedPosition();
    }

    @Override
    public void setPosition(int index) {
        if (index < 0) {
            return;
        }

        mPendingIndex = index;
        mPendingItem = null;

        if (index < mAdapter.size()) {
            setSelectedPosition(index);
            mPendingIndex = -1;
        }
    }

    @Override
    public void selectItem(Video item) {
        if (item == null) {
            return;
        }

        mPendingItem = item;
        mPendingIndex = -1;

        int index = mAdapter.indexOfAlt(item);

        if (index != -1) {
            setSelectedPosition(index);
            mPendingItem = null;
        }
    }

    @Override
    public void clear() {
        // Fix: Invalid item position -1(-1). Item count:84 androidx.leanback.widget.VerticalGridView
        Grids.freeze(this, true);
        mAdapter.clear();
    }

    @Override
    public boolean isEmpty() {
        return mAdapter.isEmpty();
    }

    private void onCardFocused(Video video) {
        if (mReportsSelection) {
            mPresenter.onVideoItemSelected(video);
        }

        int size = mAdapter.size();
        int threshold = mShorts ? ViewUtil.GRID_SCROLL_CONTINUE_NUM * 2 : ViewUtil.GRID_SCROLL_CONTINUE_NUM;

        if (mAdapter.indexOf(video) > size - threshold) {
            mPresenter.onScrollEnd((Video) mAdapter.get(size - 1));
        }
    }

    /** Selects the remembered item, loading further pages until it shows up. */
    private void restorePosition() {
        setPosition(mPendingIndex);
        selectItem(mPendingItem);

        if ((mPendingIndex == -1 && mPendingItem == null) || mAdapter.size() > RESTORE_MAX_SIZE) {
            return;
        }

        if (mPresenter.hasPendingActions()) {
            TickleManager.instance().runTask(mRestoreTask, 500);
        } else {
            mPresenter.onScrollEnd((Video) mAdapter.get(mAdapter.size() - 1));
        }
    }
}
