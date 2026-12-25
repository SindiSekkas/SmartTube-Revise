package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.liskovsoft.mediaserviceinterfaces.MediaItemService;
import com.liskovsoft.mediaserviceinterfaces.data.NotificationState;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFormat;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.disposables.Disposable;

/**
 * Channel header of Channel.dc.html. It shows what the data has: the name, the channel's
 * picture (initials otherwise), the handle, the subscriber count and the subscription. A channel opened
 * from a video that hasn't been loaded yet reads those details from the video page, the way the
 * video menu does before it offers to subscribe.
 */
public class ChannelHeaderView extends LinearLayout {
    private static final String TAG = ChannelHeaderView.class.getSimpleName();
    private static final String SEPARATOR = " · ";
    private AvatarView mAvatar;
    private YouText mName;
    private YouText mMeta;
    private View mSubscribe;
    private View mSubscribeIcon;
    private YouText mSubscribeLabel;
    private View mBell;
    private Video mChannel;
    private String mChannelId;
    private boolean mSubscribed;
    private Disposable mDetailsAction;
    private Disposable mSubscribeAction;

    public ChannelHeaderView(Context context) {
        super(context);
    }

    public ChannelHeaderView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mAvatar = findViewById(R.id.you_channel_avatar);
        mName = findViewById(R.id.you_channel_name);
        mMeta = findViewById(R.id.you_channel_meta);
        mSubscribe = findViewById(R.id.you_channel_subscribe);
        mSubscribeIcon = findViewById(R.id.you_channel_subscribe_icon);
        mSubscribeLabel = findViewById(R.id.you_channel_subscribe_label);
        mBell = findViewById(R.id.you_channel_bell);

        mSubscribe.setOnClickListener(v -> toggleSubscription());
        mBell.setOnClickListener(v -> showNotificationStates());
    }

    /**
     * @param channel the item the channel was opened from: a channel or one of its videos
     * @param channelId the id when there's no item, may be a handle ("@name")
     */
    public void bind(@Nullable Video channel, @Nullable String channelId) {
        if (channel != mChannel) {
            RxHelper.disposeActions(mDetailsAction);
        }

        mChannel = channel;
        mChannelId = channel != null && channel.channelId != null ? channel.channelId : channelId;

        String name = channel == null ? null : channel.isChannel() ? channel.getTitle() : channel.getAuthor();
        if (TextUtils.isEmpty(name) && Helpers.startsWith(mChannelId, "@")) {
            name = mChannelId;
        }
        mName.setText(name);
        mAvatar.bind(name, channel == null ? null : channel.isChannel() ? channel.getCardImageUrl() : channel.authorImageUrl);

        CharSequence meta = createMeta(channel);
        mMeta.setText(meta);
        mMeta.setVisibility(TextUtils.isEmpty(meta) ? GONE : VISIBLE);

        mSubscribed = channel != null && (channel.isSubscribed || channel.belongsToSubscriptions() || channel.belongsToChannelUploads());
        mSubscribe.setVisibility(mChannelId != null ? VISIBLE : GONE);
        updateButtons();

        if (channel != null && channel.hasVideo() && !channel.isSynced && !RxHelper.isAnyActionRunning(mDetailsAction)) {
            loadDetails(channel);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        RxHelper.disposeActions(mDetailsAction);
    }

    private void loadDetails(Video video) {
        mDetailsAction = YouTubeServiceManager.instance().getMediaItemService()
                .getMetadataObserve(video.videoId, video.getPlaylistId(), video.playlistIndex, video.playlistParams)
                .subscribe(
                        metadata -> {
                            video.sync(metadata);
                            if (video == mChannel) {
                                bind(video, mChannelId);
                            }
                        },
                        error -> Log.e(TAG, "loadDetails error: %s", error.getMessage())
                );
    }

    /** "@handle · 1.2M subscribers", the handle in mono. */
    private CharSequence createMeta(Video channel) {
        List<String> parts = new ArrayList<>();

        if (Helpers.startsWith(mChannelId, "@")) {
            parts.add(mChannelId);
        }

        if (channel != null && channel.isChannel()) {
            for (String part : YouFormat.meta(channel.getSecondTitle()).toString().split(" · ")) {
                if (!part.isEmpty() && !parts.contains(part)) {
                    parts.add(part);
                }
            }
        } else if (channel != null && !TextUtils.isEmpty(channel.subscriberCount)) {
            parts.add(channel.subscriberCount);
        }

        SpannableStringBuilder text = new SpannableStringBuilder();

        for (String part : parts) {
            if (text.length() > 0) {
                text.append(SEPARATOR);
            }

            int start = text.length();
            text.append(part);

            if (part.startsWith("@")) {
                int end = text.length();
                text.setSpan(new FaceSpan(YouFonts.get(getContext(), YouFonts.MONO)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text.setSpan(new AbsoluteSizeSpan(10, true), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(getContext(), R.color.you_text_secondary)),
                        start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }

        return text;
    }

    private void updateButtons() {
        mSubscribeIcon.setVisibility(mSubscribed ? VISIBLE : GONE);
        mSubscribeLabel.setText(mSubscribed ? R.string.you_channel_subscribed : R.string.you_channel_subscribe);
        mBell.setVisibility(mSubscribed && mChannel != null && mChannel.notificationStates != null ? VISIBLE : GONE);
    }

    /** The same call the video menu makes. */
    private void toggleSubscription() {
        MediaItemService service = YouTubeServiceManager.instance().getMediaItemService();
        RxHelper.disposeActions(mSubscribeAction);
        mSubscribeAction = RxHelper.execute(mSubscribed ? service.unsubscribeObserve(mChannelId) : service.subscribeObserve(mChannelId));

        mSubscribed = !mSubscribed;
        if (mChannel != null) {
            mChannel.isSubscribed = mSubscribed;
        }

        MessageHelpers.showMessage(getContext(), mSubscribed ? R.string.subscribed_to_channel : R.string.unsubscribed_from_channel);
        updateButtons();
    }

    /** The notification choice the player offers on its subscribe button. */
    private void showNotificationStates() {
        if (mChannel == null || mChannel.notificationStates == null) {
            return;
        }

        AppDialogPresenter dialog = AppDialogPresenter.instance(getContext());
        List<OptionItem> options = new ArrayList<>();

        for (NotificationState state : mChannel.notificationStates) {
            options.add(UiOptionItem.from(state.getTitle(), option -> {
                if (option.isSelected()) {
                    MediaServiceManager.instance().setNotificationState(state,
                            error -> MessageHelpers.showMessage(getContext(), error.getLocalizedMessage()));
                }
            }, state.isSelected()));
        }

        dialog.appendRadioCategory(getContext().getString(R.string.header_notifications), options);
        dialog.showDialog(getContext().getString(R.string.header_notifications));
    }
}
