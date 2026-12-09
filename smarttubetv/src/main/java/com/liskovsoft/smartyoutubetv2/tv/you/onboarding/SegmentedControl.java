package com.liskovsoft.smartyoutubetv2.tv.you.onboarding;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.ArrayList;

/**
 * Pill-shaped choice of a few options (the language and quality pickers of Welcome.dc.html).
 * OK selects the focused segment. Entering the control with the D-pad lands on the selected segment.
 */
public class SegmentedControl extends LinearLayout {
    public interface OnSelectListener {
        void onSelect(int index);
    }

    private OnSelectListener mListener;
    private int mSelected = -1;
    private int mReselectable = -1;

    public SegmentedControl(Context context) {
        super(context);
    }

    public SegmentedControl(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        setOrientation(HORIZONTAL);
        setBackgroundResource(R.drawable.you_onboarding_track);
    }

    public void setOptions(CharSequence[] titles, int selected) {
        removeAllViews();

        for (int i = 0; i < titles.length; i++) {
            addView(createSegment(titles[i], i));
        }

        mSelected = -1;
        setSelection(selected);
    }

    public void setOnSelectListener(OnSelectListener listener) {
        mListener = listener;
    }

    /** OK on this segment reaches the listener even when it's already selected (it opens a choice of its own). */
    public void setReselectable(int index) {
        mReselectable = index;
    }

    /** Renames a segment in place, so the focus stays on it. */
    public void setOptionTitle(int index, CharSequence title) {
        ((YouText) getChildAt(index)).setText(title);
    }

    public void setSelection(int index) {
        if (index == mSelected) {
            return;
        }

        for (int i = 0; i < getChildCount(); i++) {
            YouText segment = (YouText) getChildAt(i);
            segment.setSelected(i == index);
            segment.setFace(i == index ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);
        }

        mSelected = index;
    }

    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        if (hasFocus() || mSelected < 0) {
            super.addFocusables(views, direction, focusableMode);
        } else {
            views.add(getChildAt(mSelected));
        }
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        return mSelected >= 0 ? getChildAt(mSelected).requestFocus(direction, previouslyFocusedRect)
                : super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    private YouText createSegment(CharSequence title, int index) {
        YouText segment = new YouText(getContext());
        LayoutParams lp = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        if (index > 0) {
            // Segments are 3 dp apart and each carries 3 dp of ring space on both sides.
            lp.setMarginStart(-YouViews.dp(getContext(), 3));
        }
        segment.setLayoutParams(lp);
        segment.setGravity(Gravity.CENTER);
        segment.setMaxLines(1);
        segment.setText(title);
        segment.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        segment.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.you_tab_text));
        segment.setBackgroundResource(R.drawable.you_onboarding_segment);
        segment.setFocusable(true);
        segment.setOnClickListener(v -> {
            boolean changed = index != mSelected || index == mReselectable;
            setSelection(index);
            if (changed && mListener != null) {
                mListener.onSelect(index);
            }
        });
        return segment;
    }
}
