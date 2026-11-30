package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.MaxControlsVideoPlayerGlue;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFormat;

/**
 * Title block in the top-left corner of the player overlay (Player.dc.html, Live.dc.html).
 * Binds to the player glue, which knows the video, its title and the channel picture.
 */
public class PlayerTitlePresenter extends Presenter {
    private static final String META_DELIMITER = " · ";

    public static class ViewHolder extends Presenter.ViewHolder {
        final View mLiveBadge;
        final View mAvatar;
        final TextView mLead;
        final TextView mInfo;
        final TextView mTitle;
        final View mLiveChannel;
        final View mLiveAvatar;
        final TextView mLiveChannelName;
        CharSequence mChannel;

        ViewHolder(View view) {
            super(view);
            mLiveBadge = view.findViewById(R.id.you_player_live_badge);
            mAvatar = view.findViewById(R.id.you_player_avatar);
            mLead = view.findViewById(R.id.you_player_title_lead);
            mInfo = view.findViewById(R.id.you_player_title_info);
            mTitle = view.findViewById(R.id.you_player_title_text);
            mLiveChannel = view.findViewById(R.id.you_player_live_channel);
            mLiveAvatar = view.findViewById(R.id.you_player_live_avatar);
            mLiveChannelName = view.findViewById(R.id.you_player_live_channel_name);
        }

        /** Shows the channel picture as soon as it is known, without rebinding the whole row. */
        public void setChannelIcon(String iconUrl) {
            ChannelAvatar.bind(mAvatar, mChannel, iconUrl);
            ChannelAvatar.bind(mLiveAvatar, mChannel, iconUrl);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.you_player_title, parent, false));
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        ViewHolder vh = (ViewHolder) viewHolder;
        MaxControlsVideoPlayerGlue<?> glue = (MaxControlsVideoPlayerGlue<?>) item;
        Video video = glue.getVideo();

        vh.mTitle.setText(glue.getTitle());

        CharSequence channel = video != null ? video.getAuthor() : null;
        String meta = videoMeta(video);
        boolean live = video != null && video.isLive;
        vh.mChannel = channel;

        if (live) {
            // LIVE · 2 418 watching · started 1 h ago, and the channel under the title
            int split = meta.indexOf(META_DELIMITER);
            vh.mLead.setText(split > 0 ? meta.substring(0, split) : meta);
            vh.mInfo.setText(split > 0 ? meta.substring(split + 1).trim() : "");
            vh.mLiveChannelName.setText(channel);
        } else {
            vh.mLead.setText(channel);
            vh.mInfo.setText(meta);
        }

        vh.mLiveBadge.setVisibility(live ? View.VISIBLE : View.GONE);
        vh.mAvatar.setVisibility(!live && !TextUtils.isEmpty(channel) ? View.VISIBLE : View.GONE);
        vh.mLiveChannel.setVisibility(live && !TextUtils.isEmpty(channel) ? View.VISIBLE : View.GONE);
        vh.setChannelIcon(glue.getChannelIconUrl());
    }

    @Override
    public void onUnbindViewHolder(Presenter.ViewHolder viewHolder) {
    }

    /** "Channel · 410K views · 1 week ago" → "410K views · 1 week ago". */
    static String videoMeta(Video video) {
        if (video == null) {
            return "";
        }

        String meta = YouFormat.meta(video.getSecondTitleFull()).toString();
        String channel = video.getAuthor();
        if (TextUtils.isEmpty(channel) || !meta.startsWith(channel)) {
            return meta;
        }

        String rest = meta.substring(channel.length()).trim();
        return rest.startsWith("·") ? rest.substring(1).trim() : rest;
    }
}
