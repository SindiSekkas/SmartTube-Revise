package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.view.KeyEvent;
import android.view.View;

import androidx.leanback.widget.BaseGridView;
import androidx.leanback.widget.HorizontalGridView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

/**
 * Scrolling shared by the rows and grids of the Browse screen.
 */
final class Grids {
    private Grids() {
    }

    /**
     * Keeps the focused item where the first one sits (the left edge of a row, the top of a grid),
     * so the eye stays in one place while the content slides under it. The last items stop at the far
     * edge instead of leaving it empty. Set the grid's padding first: the first item rests on it.
     */
    static void alignToStart(BaseGridView grid) {
        grid.setWindowAlignment(BaseGridView.WINDOW_ALIGN_BOTH_EDGE);
        grid.setWindowAlignmentOffset(grid instanceof HorizontalGridView ? grid.getPaddingLeft() : grid.getPaddingTop());
        grid.setWindowAlignmentOffsetPercent(BaseGridView.WINDOW_ALIGN_OFFSET_PERCENT_DISABLED);
        grid.setItemAlignmentOffset(0);
        grid.setItemAlignmentOffsetPercent(0);
        // A focused card grows past its own bounds; the pane's parent still clips the pane itself.
        grid.setClipChildren(false);
        grid.setClipToPadding(false);

        // A synced card (watch progress, title) must not blink through a cross-fade.
        RecyclerView.ItemAnimator animator = grid.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }
    }

    /**
     * Lets Up leave a vertical grid from its first row, towards whatever sits above it (the top bar,
     * the channels row). Leanback keeps the focus inside unless the grid was inflated with focusOutFront.
     */
    static void exitUpFromFirstRow(BaseGridView grid, int columns) {
        grid.setOnKeyInterceptListener(event -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN || event.getKeyCode() != KeyEvent.KEYCODE_DPAD_UP
                    || grid.getSelectedPosition() >= columns) {
                return false;
            }

            View focused = grid.findFocus();
            View next = focused != null ? grid.getParent().focusSearch(focused, View.FOCUS_UP) : null;
            return next != null && next.requestFocus();
        });
    }

    /**
     * Stops scrolling while items are added or replaced, so the cards don't jump; unfreezing
     * scrolls back to the selection.
     */
    static void freeze(BaseGridView grid, boolean freeze) {
        grid.setScrollEnabled(!freeze);
        grid.setAnimateChildLayout(!freeze);
    }
}
