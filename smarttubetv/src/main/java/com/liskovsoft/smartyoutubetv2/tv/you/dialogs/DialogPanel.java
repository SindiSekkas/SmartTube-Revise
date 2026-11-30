package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.view.View;
import android.view.ViewGroup;

import androidx.core.view.ViewCompat;
import androidx.leanback.widget.VerticalGridView;

/**
 * One level of the dialog stack: a side panel, a wide panel for comments or the description,
 * or a context menu. Built by {@link PanelFactory}.
 */
public final class DialogPanel {
    public final ViewGroup view;
    public final int id;
    /** How much the panel dims what is behind it, 0..1. */
    public final float scrim;
    /** Where the panel slides in from, px from its place. */
    public final float enterX;
    public final float enterY;
    private final VerticalGridView mGrid;
    private final RowAdapter mAdapter;
    private final Runnable mOnRemoved;
    private View mFocus;

    DialogPanel(ViewGroup view, int id, float scrim, float enterX, float enterY, VerticalGridView grid, RowAdapter adapter, Runnable onRemoved) {
        this.view = view;
        this.id = id;
        this.scrim = scrim;
        this.enterX = enterX;
        this.enterY = enterY;
        mGrid = grid;
        mAdapter = adapter;
        mOnRemoved = onRemoved;
    }

    /** Remembers the focused view while a nested panel covers this one. */
    public void saveFocus() {
        mFocus = view.findFocus();
    }

    /** Gives focus back to the view that had it, or to the list on the first show. */
    public void requestFocus() {
        if (mFocus == null || !ViewCompat.isAttachedToWindow(mFocus) || !mFocus.requestFocus()) {
            mGrid.requestFocus();
        }
    }

    /** Binds the rows again: an option in a nested panel may have changed what they show. */
    public void refresh() {
        if (mGrid.getAdapter() == mAdapter) {
            mAdapter.refresh();
        }
    }

    /** The panel left the stack. */
    public void removed() {
        if (mOnRemoved != null) {
            mOnRemoved.run();
        }
    }
}
