package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.FocusFinder;
import android.view.View;
import android.view.ViewGroup;

import androidx.leanback.widget.BrowseFrameLayout;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Channel page of Channel.dc.html (you_channel_page.xml). Every group the presenter sends becomes a
 * tab; the open tab is a grid of four video cards, or six vertical cards for Shorts. When the grid
 * scrolls past its first row the header slides up and the tabs stay under the top bar.
 * Without tabs it is the uploads page of a channel that has a single list.
 */
public class ChannelPage implements ChannelView, ChannelUploadsView {
    private static final int COLLAPSE_DP = 112;
    private static final int TABS_ROW_DP = 48;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Map<Integer, VideoGroupObjectAdapter> mAdapters = new HashMap<>();
    private final List<VideoGroupObjectAdapter> mTabAdapters = new ArrayList<>();
    private final CardPresenterSelector mCards;
    private final CardPresenterSelector mShortCards;
    private final View mRoot;
    private final View mHead;
    private final View mBody;
    private final View mSkeleton;
    private final View mSubscribe;
    private final ChannelHeaderView mHeader;
    private final ChannelTabsView mTabs;
    private final ChannelSorting mSorting;
    private final VerticalGridView mGrid;
    private final CardGrid mCardGrid;
    private final boolean mWithTabs;
    private int mColumns = 4;
    private int mPendingTab = -1;
    private Video mChannel;
    private String mChannelId;
    private Video mBoundChannel;
    private String mBoundChannelId;
    private boolean mLoading;
    private boolean mCollapsed;
    private boolean mFocusContent = true;

