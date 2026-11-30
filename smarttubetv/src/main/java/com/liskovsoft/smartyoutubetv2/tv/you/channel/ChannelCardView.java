package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFocus;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFormat;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;

/**
 * Channel result card of Search.dc.html, used wherever a list of videos holds a channel.
 */
public class ChannelCardView extends LinearLayout {
    private AvatarView mAvatar;
    private YouText mName;
    private YouText mMeta;

    public ChannelCardView(Context context) {
        super(context);
    }

    public ChannelCardView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mAvatar = findViewById(R.id.you_channel_card_avatar);
        mName = findViewById(R.id.you_channel_card_name);
        mMeta = findViewById(R.id.you_channel_card_meta);
        YouFocus.scaleFromTop(this);
    }

    public void bind(Video channel) {
        mName.setText(channel.getTitle());
        mMeta.setText(withoutHandle(YouFormat.meta(channel.getSecondTitle())));
        mAvatar.bind(channel.getTitle(), channel.getCardImageUrl());
        setContentDescription(channel.getTitle());
    }

    /** "@handle · 1.2M subscribers" → "1.2M subscribers": the card has room for the count only. */
    private static String withoutHandle(CharSequence meta) {
        StringBuilder result = new StringBuilder();

        for (String part : meta.toString().split(" · ")) {
            if (!part.startsWith("@")) {
                result.append(result.length() > 0 ? " · " : "").append(part);
            }
        }

        return result.toString();
    }
}
