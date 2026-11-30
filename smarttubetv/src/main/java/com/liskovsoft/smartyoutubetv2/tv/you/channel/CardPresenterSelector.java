package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Picks the card for an item: channels get the channel card, everything else the video card,
 * or the vertical card in a list of Shorts.
 */
public class CardPresenterSelector extends PresenterSelector {
    private final CardPresenter mVideo;
    private final CardPresenter mChannel = new CardPresenter(R.layout.you_channel_card, false);

    /**
     * @param withoutAuthor drop the channel name from the video cards, for pages of one channel
     */
    public CardPresenterSelector(VideoGroupPresenter presenter, boolean shorts, boolean withoutAuthor) {
        mVideo = new CardPresenter(shorts ? R.layout.you_channel_short_card : R.layout.you_card_video, withoutAuthor);

        for (Presenter cardPresenter : getPresenters()) {
            ((CardPresenter) cardPresenter).setOnItemViewLongPressedListener(
                    (viewHolder, item) -> presenter.onVideoItemLongClicked((Video) item));
        }
    }

    @Override
    public Presenter getPresenter(Object item) {
        return ((Video) item).isChannel() ? mChannel : mVideo;
    }

    @Override
    public Presenter[] getPresenters() {
        return new Presenter[] {mVideo, mChannel};
    }
}
