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
 * A tab opens as soon as it gets focus: switching only swaps the grid's adapter. Scrolls sideways
 * when a channel has more tabs than fit.
 */
public class ChannelTabsView extends HorizontalScrollView {
    public interface Listener {
        void onTabSelected(int index);
    }

    private final LinearLayout mTabs;
    private Listener mListener;
    private int mSelected = -1;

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

    public void setSelected(int index) {
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            YouText tab = (YouText) mTabs.getChildAt(i);
            boolean selected = i == index;
            tab.setSelected(selected);
            tab.setFace(selected ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);
            tab.setCompoundDrawablesWithIntrinsicBounds(
                    selected ? ContextCompat.getDrawable(getContext(), R.drawable.you_dot_accent) : null, null, null, null);
        }

        mSelected = index;
    }

    /** 4 dp between the visible pills; each tab carries 5 dp of ring space on both sides. */
    private void updateGaps() {
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            View tab = mTabs.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) tab.getLayoutParams();
            lp.leftMargin = i > 0 ? -YouViews.dp(getContext(), 6) : 0;
            tab.setLayoutParams(lp);
        }
    }

    private YouText createTab(CharSequence title) {
        YouText tab = new YouText(getContext());
        int padH = YouViews.dp(getContext(), 11 + 5);

        tab.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        tab.setGravity(Gravity.CENTER_VERTICAL);
        tab.setPadding(padH, 0, padH, 0);
        tab.setCompoundDrawablePadding(YouViews.dp(getContext(), 6));
        tab.setText(title);
        tab.setSingleLine(true);
        tab.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.you_text_body));
        tab.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.you_tab_text));
        tab.setBackgroundResource(R.drawable.you_tab_bg);
        tab.setFocusable(true);
        tab.setFace(YouFonts.BODY_SEMIBOLD);

        tab.setOnFocusChangeListener((v, hasFocus) -> {
            int index = mTabs.indexOfChild(v);
            if (hasFocus && index != mSelected && mListener != null) {
                mListener.onTabSelected(index);
            }
        });
        return tab;
    }
}
