package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Row sections (Home, Music, playlists as rows...): labelled rows of four cards across, Main.dc.html.
 * On Home the first row also carries the "What shall we watch?" heading, so it scrolls away with it.
 * Small groups with the same title are merged into one row, as before the redesign.
 */
@SuppressLint("ViewConstructor")
final class RowsPane extends VerticalGridView implements VideoSection {
    private static final int CARD_POOL_SIZE = 24;
    private final VideoGroupPresenter mPresenter;
    private final ArrayObjectAdapter mRows = new ArrayObjectAdapter(new RowPresenter());
    private final Map<Integer, VideoGroupObjectAdapter> mAdapters = new HashMap<>();
    private final PresenterSelector mCards;
    private final Presenter mShortsCards;
    // Rows share their card views and view types, so a card scrolled out of one row is reused by the next.
    private final RecyclerView.RecycledViewPool mCardPool = new RecyclerView.RecycledViewPool();
    private final ArrayList<Presenter> mCardTypes = new ArrayList<>();
    private boolean mHeading;
    private int mPendingPosition = -1;

    RowsPane(Context context, VideoGroupPresenter presenter) {
        super(context);
        mPresenter = presenter;
        mCards = new CardSelector(presenter, this::onCardFocused);
        mShortsCards = new VideoCardPresenter(true, presenter, this::onCardFocused);

        Resources res = getResources();
        setPadding(0, res.getDimensionPixelSize(R.dimen.you_browse_rows_top), 0, res.getDimensionPixelSize(R.dimen.you_browse_rows_top));
        Grids.alignToStart(this);
        Grids.exitUpFromFirstRow(this, 1);
        // Rows appear in place of the loading placeholders: no fading in on top of them.
        setItemAnimator(null);
        setAdapter(new ItemBridgeAdapter(mRows));
    }

    /**
     * Puts the Home heading above the first row and sets the space between the rows
     * (Main.dc.html and Playlists.dc.html differ here).
     */
    void setStyle(boolean heading, int rowGap) {
        mHeading = heading;
        setVerticalSpacing(rowGap);
    }

    @Override
    public void update(VideoGroup group) {
        int action = group.getAction();

        // Fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        if ((action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REPLACE) && isComputingLayout()) {
            return;
        }

