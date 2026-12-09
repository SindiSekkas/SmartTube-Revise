package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Root of the "Up next" row. Up and down leave the row as a whole, so that down from "Watch now"
 * goes to the suggestions below instead of the lower-placed comment buttons beside it. The one
 * step inside: up from the next video's buttons to the autoplay switch above them, and back down.
 * The row is entered on "Watch now", so OK on arrival never flips autoplay by mistake.
 */
public class UpNextRowView extends LinearLayout {
    public UpNextRowView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public View focusSearch(View focused, int direction) {
        View autoplay = findViewById(R.id.you_player_next_autoplay);

        if (direction == FOCUS_UP && isNextButton(focused) && autoplay != null && autoplay.isShown()) {
            return autoplay;
        }

        if (direction == FOCUS_DOWN && focused != null && focused == autoplay) {
            return findViewById(R.id.you_player_next_watch);
        }

        if ((direction == FOCUS_UP || direction == FOCUS_DOWN) && getParent() != null) {
            return getParent().focusSearch(this, direction);
        }
        return super.focusSearch(focused, direction);
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        View watch = findViewById(R.id.you_player_next_watch);

        if (watch != null && watch.isShown() && watch.requestFocus()) {
            return true;
        }

        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    private static boolean isNextButton(View view) {
        return view != null && (view.getId() == R.id.you_player_next_watch || view.getId() == R.id.you_player_next_cancel);
    }
}
