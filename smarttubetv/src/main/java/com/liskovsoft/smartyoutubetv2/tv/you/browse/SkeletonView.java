package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Loading state of States.dc.html: grey placeholders the size of the cards, standing exactly where the
 * cards of the section will appear, and no spinner.
 */
public class SkeletonView extends LinearLayout {
    private static final int ROWS = 2;
    /** Widths of the title and meta bars, alternating from card to card. */
    private static final float[][] BARS = {{0.86f, 0.52f}, {0.74f, 0.44f}};

    public SkeletonView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
    }

    /** Lays the placeholders out like the panes do for a section of this type. */
    void build(int sectionType, boolean heading, int rowGap) {
        removeAllViews();

        Context context = getContext();
        Resources res = getResources();
        boolean rows = sectionType == BrowseSection.TYPE_ROW;
        boolean shorts = sectionType == BrowseSection.TYPE_SHORTS_GRID;
        int ring = YouViews.dp(context, 5);
        // The cards' own ring space above the thumbnail is left out of the placeholders.
        int cardHeight = VideoCardPresenter.fullHeight(context, shorts) - ring;

        setPadding(0, res.getDimensionPixelSize(rows ? R.dimen.you_browse_rows_top : R.dimen.you_browse_grid_top) + (rows ? 0 : ring), 0, 0);

        if (heading) {
            LayoutInflater.from(context).inflate(R.layout.you_browse_heading, this, true);
        }

        for (int i = 0; i < ROWS; i++) {
            int gap = i == 0 ? 0 : rows ? rowGap : res.getDimensionPixelSize(R.dimen.you_browse_grid_gap) + ring;

            if (rows) {
                View label = labelSpace(context);
                LayoutParams labelParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                labelParams.topMargin = gap;
                addView(label, labelParams);
                gap = res.getDimensionPixelSize(R.dimen.you_browse_label_gap) + ring;
            }

            LayoutParams cardsParams = new LayoutParams(LayoutParams.MATCH_PARENT, cardHeight);
            cardsParams.topMargin = gap;
            addView(cardRow(context, shorts), cardsParams);
        }
    }

    /** Takes the height of a row label without drawing anything. */
    private static View labelSpace(Context context) {
        YouText label = new YouText(context);
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, context.getResources().getDimension(R.dimen.you_text_card_title));
        label.setFace(YouFonts.BODY_SEMIBOLD);
        return label;
    }

    private static View cardRow(Context context, boolean shorts) {
        Resources res = context.getResources();
        int count = shorts ? 6 : 4;
        int width = shorts ? res.getDimensionPixelSize(R.dimen.you_browse_shorts_width) - YouViews.dp(context, 10)
                : res.getDimensionPixelSize(R.dimen.you_card_width);
        int thumbHeight = shorts ? res.getDimensionPixelSize(R.dimen.you_browse_shorts_thumb_height)
                : res.getDimensionPixelSize(R.dimen.you_card_thumb_height);
        int raised = ContextCompat.getColor(context, R.color.you_card_raised);
        int card = ContextCompat.getColor(context, R.color.you_card);

        LinearLayout row = new LinearLayout(context);
        row.setPadding(YouViews.dp(context, 56), 0, 0, 0);

        for (int i = 0; i < count; i++) {
            LinearLayout placeholder = new LinearLayout(context);
            placeholder.setOrientation(VERTICAL);
            float[] bars = BARS[i % BARS.length];

            placeholder.addView(block(context, raised, res.getDimension(R.dimen.you_radius_thumb)), new LayoutParams(width, thumbHeight));
            placeholder.addView(block(context, raised, YouViews.dp(context, 4)), bar(context, width * bars[0], 11, 9));
            placeholder.addView(block(context, card, YouViews.dp(context, 4)), bar(context, width * bars[1], 9, 7));

            LayoutParams params = new LayoutParams(width, LayoutParams.MATCH_PARENT);
            params.leftMargin = i == 0 ? 0 : res.getDimensionPixelSize(R.dimen.you_card_gap);
            row.addView(placeholder, params);
        }

        return row;
    }

    private static View block(Context context, int color, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius);
        View view = new View(context);
        view.setBackground(shape);
        return view;
    }

    private static LayoutParams bar(Context context, float width, float heightDp, float topDp) {
        LayoutParams params = new LayoutParams(Math.round(width), YouViews.dp(context, heightDp));
        params.topMargin = YouViews.dp(context, topDp);
        return params;
    }
}
