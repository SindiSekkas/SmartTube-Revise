package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.VideoCardView;

/**
 * Leanback presenter for the video, Shorts and channel cards of the redesigned lists.
 * Long press and the menu key open the item menu (see {@link LongClickPresenter}).
 */
public class CardPresenter extends LongClickPresenter {
    private final int mLayoutResId;
    private final boolean mWithoutAuthor;

    /**
     * @param withoutAuthor drop the channel name from the card's second line, for pages of one channel
     */
    public CardPresenter(int layoutResId, boolean withoutAuthor) {
        mLayoutResId = layoutResId;
        mWithoutAuthor = withoutAuthor;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        View view = LayoutInflater.from(parent.getContext()).inflate(mLayoutResId, parent, false);

        // Leanback lays out every column of a grid on its own, so all cards keep the height of a
        // two-line title to keep the rows straight.
        TextView title = view.findViewById(R.id.you_card_title);
        if (title != null) {
            title.setMinLines(2);
        }

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        super.onBindViewHolder(viewHolder, item);

        Video video = (Video) item;

        if (viewHolder.view instanceof VideoCardView) {
            ((VideoCardView) viewHolder.view).bind(video);
            if (mWithoutAuthor) {
                removeAuthor(viewHolder.view.findViewById(R.id.you_card_meta), video.getAuthor());
            }
        } else {
            ((ChannelCardView) viewHolder.view).bind(video);
        }
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
        super.onUnbindViewHolder(viewHolder);

        if (viewHolder.view instanceof VideoCardView) {
            ((VideoCardView) viewHolder.view).unbind();
        }
    }

    /** "Channel · 410K views · 1 week ago" → "410K views · 1 week ago", as on the channel page of the mockup. */
    private static void removeAuthor(TextView meta, String author) {
        String prefix = author + " · ";
        CharSequence text = meta.getText();

        if (!TextUtils.isEmpty(author) && text.toString().startsWith(prefix)) {
            meta.setText(text.subSequence(prefix.length(), text.length()));
        }
    }
}
