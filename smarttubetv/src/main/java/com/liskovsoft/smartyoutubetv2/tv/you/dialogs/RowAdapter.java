package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.graphics.Rect;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a list of {@link Row}s. The view type of a row is its layout.
 */
public final class RowAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    /** Room for the focus ring that every row view keeps around its shape, dp. */
    private static final int RING_ROOM = 5;
    private static final int MAX_RECYCLED = 20;
    private final List<Row> mRows = new ArrayList<>();

    /** Sets the adapter on the grid and keeps the gaps of its rows. */
    public void attach(VerticalGridView grid) {
        grid.setAdapter(this);
        if (grid.getItemDecorationCount() == 0) {
            grid.addItemDecoration(new Spacing(grid.getResources().getDisplayMetrics().density));
        }
    }

    public void setRows(List<Row> rows) {
        mRows.clear();
        mRows.addAll(rows);
        notifyDataSetChanged();
    }

    public void addRows(List<Row> rows) {
        int start = mRows.size();
        mRows.addAll(rows);
        notifyItemRangeInserted(start, rows.size());
    }

    public void removeRow(int position) {
        mRows.remove(position);
        notifyItemRemoved(position);
    }

    public void replaceRow(int position, Row row) {
        mRows.set(position, row);
        notifyItemChanged(position);
    }

    public Row getRow(int position) {
        return mRows.get(position);
    }

    public List<Row> getRows() {
        return new ArrayList<>(mRows);
    }

    /** Position of the row the list should open on. */
    public int getCurrentPosition() {
        for (int i = 0; i < mRows.size(); i++) {
            if (mRows.get(i).isCurrent()) {
                return i;
            }
        }

        return 0;
    }

    /** Binds every row again, keeping the views, so focus stays where it is. */
    public void refresh() {
        notifyItemRangeChanged(0, mRows.size());
    }

    @Override
    public int getItemCount() {
        return mRows.size();
    }

    @Override
    public int getItemViewType(int position) {
        return mRows.get(position).getLayout();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int layout) {
        if (parent instanceof RecyclerView) {
            // A list keeps 5 views of a kind by default, and a settings section has up to 20 rows of
            // one kind: the rest would be inflated again on every section, slow on a weak TV.
            ((RecyclerView) parent).getRecycledViewPool().setMaxRecycledViews(layout, MAX_RECYCLED);
        }

        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new RecyclerView.ViewHolder(view) {
        };
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = mRows.get(position);
        View view = holder.itemView;
        row.bind(view);

        if (view.isFocusable()) {
            view.setOnClickListener(row::onClick);
            view.setOnLongClickListener(row::onLongClick);
        }
    }

    private static final class Spacing extends RecyclerView.ItemDecoration {
        private final float mDensity;

        Spacing(float density) {
            mDensity = density;
        }

        @Override
        public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            int position = parent.getChildAdapterPosition(view);
            RecyclerView.Adapter<?> adapter = parent.getAdapter();

            if (position > 0 && adapter instanceof RowAdapter && position < adapter.getItemCount()) {
                // Neighbouring views overlap by their ring room when the gap is smaller than it.
                outRect.top = Math.round((((RowAdapter) adapter).getRow(position).getGap() - RING_ROOM * 2) * mDensity);
            }
        }
    }
}
