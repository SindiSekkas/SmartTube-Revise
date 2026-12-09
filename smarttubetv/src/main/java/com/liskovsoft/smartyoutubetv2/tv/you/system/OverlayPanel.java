package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.app.Dialog;
import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.Row;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.RowAdapter;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.SegmentedControl;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.ToggleView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.Arrays;
import java.util.List;

/**
 * A side panel in a window of its own, over the screen it opens from: the panels that hold more
 * than a presenter's options do (Proxy.dc.html, FilePicker.dc.html). Rows read their values when
 * they are bound, so {@link #refresh()} shows changes without moving the focus.
 */
abstract class OverlayPanel extends Dialog {
    private final RowAdapter mAdapter = new RowAdapter();
    private final VerticalGridView mGrid;

    OverlayPanel(Context context, int title) {
        super(context, R.style.you_overlay_dialog_theme);
        setContentView(R.layout.you_overlay_panel);

        View panel = findViewById(R.id.you_dialog_panel);
        YouViews.clipRound(panel, context.getResources().getDimension(R.dimen.you_radius_panel));
        ((TextView) findViewById(R.id.you_dialog_title)).setText(title);
        mGrid = findViewById(R.id.you_dialog_grid);
        mAdapter.attach(mGrid);
        YouMotion.fadeIn(findViewById(R.id.you_overlay_root));
    }

    /** Puts the rows in the panel, with the focus on the row at {@code focus}. */
    void setRows(List<Row> rows, int focus) {
        // Gaps of PlayerPanel.dc.html: 4 dp between alike rows, 13 dp between groups.
        for (int i = 1; i < rows.size(); i++) {
            rows.get(i).setGap(rows.get(i - 1).getLayout() == rows.get(i).getLayout() ? 4 : 13);
        }

        mAdapter.setRows(rows);
        mGrid.setSelectedPosition(focus);
        mGrid.requestFocus();
    }

    void refresh() {
        mAdapter.refresh();
    }

    int getRowCount() {
        return mAdapter.getItemCount();
    }

    interface Text {
        CharSequence get();
    }

    interface Choice {
        void onChoice(int index);
    }

    /** A row with a title, an optional line under it and a value on the right; a chevron if it opens something. */
    static Row button(Text title, Text desc, Text value, boolean chevron, Runnable onClick) {
        return new Row() {
            @Override
            public int getLayout() {
                return R.layout.you_dialog_row_button;
            }

            @Override
            public void bind(View view) {
                ((TextView) view.findViewById(R.id.you_dialog_title)).setText(title.get());
                setOptional(view.findViewById(R.id.you_dialog_desc), desc != null ? desc.get() : null);
                setOptional(view.findViewById(R.id.you_dialog_value), value != null ? value.get() : null);
                ImageView end = view.findViewById(R.id.you_dialog_end);
                end.setVisibility(chevron ? View.VISIBLE : View.GONE);
                end.setImageResource(R.drawable.you_ic_chevron_right);
                end.setColorFilter(ContextCompat.getColor(view.getContext(), R.color.you_text_caption));
            }

            @Override
            public void onClick(View view) {
                onClick.run();
            }
        };
    }

    static Row toggle(Text title, Text desc, ToggleState checked, Runnable onClick) {
        return new Row() {
            @Override
            public int getLayout() {
                return R.layout.you_dialog_row_toggle;
            }

            @Override
            public void bind(View view) {
                ((TextView) view.findViewById(R.id.you_dialog_title)).setText(title.get());
                setOptional(view.findViewById(R.id.you_dialog_desc), desc != null ? desc.get() : null);
                ((ToggleView) view.findViewById(R.id.you_dialog_toggle)).setChecked(checked.isChecked(), false);
            }

            @Override
            public void onClick(View view) {
                onClick.run();
                ((ToggleView) view.findViewById(R.id.you_dialog_toggle)).setChecked(checked.isChecked(), true);
            }
        };
    }

    interface ToggleState {
        boolean isChecked();
    }

    /** A few short choices side by side; {@code selected} is read on every bind. */
    static Row segments(CharSequence[] titles, Selected selected, Choice onChoice) {
        return new Row() {
            @Override
            public int getLayout() {
                return R.layout.you_dialog_row_segments;
            }

            @Override
            public void bind(View view) {
                SegmentedControl control = view.findViewById(R.id.you_dialog_segments);
                control.setSegments(Arrays.asList(titles), true, true);
                control.select(selected.get());
                control.setListener(index -> {
                    control.select(index);
                    onChoice.onChoice(index);
                });
            }
        };
    }

    interface Selected {
        int get();
    }

    private static void setOptional(TextView view, CharSequence text) {
        view.setText(text);
        view.setVisibility(TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
    }
}
