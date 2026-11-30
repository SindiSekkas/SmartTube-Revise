package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;

/**
 * Fills {@code R.layout.you_player_avatar}: a circle in the channel's tint with its initials,
 * covered by the channel picture when there is one.
 */
final class ChannelAvatar {
    private ChannelAvatar() {
    }

    static void bind(View avatar, CharSequence name, String iconUrl) {
        Context context = avatar.getContext();
        TextView initials = avatar.findViewById(R.id.you_player_avatar_initials);
        ImageView image = avatar.findViewById(R.id.you_player_avatar_image);

        int[] tint = YouDrawables.tintFor(context, name);
        initials.setBackground(YouDrawables.oval(tint[0]));
        initials.setTextColor(tint[1]);
        initials.setText(initials(name));

        if (TextUtils.isEmpty(iconUrl)) {
            Glide.with(context.getApplicationContext()).clear(image);
            image.setImageDrawable(null);
            return;
        }

        Glide.with(context.getApplicationContext())
                .load(iconUrl)
                .circleCrop()
                .transition(DrawableTransitionOptions.withCrossFade(150))
                .into(image);
    }

    /** "Техно Гараж" → "ТГ", "dimon_pc" → "D". */
    static String initials(CharSequence name) {
        if (TextUtils.isEmpty(name)) {
            return "";
        }

        StringBuilder result = new StringBuilder();
        for (String word : name.toString().trim().split("\\s+")) {
            if (!word.isEmpty() && result.length() < 2) {
                result.appendCodePoint(word.codePointAt(0));
            }
        }
        return result.toString().toUpperCase();
    }
}
