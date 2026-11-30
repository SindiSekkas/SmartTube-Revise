package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFocus;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFormat;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Playlist card of Playlists.dc.html: two layers in the playlist's tint peek above the thumbnail
 * and a panel on its right says how many videos it holds.
 */
final class PlaylistCardPresenter extends CardPresenter {
    /** The video count in badges like "236 videos" or "1 234 видео". */
    private static final Pattern COUNT = Pattern.compile("\\d[\\d.,\\s  ]*");
    /** How much of the tint's light colour goes into the front layer (the mockup's "band" colour). */
    private static final float FRONT_LAYER_LIGHTNESS = 0.15f;

    PlaylistCardPresenter(VideoGroupPresenter presenter, OnCardFocused onFocused) {
        super(presenter, onFocused);
    }

    @Override
    protected View createView(ViewGroup parent) {
        Context context = parent.getContext();
        View card = LayoutInflater.from(context).inflate(R.layout.you_browse_card_playlist, parent, false);

        YouViews.clipRound(card.findViewById(R.id.you_browse_playlist_thumb_frame),
                context.getResources().getDimension(R.dimen.you_radius_thumb));
        card.findViewById(R.id.you_browse_playlist_layer_back).setBackground(topRounded(context, 6));
        card.findViewById(R.id.you_browse_playlist_layer_front).setBackground(topRounded(context, 7));
        YouFocus.scaleFromTop(card);

        return card;
    }

    @Override
    protected void bind(View card, Video video) {
        Context context = card.getContext();
        int[] tint = YouDrawables.tintFor(context, video.getTitle());

        layer(card, R.id.you_browse_playlist_layer_back).setColor(tint[0]);
        layer(card, R.id.you_browse_playlist_layer_front).setColor(ColorUtils.blendARGB(tint[0], tint[1], FRONT_LAYER_LIGHTNESS));
        ((TextView) card.findViewById(R.id.you_browse_playlist_title)).setText(video.getTitle());
        ((TextView) card.findViewById(R.id.you_browse_playlist_meta)).setText(YouFormat.meta(video.getSecondTitle()));
        bindCount(card, video.badge);
        loadImage(card.findViewById(R.id.you_browse_playlist_thumb), video.getCardImageUrl(), false);
        card.setContentDescription(video.getTitle());
    }

    @Override
    protected void unbind(View card) {
        clearImage((ImageView) card.findViewById(R.id.you_browse_playlist_thumb));
    }

    private static void bindCount(View card, String badge) {
        View panel = card.findViewById(R.id.you_browse_playlist_count_panel);

        if (TextUtils.isEmpty(badge)) {
            panel.setVisibility(View.GONE);
            return;
        }

        TextView count = card.findViewById(R.id.you_browse_playlist_count);
        TextView label = card.findViewById(R.id.you_browse_playlist_count_label);
        Matcher number = COUNT.matcher(badge);
        panel.setVisibility(View.VISIBLE);

        if (number.find()) {
            String digits = number.group().replaceAll("\\D", "");
            int quantity = digits.length() > 9 ? Integer.MAX_VALUE : Integer.parseInt(digits);
            count.setText(number.group().trim());
            label.setText(card.getResources().getQuantityString(R.plurals.you_browse_playlist_videos, quantity));
            label.setVisibility(View.VISIBLE);
        } else {
            count.setText(badge);
            label.setVisibility(View.GONE);
        }
    }

    private static GradientDrawable layer(View card, int id) {
        return (GradientDrawable) card.findViewById(id).getBackground();
    }

    private static GradientDrawable topRounded(Context context, float radiusDp) {
        float r = YouViews.dp(context, radiusDp);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
        return shape;
    }
}
