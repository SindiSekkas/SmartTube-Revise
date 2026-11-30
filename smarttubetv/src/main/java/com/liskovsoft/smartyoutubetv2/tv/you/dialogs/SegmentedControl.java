package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.ArrayList;
import java.util.List;

/**
 * A few short choices in one dark track: quality and speed in PlayerPanel.dc.html, the cards of
 * Settings.dc.html, the tabs of Comments.dc.html. The chosen option is a lighter pill.
 *
 * <p>Each option view is 3 dp larger than its pill so the focus ring fits around it, and
 * neighbours overlap by that much, which leaves the mockup's 3 dp between the pills.
 */
public class SegmentedControl extends LinearLayout {
    private static final int RING_ROOM = 3;
    private int mSelected = -1;
    private Listener mListener;

    public interface Listener {
        void onSegmentClicked(int index);
    }

    public SegmentedControl(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
    }

    /**
     * @param fill share the width equally between the options instead of sizing each to its text
     * @param focusable let each option take focus; otherwise the parent card holds it
     */
    public void setSegments(List<CharSequence> titles, boolean fill, boolean focusable) {
        if (getChildCount() != titles.size()) {
            removeAllViews();

            for (int i = 0; i < titles.size(); i++) {
                addView(createSegment(i, fill, focusable));
            }
        }

        for (int i = 0; i < titles.size(); i++) {
            ((YouText) getChildAt(i)).setText(titles.get(i));
        }
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    public void select(int index) {
        mSelected = index;

        for (int i = 0; i < getChildCount(); i++) {
            YouText segment = (YouText) getChildAt(i);
            boolean selected = i == index;
            segment.setSelected(selected);
            segment.setTextColor(ContextCompat.getColor(getContext(), selected ? R.color.you_text : R.color.you_text_secondary));
            segment.setFace(selected ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);
        }
    }

    public int getSelectedIndex() {
        return mSelected;
    }

    /** Focus coming from outside lands on the chosen option, not on the nearest one. */
    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        View selected = getChildAt(mSelected);

        if (hasFocus() || selected == null || !selected.isFocusable()) {
            super.addFocusables(views, direction, focusableMode);
            return;
        }

        views.add(selected);
    }

    private View createSegment(int index, boolean fill, boolean focusable) {
        YouText segment = new YouText(getContext());
        int ring = YouViews.dp(getContext(), RING_ROOM);
        int padding = fill ? ring : YouViews.dp(getContext(), 11 + RING_ROOM);

        segment.setGravity(Gravity.CENTER);
        segment.setMaxLines(1);
        segment.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        segment.setBackgroundResource(R.drawable.you_dialog_segment_bg);
        segment.setPadding(padding, 0, padding, 0);
        segment.setFocusable(focusable);
        segment.setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onSegmentClicked(index);
            }
        });

        if (!fill) {
            segment.setMinWidth(YouViews.dp(getContext(), 38 + RING_ROOM * 2));
        }

        LayoutParams params = fill ? new LayoutParams(0, LayoutParams.MATCH_PARENT, 1) :
                new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT);

        if (index > 0) {
            params.leftMargin = -ring;
        }

        segment.setLayoutParams(params);

        return segment;
    }
}
