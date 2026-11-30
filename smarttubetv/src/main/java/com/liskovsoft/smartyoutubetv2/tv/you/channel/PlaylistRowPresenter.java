package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter;

/**
 * Leanback presenter for the numbered rows of a playlist. Long press and the menu key open the item menu.
 */
public class PlaylistRowPresenter extends LongClickPresenter {
    public PlaylistRowPresenter(VideoGroupPresenter presenter) {
        setOnItemViewLongPressedListener((viewHolder, item) -> presenter.onVideoItemLongClicked((Video) item));
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.you_playlist_row, parent, false));
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        super.onBindViewHolder(viewHolder, item);
        Video video = (Video) item;
        ((PlaylistRowView) viewHolder.view).bind(video, video.getPositionInsideGroup() + 1);
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
        super.onUnbindViewHolder(viewHolder);
        ((PlaylistRowView) viewHolder.view).unbind();
    }
}
