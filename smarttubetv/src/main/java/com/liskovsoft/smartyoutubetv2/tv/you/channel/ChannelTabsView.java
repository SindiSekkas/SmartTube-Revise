package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Section tabs of Channel.dc.html (Videos, Shorts, Live, Playlists…), styled like the top bar tabs.
 * As in the top bar, a tab opens after a short pause once the focus stops on it, so the grid isn't
 * swapped and faded for every tab the remote walks past. The fill follows the focus at once, and goes
 * back to the open tab if the focus leaves the tabs before the pause is over. Scrolls sideways when a
 * channel has more tabs than fit.
 */
public class ChannelTabsView extends HorizontalScrollView {
    private static final long SELECT_DELAY_MS = 350;

    public interface Listener {
        void onTabSelected(int index);
    }

    private final LinearLayout mTabs;
    private final Runnable mPendingSelect = this::selectPending;
    private Listener mListener;
    /** The open tab. */
    private int mSelected = -1;
    /** The focused tab that opens once the pause is over; a view, as tabs may come and go meanwhile. */
    private View mPendingTab;

    public ChannelTabsView(Context context) {
        this(context, null);
    }

    public ChannelTabsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setHorizontalScrollBarEnabled(false);

        mTabs = new LinearLayout(context);
        mTabs.setClipChildren(false);
        addView(mTabs, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    public void addTab(int index, CharSequence title) {
        mTabs.addView(createTab(title), index);
        if (index <= mSelected) {
            mSelected++;
        }
        updateGaps();
    }

    public void removeTab(int index) {
        mTabs.removeViewAt(index);
        if (index == mSelected) {
            mSelected = -1;
        } else if (index < mSelected) {
            mSelected--;
        }
        updateGaps();
    }

    public void clear() {
        cancelSelect();
        mTabs.removeAllViews();
        mSelected = -1;
        scrollTo(0, 0);
    }

    public int getSelectedIndex() {
        return mSelected;
    }

    public View getSelectedTab() {
        return mSelected != -1 ? mTabs.getChildAt(mSelected) : null;
    }

    /** Marks the open tab. */
    public void setSelected(int index) {
        mSelected = index;
        highlight(index);
    }

    private void highlight(int index) {
        // As in the top bar: the fill and the text colour mark the open tab, so no tab changes its width.
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            mTabs.getChildAt(i).setSelected(i == index);
        }
    }

    private void scheduleSelect(View tab) {
        cancelSelect();

        if (mTabs.indexOfChild(tab) != mSelected) {
            mPendingTab = tab;
            postDelayed(mPendingSelect, SELECT_DELAY_MS);
        }
    }

    private void cancelSelect() {
        removeCallbacks(mPendingSelect);
        mPendingTab = null;
    }

    private void selectPending() {
        int index = mTabs.indexOfChild(mPendingTab);
        mPendingTab = null;

        if (index != -1 && index != mSelected && mListener != null) {
            mListener.onTabSelected(index);
        }
    }

    /**
     * The focus left the tabs before the pause was over (down into the grid, up to the header): the
     * open tab stays, so nothing changes under the focus, and the fill goes back to it.
     */
    private void dropSelectIfTabsLeft() {
        if (mPendingTab != null && mTabs.getFocusedChild() == mPendingTab) {
            return;
        }

        cancelSelect();
        highlight(mSelected);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelSelect();
    }

    /** 12 dp between the visible pills, as in the top bar, so the focus rings of two tabs never meet. */
    private void updateGaps() {
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            View tab = mTabs.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) tab.getLayoutParams();
            lp.leftMargin = i > 0 ? YouViews.dp(getContext(), 2) : 0;
            tab.setLayoutParams(lp);
        }
    }

    private YouText createTab(CharSequence title) {
        YouText tab = new YouText(getContext());
        int padH = YouViews.dp(getContext(), 11 + 5);

        tab.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        tab.setGravity(Gravity.CENTER_VERTICAL);
        tab.setPadding(padH, 0, padH, 0);
        tab.setText(title);
        tab.setSingleLine(true);
        tab.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.you_text_body));
        tab.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.you_tab_text));
        tab.setBackgroundResource(R.drawable.you_tab_bg);
        tab.setFocusable(true);
        tab.setFace(YouFonts.BODY_SEMIBOLD);

        tab.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                highlight(mTabs.indexOfChild(v));
                scheduleSelect(v);
            } else {
                // Checked once the focus has landed, on another tab or outside them.
                post(this::dropSelectIfTabsLeft);
            }
        });
        return tab;
    }
}