    /**
     * @param withTabs tabs and the sort control of a full channel, or a single list of uploads
     */
    public ChannelPage(View root, VideoGroupPresenter presenter, boolean withTabs) {
        mRoot = root;
        mWithTabs = withTabs;
        mHead = root.findViewById(R.id.you_channel_head);
        mBody = root.findViewById(R.id.you_channel_body);
        mSkeleton = root.findViewById(R.id.you_channel_skeleton);
        mSubscribe = root.findViewById(R.id.you_channel_subscribe);
        mHeader = root.findViewById(R.id.you_channel_header);
        mTabs = root.findViewById(R.id.you_channel_tabs);
        mGrid = root.findViewById(R.id.you_channel_grid);
        mCards = new CardPresenterSelector(presenter, false, true);
        mShortCards = new CardPresenterSelector(presenter, true, true);

        mTabs.setListener(this::selectTab);
        mSorting = new ChannelSorting(root.findViewById(R.id.you_channel_sort), this::onSorted);

        if (!withTabs) {
            removeTabsRow();
        }

        PageChrome.setupCardGrid(mGrid);
        mCardGrid = new CardGrid(mGrid, presenter);
        mGrid.addOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                updateCollapse();
            }
        });
        root.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            // The page's first focus comes from no view, or from one that was just removed; a move from
            // one view of the page to another is the user's, and content that arrives after it leaves
            // the focus where the user put it.
            if (oldFocus != null && newFocus != null && newFocus != mSkeleton && PageChrome.contains(mRoot, oldFocus)) {
                mFocusContent = false;
            }
            updateCollapse();
        });

        ((BrowseFrameLayout) root).setOnFocusSearchListener(this::onFocusSearch);

        PageChrome.bindTopBar(root, PageChrome.backLabel(root, null), null);
    }

    /** The item the channel was opened from and its id, read from the presenter before each change. */
    public void setChannel(Video channel, String channelId) {
        mChannel = channel;
        mChannelId = channelId;
        bindHeader();
    }

    public int getSelectedTab() {
        return mTabs.getSelectedIndex();
    }

    public void release() {
        mHandler.removeCallbacksAndMessages(null);
        mSorting.clear();
    }

    @Override
    public void update(VideoGroup group) {
        int action = group.getAction();

        // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        if ((action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REPLACE) && mGrid.isComputingLayout()) {
            return;
        }

        VideoGroupObjectAdapter adapter = mAdapters.get(group.getId());

        if (action == VideoGroup.ACTION_REPLACE) {
            if (group.getPosition() == -1) {
                clear();
            } else {
                removeTab(adapter);
            }
        } else if (action == VideoGroup.ACTION_REMOVE) {
            if (adapter != null) {
                adapter.remove(group);
            }
            return;
        } else if (action == VideoGroup.ACTION_REMOVE_AUTHOR) {
            if (adapter != null) {
                adapter.removeAuthor(group);
            }
            return;
        } else if (action == VideoGroup.ACTION_SYNC) {
            if (adapter != null) {
                adapter.sync(group);
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        VideoGroupObjectAdapter related = GridFragmentHelper.findRelatedAdapter(mAdapters, group, freeze -> {});

        if (related != null) {
            related.add(group);
        } else {
            addTab(group);
        }

        bindHeader();
        updateSkeleton();
    }

    @Override
    public void setPosition(int index) {
        if (index >= 0 && index < mTabAdapters.size()) {
            selectTab(index);
        } else {
            mPendingTab = index;
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        // Presenters may call it from a background thread.
        mHandler.post(() -> {
            mLoading = show;
            updateSkeleton();
        });
    }

    @Override
    public void clear() {
        mAdapters.clear();
        mTabAdapters.clear();
        mTabs.clear();
        mCardGrid.setAdapter(null, 0);
        mPendingTab = -1;
        mFocusContent = true;
        setCollapsed(false);
        bindHeader();
        updateSkeleton();
    }

    private void bindHeader() {
        Video channel = mChannel;

        // Opened by id alone: one of the channel's videos tells its name and the subscription.
        if (channel == null && !mTabAdapters.isEmpty() && ((Video) mTabAdapters.get(0).get(0)).hasVideo()) {
            channel = (Video) mTabAdapters.get(0).get(0);
        }

        if (channel == mBoundChannel && Helpers.equals(mChannelId, mBoundChannelId)) {
            return;
        }

        mBoundChannel = channel;
        mBoundChannelId = mChannelId;
        mHeader.bind(channel, mChannelId);
        PageChrome.bindTopBar(mRoot, PageChrome.backLabel(mRoot, channel), null);

        if (mWithTabs) {
            mSorting.load(mChannelId);
        }
    }

    private void addTab(VideoGroup group) {
        VideoGroupObjectAdapter adapter = new VideoGroupObjectAdapter(group, group.isShorts() ? mShortCards : mCards);
        mAdapters.put(group.getId(), adapter);

        int index = group.getPosition() < 0 || group.getPosition() > mTabAdapters.size() ? mTabAdapters.size() : group.getPosition();
        mTabAdapters.add(index, adapter);
        mTabs.addTab(index, tabTitle(group));

        if (mFocusContent) {
            // Before the tab opens: the skeleton holding the focus goes with it, and the focus would
            // fall on Subscribe for a moment. The grid passes it to its first card once laid out.
            focusContent();
        }

        if (mTabs.getSelectedIndex() == -1 || index == mPendingTab) {
            mPendingTab = -1;
            selectTab(index);
        }
    }

    private void focusContent() {
        if (mGrid.isAttachedToWindow()) {
            mFocusContent = false;
            mGrid.requestFocus();
            return;
        }

        // The first content may arrive before the page is attached to the window. Checked when it
        // runs: the user may have moved the focus meanwhile.
        mGrid.post(() -> {
            if (mFocusContent) {
                mFocusContent = false;
                mGrid.requestFocus();
            }
        });
    }

    private void removeTab(VideoGroupObjectAdapter adapter) {
        int index = mTabAdapters.indexOf(adapter);

        if (index == -1) {
            return;
        }

        boolean wasSelected = index == mTabs.getSelectedIndex();
        mAdapters.values().remove(adapter);
        mTabAdapters.remove(index);
        mTabs.removeTab(index);

        if (wasSelected) {
            if (mTabAdapters.isEmpty()) {
                mCardGrid.setAdapter(null, 0);
            } else {
                selectTab(Math.min(index, mTabAdapters.size() - 1));
            }
        }
    }

    private void selectTab(int index) {
        VideoGroupObjectAdapter adapter = mTabAdapters.get(index);
        boolean shorts = adapter.getPresenterSelector() == mShortCards;

        mTabs.setSelected(index);
        mColumns = shorts ? 6 : 4;
        mGrid.setNumColumns(mColumns);
        mCardGrid.setAdapter(adapter, shorts ? ViewUtil.GRID_SCROLL_CONTINUE_NUM * 2 : ViewUtil.GRID_SCROLL_CONTINUE_NUM);
        mGrid.setSelectedPosition(0);
        YouMotion.fadeIn(mGrid);
        mSorting.setShown(index == 0);
        updateSkeleton();
    }

    /** The videos tab in the chosen order, in place of the one the channel came with. */
    private void onSorted(MediaGroup videos) {
        if (mTabAdapters.isEmpty()) {
            return;
        }

        VideoGroup group = VideoGroup.from(videos);
        VideoGroupObjectAdapter adapter = new VideoGroupObjectAdapter(group, mCards);
        mAdapters.values().remove(mTabAdapters.get(0));
        mAdapters.put(group.getId(), adapter);
        mTabAdapters.set(0, adapter);

        if (mTabs.getSelectedIndex() == 0) {
            selectTab(0);
        }
    }

    /**
     * Focus that enters the tabs lands on the open tab rather than on whichever tab is nearest, since
     * focusing a tab opens it. Up from the tabs goes to the subscribe button.
     */
    private View onFocusSearch(View focused, int direction) {
        if (PageChrome.contains(mTabs, focused)) {
            return direction == View.FOCUS_UP && mSubscribe.getVisibility() == View.VISIBLE ? mSubscribe : null;
        }

        // Only reached when the move leaves the grid: the grid handles moves inside itself.
        if (direction == View.FOCUS_UP && PageChrome.contains(mGrid, focused) && mWithTabs) {
            return mTabs.getSelectedTab();
        }

        View next = FocusFinder.getInstance().findNextFocus((ViewGroup) mRoot, focused, direction);
        return next != null && PageChrome.contains(mTabs, next) ? mTabs.getSelectedTab() : null;
    }

    private CharSequence tabTitle(VideoGroup group) {
        return !TextUtils.isEmpty(group.getTitle()) ? group.getTitle() : mRoot.getContext().getString(R.string.uploads_row_name);
    }

    /** The uploads page has no tabs: the grid moves up into their place and grows by as much. */
    private void removeTabsRow() {
        ((View) mTabs.getParent()).setVisibility(View.GONE);
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) mBody.getLayoutParams();
        int shift = YouViews.dp(mRoot.getContext(), TABS_ROW_DP);
        lp.topMargin -= shift;
        lp.height += shift;
        mBody.setLayoutParams(lp);
    }

    private void updateSkeleton() {
        boolean empty = mCardGrid.getAdapter() == null || mCardGrid.getAdapter().size() == 0;
        YouMotion.setShown(mSkeleton, mLoading && empty);

        // While the first videos load, the focus waits on the skeleton, which draws no ring: on
        // Subscribe it would light up and jump to the first video a moment later.
        if (mLoading && empty && mFocusContent) {
            mSkeleton.setFocusable(true);
            mSkeleton.requestFocus();
        }
    }

    private void updateCollapse() {
        View focused = mRoot.findFocus();
        setCollapsed(focused != null && PageChrome.contains(mGrid, focused) && mGrid.getSelectedPosition() >= mColumns);
    }

    private void setCollapsed(boolean collapsed) {
        if (collapsed == mCollapsed) {
            return;
        }

        mCollapsed = collapsed;
        float y = collapsed ? -YouViews.dp(mRoot.getContext(), COLLAPSE_DP) : 0;
        PageChrome.slide(mHead, y);
        PageChrome.slide(mBody, y);
    }
}
