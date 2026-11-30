package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.app.Activity;
import android.text.TextUtils;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextClock;
import android.widget.TextView;

import androidx.leanback.widget.BaseGridView;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Pieces shared by the channel, playlist and search pages: the top bar (you_channel_top_bar.xml)
 * and the slide that moves a page header out of the way.
 */
public final class PageChrome {
    private PageChrome() {
    }

    /** Logo and clock, plus a back chip when {@code backLabel} is given or a plain label otherwise. */
    public static void bindTopBar(View root, CharSequence backLabel, CharSequence label) {
        TextView logo = root.findViewById(R.id.you_channel_logo);
        logo.setText(TopBarView.wordmark(root.getContext()));

        TextClock clock = root.findViewById(R.id.you_channel_clock);
        clock.setTypeface(YouFonts.get(root.getContext(), YouFonts.DISPLAY));

        View back = root.findViewById(R.id.you_channel_back);
        back.setVisibility(backLabel != null ? View.VISIBLE : View.GONE);
        back.setOnClickListener(v -> ((Activity) v.getContext()).onBackPressed());
        ((TextView) root.findViewById(R.id.you_channel_back_label)).setText(backLabel);

        TextView plainLabel = root.findViewById(R.id.you_channel_top_label);
        plainLabel.setVisibility(label != null ? View.VISIBLE : View.GONE);
        plainLabel.setText(label);
    }

    /** The section the item was opened from ("Subscriptions"), "Search", or just "Back". */
    public static CharSequence backLabel(View root, Video item) {
        if (item != null && item.getGroup() != null && item.getGroup().getSection() != null
                && !TextUtils.isEmpty(item.getGroup().getSection().getTitle())) {
            return item.getGroup().getSection().getTitle();
        }

        return root.getContext().getString(item != null && item.belongsToSearch() ? R.string.you_search : R.string.you_channel_back);
    }

    /**
     * Grid of cards in the four columns of the mockups: 16 dp between thumbnails and 28 dp between rows,
     * minus the ring space of the cards. The focused row scrolls to the top of the grid. The layout sets
     * {@code focusOutFront}, so Up from the first row can leave the grid.
     */
    public static void setupCardGrid(VerticalGridView grid) {
        grid.setHorizontalSpacing(YouViews.dp(grid.getContext(), 6));
        grid.setVerticalSpacing(YouViews.dp(grid.getContext(), 23));
        grid.setWindowAlignment(BaseGridView.WINDOW_ALIGN_BOTH_EDGE);
        grid.setWindowAlignmentOffset(0);
        grid.setWindowAlignmentOffsetPercent(0);
        grid.setItemAlignmentOffset(0);
        grid.setItemAlignmentOffsetPercent(0);
    }

    public static boolean contains(View parent, View child) {
        for (View view = child; view != null; view = view.getParent() instanceof View ? (View) view.getParent() : null) {
            if (view == parent) {
                return true;
            }
        }

        return false;
    }

    public static void slide(View view, float translationY) {
        view.animate()
                .translationY(translationY)
                .setDuration(view.getResources().getInteger(R.integer.you_anim_panel))
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }
}
