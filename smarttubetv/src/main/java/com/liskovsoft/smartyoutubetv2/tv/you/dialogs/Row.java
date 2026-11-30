package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.view.View;

/**
 * One line of a dialog list. A row knows its layout and how to fill it, so a single
 * {@link RowAdapter} draws every list of the dialogs and of the settings screen.
 *
 * <p>Every row layout is 5 dp larger than the shape it draws, on each side, to make room for
 * the focus ring. The gap is measured between the shapes, as in the mockups.
 */
public abstract class Row {
    private int mGap;

    public abstract int getLayout();

    public abstract void bind(View view);

    public void onClick(View view) {
    }

    public boolean onLongClick(View view) {
        return false;
    }

    /** True for the row the list should open on, such as the current choice of a list. */
    public boolean isCurrent() {
        return false;
    }

    /** Space between this row's shape and the shape of the row above, dp. */
    public int getGap() {
        return mGap;
    }

    public void setGap(int gapDp) {
        mGap = gapDp;
    }
}
