package com.liskovsoft.smartyoutubetv2.tv.you.search;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.leanback.widget.HorizontalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;
import com.liskovsoft.smartyoutubetv2.tv.you.channel.CardGrid;
import com.liskovsoft.smartyoutubetv2.tv.you.channel.CardPresenterSelector;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Search results, a row of cards per group SearchPresenter sends. The first row is titled "Found" as
 * in Search.dc.html, the others carry their own titles (Shorts, People also watched…).
 */
public class SearchResultsAdapter extends RecyclerView.Adapter<SearchResultsAdapter.RowHolder> {
    private final List<VideoGroupObjectAdapter> mRows = new ArrayList<>();
    private final Map<Integer, VideoGroupObjectAdapter> mRowsById = new HashMap<>();
    private final VideoGroupPresenter mPresenter;
    private final CardPresenterSelector mCards;
    private final CardPresenterSelector mShortCards;

    static class RowHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final CardGrid cards;

        RowHolder(View view, VideoGroupPresenter presenter) {
            super(view);
            title = view.findViewById(R.id.you_search_row_title);
            HorizontalGridView grid = view.findViewById(R.id.you_search_row_cards);
            grid.setHorizontalSpacing(YouViews.dp(view.getContext(), 6));
            cards = new CardGrid(grid, presenter);
        }
    }

    public SearchResultsAdapter(VideoGroupPresenter presenter) {
        mPresenter = presenter;
        mCards = new CardPresenterSelector(presenter, false, false);
        mShortCards = new CardPresenterSelector(presenter, true, false);
    }

    /** Same rules as the old result rows: a known group grows, a new one adds a row, REPLACE starts over. */
    public void update(VideoGroup group) {
        int action = group.getAction();
        VideoGroupObjectAdapter row = mRowsById.get(group.getId());

        if (action == VideoGroup.ACTION_REPLACE) {
            clear();
            row = null;
        } else if (action == VideoGroup.ACTION_SYNC) {
            if (row != null) {
                row.sync(group);
            }
            return;
        } else if (action == VideoGroup.ACTION_REMOVE) {
            if (row != null) {
                row.remove(group);
            }
            return;
        } else if (action == VideoGroup.ACTION_REMOVE_AUTHOR) {
            if (row != null) {
                row.removeAuthor(group);
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        if (row != null) {
            row.add(group);
            return;
        }

        row = new VideoGroupObjectAdapter(group, group.isShorts() ? mShortCards : mCards);
        mRowsById.put(group.getId(), row);
        mRows.add(row);
        notifyItemInserted(mRows.size() - 1);
    }

    public void clear() {
        int count = mRows.size();
        mRows.clear();
        mRowsById.clear();
        notifyItemRangeRemoved(0, count);
    }

    public boolean isEmpty() {
        return mRows.isEmpty();
    }

    @NonNull
    @Override
    public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new RowHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.you_search_row, parent, false), mPresenter);
    }

    @Override
    public void onBindViewHolder(@NonNull RowHolder holder, int position) {
        VideoGroupObjectAdapter row = mRows.get(position);
        String title = position == 0 ?
                holder.itemView.getContext().getString(R.string.you_search_found) : row.getAllGroups().get(0).getTitle();

        holder.title.setText(title);
        holder.title.setVisibility(TextUtils.isEmpty(title) ? View.GONE : View.VISIBLE);
        holder.cards.setAdapter(row, ViewUtil.ROW_SCROLL_CONTINUE_NUM);
    }

    @Override
    public int getItemCount() {
        return mRows.size();
    }
}
