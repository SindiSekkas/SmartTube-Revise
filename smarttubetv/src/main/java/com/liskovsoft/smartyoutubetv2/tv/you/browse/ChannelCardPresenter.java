package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFocus;

/**
 * Channel in the Channels section: the avatar in a circle with the name under it and an accent dot
 * when there are new videos. Until the picture arrives, or when there is none, the circle shows the
 * initials in the channel's tint, as Channel.dc.html does.
 */
final class ChannelCardPresenter extends CardPresenter {
    ChannelCardPresenter(VideoGroupPresenter presenter, OnCardFocused onFocused) {
        super(presenter, onFocused);
    }

    @Override
    protected View createView(ViewGroup parent) {
        View card = LayoutInflater.from(parent.getContext()).inflate(R.layout.you_browse_card_channel, parent, false);
        card.findViewById(R.id.you_browse_channel_initials).setBackground(YouDrawables.oval(0));
        YouFocus.scaleFromTop(card);
        return card;
    }

    @Override
    protected void bind(View card, Video video) {
        String name = video.getTitle();
        int[] tint = YouDrawables.tintFor(card.getContext(), name);
        TextView initials = card.findViewById(R.id.you_browse_channel_initials);

        ((GradientDrawable) initials.getBackground()).setColor(tint[0]);
        initials.setTextColor(tint[1]);
        initials.setText(initials(name));
        ((TextView) card.findViewById(R.id.you_browse_channel_name)).setText(name);
        card.findViewById(R.id.you_browse_channel_new).setVisibility(video.hasNewContent ? View.VISIBLE : View.GONE);
        loadImage(card.findViewById(R.id.you_browse_channel_avatar), video.getCardImageUrl(), true);
        card.setContentDescription(name);
    }

    @Override
    protected void unbind(View card) {
        clearImage((ImageView) card.findViewById(R.id.you_browse_channel_avatar));
    }

    /** "Техно Гараж" → "ТГ", "Veritasium" → "V". */
    private static String initials(String name) {
        if (TextUtils.isEmpty(name)) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        for (String word : name.trim().split("\\s+")) {
            if (!word.isEmpty() && result.length() < 2) {
                result.appendCodePoint(word.codePointAt(0));
            }
        }

        return result.toString().toUpperCase();
    }
}
