package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import androidx.leanback.widget.BaseGridView;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;

/**
 * Connects a leanback grid or row of videos to its presenter: clicks, selection, and asking for
 * the next page once the selection comes near the end of the list.
 */
public class CardGrid {
    private final ItemBridgeAdapter mBridge = new ItemBridgeAdapter();
    private ObjectAdapter mAdapter;
    private int mPagingDistance;

    public CardGrid(BaseGridView grid, VideoGroupPresenter presenter) {
        mBridge.setAdapterListener(new ItemBridgeAdapter.AdapterListener() {
            @Override
            public void onBind(ItemBridgeAdapter.ViewHolder viewHolder) {
                viewHolder.itemView.setOnClickListener(v -> presenter.onVideoItemClicked((Video) viewHolder.getItem()));
            }
        });

        grid.setAdapter(mBridge);
        grid.setOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                if (child == null || mAdapter == null) {
                    return;
                }

                presenter.onVideoItemSelected((Video) ((ItemBridgeAdapter.ViewHolder) child).getItem());

                int size = mAdapter.size();
                if (position > size - mPagingDistance) {
                    presenter.onScrollEnd((Video) mAdapter.get(size - 1));
                }
            }
        });
    }

    public void setAdapter(ObjectAdapter adapter, int pagingDistance) {
        mAdapter = adapter;
        mPagingDistance = pagingDistance;
        mBridge.setAdapter(adapter);
    }

    public ObjectAdapter getAdapter() {
        return mAdapter;
    }
}
