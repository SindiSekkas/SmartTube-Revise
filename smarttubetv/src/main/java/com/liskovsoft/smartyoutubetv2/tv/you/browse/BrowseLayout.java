package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewParent;
import android.widget.FrameLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;

/**
 * Root of the Browse screen. Going up out of the feed always lands on the tab of the open section
 * rather than on whatever control sits above the focused card; landing on another tab would open it.
 */
public class BrowseLayout extends FrameLayout {
    private View mContent;
    private TopBarView mTopBar;

    public BrowseLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mContent = findViewById(R.id.you_browse_content);
        mTopBar = findViewById(R.id.you_browse_top_bar);
    }

    @Override
    public View focusSearch(View focused, int direction) {
        View next = super.focusSearch(focused, direction);

        if (direction == FOCUS_UP && contains(mContent, focused) && contains(mTopBar, next)) {
            View tab = mTopBar.getTab(mTopBar.getSelectedTab());
            return tab != null ? tab : next;
        }

        return next;
    }

    private static boolean contains(View parent, View view) {
        for (View v = view; v != null; ) {
            if (v == parent) {
                return true;
            }
            ViewParent next = v.getParent();
            v = next instanceof View ? (View) next : null;
        }

        return false;
    }
}
