package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.List;

/**
 * "More" popover of the top bar: the sections that don't fit as tabs, as rows in the panel style of
 * System.dc.html. Focus stays inside until a section is picked or Back closes it.
 */
final class MoreMenu {
    interface OnSectionPicked {
        void onSectionPicked(BrowseSection section);
    }

    private final LinearLayout mPanel;
    private final OnSectionPicked mOnPicked;
    private View mAnchor;

    MoreMenu(LinearLayout panel, OnSectionPicked onPicked) {
        mPanel = panel;
        mOnPicked = onPicked;
    }

    boolean isShown() {
        return mPanel.getVisibility() == View.VISIBLE;
    }

    /** Opens the menu under the "More" tab, focused on the open section if it is one of them. */
    void show(View anchor, List<BrowseSection> sections, BrowseSection selected) {
        mAnchor = anchor;
        mPanel.removeAllViews();
        View focus = null;

        for (int i = 0; i < sections.size(); i++) {
            BrowseSection section = sections.get(i);
            View row = createRow(section.getTitle(), i);
            row.setSelected(section == selected);
            row.setOnClickListener(v -> {
                hide();
                mOnPicked.onSectionPicked(section);
            });
            mPanel.addView(row);

            if (focus == null || section == selected) {
                focus = row;
            }
        }

        if (focus == null) {
            return;
        }

        keepFocusInside();
        placeUnder(anchor);
        mPanel.setVisibility(View.VISIBLE);
        mPanel.setAlpha(0);
        mPanel.setTranslationY(-YouViews.dp(mPanel.getContext(), 4));
        mPanel.animate()
                .alpha(1)
                .translationY(0)
                .setDuration(mPanel.getResources().getInteger(R.integer.you_anim_panel))
                .setInterpolator(new DecelerateInterpolator())
                .start();
        focus.requestFocus();
    }

    /** Closes the menu and gives the focus back to the "More" tab. */
    void hide() {
        if (!isShown()) {
            return;
        }

        mPanel.animate().cancel();
        mPanel.setVisibility(View.GONE);

        if (mAnchor != null) {
            mAnchor.requestFocus();
        }
    }

    private View createRow(CharSequence title, int index) {
        Context context = mPanel.getContext();
        YouText row = new YouText(context);
        int padH = YouViews.dp(context, 16);

        // 32 dp rows with 4 dp between their pills; each row carries 5 dp of ring space on both sides.
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, YouViews.dp(context, 42));
        if (index > 0) {
            params.topMargin = -YouViews.dp(context, 6);
        }
        row.setLayoutParams(params);
        row.setId(View.generateViewId());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(padH, 0, padH, 0);
        row.setSingleLine(true);
        row.setText(title);
        row.setTextSize(TypedValue.COMPLEX_UNIT_PX, context.getResources().getDimension(R.dimen.you_text_body));
        row.setTextColor(ContextCompat.getColorStateList(context, R.color.you_tab_text));
        row.setBackgroundResource(R.drawable.you_tab_bg);
        row.setFace(YouFonts.BODY_SEMIBOLD);
        row.setFocusable(true);
        return row;
    }

    private void keepFocusInside() {
        int count = mPanel.getChildCount();

        for (int i = 0; i < count; i++) {
            View row = mPanel.getChildAt(i);
            row.setNextFocusLeftId(row.getId());
            row.setNextFocusRightId(row.getId());
            row.setNextFocusUpId(i == 0 ? row.getId() : View.NO_ID);
            row.setNextFocusDownId(i == count - 1 ? row.getId() : View.NO_ID);
        }
    }

    /** Lines the row pills up with the "More" pill, 4 dp below the top bar. */
    private void placeUnder(View anchor) {
        int[] anchorAt = new int[2];
        int[] parentAt = new int[2];
        anchor.getLocationInWindow(anchorAt);
        ((View) mPanel.getParent()).getLocationInWindow(parentAt);

        int ring = YouViews.dp(anchor.getContext(), 5);
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mPanel.getLayoutParams();
        params.leftMargin = anchorAt[0] - parentAt[0] - mPanel.getPaddingLeft();
        params.topMargin = anchorAt[1] - parentAt[1] + anchor.getHeight() - ring + YouViews.dp(anchor.getContext(), 4);
        mPanel.setLayoutParams(params);
    }
}