        if (action == VideoGroup.ACTION_REPLACE) {
            if (group.getPosition() == -1) {
                clear();
            } else {
                removeRow(group.getId());
            }
        } else if (action == VideoGroup.ACTION_REMOVE || action == VideoGroup.ACTION_REMOVE_AUTHOR || action == VideoGroup.ACTION_SYNC) {
            VideoGroupObjectAdapter adapter = mAdapters.get(group.getId());
            if (adapter != null) {
                change(adapter, group);
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        VideoGroupObjectAdapter existing = GridFragmentHelper.findRelatedAdapter(mAdapters, group, this::freeze);

        if (existing == null) {
            addRow(group);
        } else {
            freeze(true);
            existing.add(group);
            freeze(false);
        }

        setPosition(mPendingPosition);
    }

    private void change(VideoGroupObjectAdapter adapter, VideoGroup group) {
        switch (group.getAction()) {
            case VideoGroup.ACTION_REMOVE:
                adapter.remove(group);
                break;
            case VideoGroup.ACTION_REMOVE_AUTHOR:
                adapter.removeAuthor(group);
                break;
            default:
                freeze(true);
                adapter.sync(group);
                freeze(false);
                break;
        }
    }

    private void addRow(VideoGroup group) {
        VideoGroupObjectAdapter adapter = group.isShorts()
                ? new VideoGroupObjectAdapter(group, mShortsCards) : new VideoGroupObjectAdapter(group, mCards);
        mAdapters.put(group.getId(), adapter);
        Row row = new Row(group.getTitle(), adapter, mHeading && mRows.size() == 0);

        if (group.getPosition() == -1 || group.getPosition() > mRows.size()) {
            mRows.add(row);
        } else {
            mRows.add(group.getPosition(), row);
        }
    }

    private void removeRow(int groupId) {
        VideoGroupObjectAdapter adapter = mAdapters.remove(groupId);

        for (int i = 0; i < mRows.size(); i++) {
            if (((Row) mRows.get(i)).adapter == adapter) {
                mRows.removeItems(i, 1);
                return;
            }
        }
    }

    @Override
    public int getPosition() {
        return getSelectedPosition();
    }

    @Override
    public void setPosition(int index) {
        if (index < 0) {
            return;
        }

        if (index < mRows.size()) {
            setSelectedPosition(index);
            mPendingPosition = -1;
        } else {
            mPendingPosition = index;
        }
    }

    @Override
    public void selectItem(Video item) {
        // Rows only remember the row (setPosition), as before the redesign.
    }

    @Override
    public void clear() {
        mRows.clear();
        mAdapters.clear();
        mPendingPosition = -1;
    }

    @Override
    public boolean isEmpty() {
        return mRows.size() == 0;
    }

    private void onCardFocused(Video video) {
        mPresenter.onVideoItemSelected(video);

        for (VideoGroupObjectAdapter adapter : mAdapters.values()) {
            int index = adapter.indexOf(video);

            if (index != -1) {
                int size = adapter.size();
                if (index > size - ViewUtil.ROW_SCROLL_CONTINUE_NUM) {
                    mPresenter.onScrollEnd((Video) adapter.get(size - 1));
                }
                break;
            }
        }
    }

    /** Stops the selected row from scrolling while cards are added to it. */
    private void freeze(boolean freeze) {
        RecyclerView.ViewHolder holder = findViewHolderForAdapterPosition(getSelectedPosition());

        if (holder != null) {
            Grids.freeze(holder.itemView.findViewById(R.id.you_browse_row_cards), freeze);
        }
    }

    private static final class Row {
        final String title;
        final VideoGroupObjectAdapter adapter;
        final boolean heading;
        int selected;

        Row(String title, VideoGroupObjectAdapter adapter, boolean heading) {
            this.title = title;
            this.adapter = adapter;
            this.heading = heading;
        }
    }

    private final class RowPresenter extends Presenter {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.you_browse_row, parent, false);
            RowHolder holder = new RowHolder(view);

            holder.cards.setItemSpacing(getResources().getDimensionPixelSize(R.dimen.you_browse_card_spacing));
            holder.cards.setRecycledViewPool(mCardPool);
            Grids.alignToStart(holder.cards);
            holder.bridge.setPresenterMapper(mCardTypes);
            holder.bridge.setAdapterListener(new ItemBridgeAdapter.AdapterListener() {
                @Override
                public void onAddPresenter(Presenter presenter, int type) {
                    // Enough for the cards of the rows that just scrolled away, so new rows don't inflate any.
                    mCardPool.setMaxRecycledViews(type, CARD_POOL_SIZE);
                }
            });
            holder.cards.setAdapter(holder.bridge);
            holder.cards.setOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
                @Override
                public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                    if (holder.row != null) {
                        holder.row.selected = position;
                    }
                }
            });

            return holder;
        }

        @Override
        public void onBindViewHolder(ViewHolder viewHolder, Object item) {
            RowHolder holder = (RowHolder) viewHolder;
            Row row = (Row) item;

            holder.heading.setVisibility(row.heading ? View.VISIBLE : View.GONE);
            holder.label.setText(row.title);
            holder.label.setVisibility(TextUtils.isEmpty(row.title) ? View.GONE : View.VISIBLE);
            holder.row = row;
            holder.bridge.setAdapter(row.adapter);
            holder.cards.setSelectedPosition(row.selected);
        }

        @Override
        public void onUnbindViewHolder(ViewHolder viewHolder) {
            RowHolder holder = (RowHolder) viewHolder;
            holder.row = null;
            holder.bridge.clear();
        }
    }

    private static final class RowHolder extends Presenter.ViewHolder {
        final View heading;
        final TextView label;
        final HorizontalGridView cards;
        final ItemBridgeAdapter bridge = new ItemBridgeAdapter();
        Row row;

        RowHolder(View view) {
            super(view);
            heading = view.findViewById(R.id.you_browse_row_heading);
            label = view.findViewById(R.id.you_browse_row_label);
            cards = view.findViewById(R.id.you_browse_row_cards);
        }
    }
}
