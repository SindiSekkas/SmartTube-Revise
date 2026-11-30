package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

/**
 * Root of the "Up next" row. Up and down leave the row as a whole, so that down from "Watch now"
 * goes to the suggestions below instead of the lower-placed comment buttons beside it.
 */
public class UpNextRowView extends LinearLayout {
    public UpNextRowView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public View focusSearch(View focused, int direction) {
        if ((direction == FOCUS_UP || direction == FOCUS_DOWN) && getParent() != null) {
            return getParent().focusSearch(this, direction);
        }
        return super.focusSearch(focused, direction);
    }
}
