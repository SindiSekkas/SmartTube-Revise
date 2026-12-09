package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other;

import android.content.Context;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import androidx.leanback.media.PlaybackGlueHost;
import androidx.leanback.media.PlayerAdapter;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.PlaybackControlsRow.MultiAction;
import androidx.leanback.widget.PlaybackRowPresenter;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.MaxControlsVideoPlayerGlue;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.widget.OnActionLongClickedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.AFRAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ActionHelpers;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ChannelAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ChatAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ClosedCaptioningAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ContentBlockAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.FlipAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.HighQualityAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.RotateAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ScreenDimmingAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SeekIntervalAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ShareAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SoundOffAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoInfoAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PipAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PlaybackQueueAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PlaylistAddAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PlaybackModeAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SearchAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SubscribeAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.TwoStateAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ThumbsDownAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ThumbsUpAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoSpeedAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoStatsAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoZoomAction;
import com.liskovsoft.smartyoutubetv2.tv.you.player.PlayerQualityLabel;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Creates the player actions and arranges them the way Player.dc.html, Live.dc.html and
 * Shorts.dc.html show them: a few controls on screen (primary actions on the left, secondary on the
 * right) and every other enabled action behind "More". Which actions exist is still decided by
 * {@link PlayerTweaksData#isPlayerButtonEnabled(int)}.
 *
 * Note that the superclass, PlaybackTransportControlGlue, manages the playback controls row.
 */
public class VideoPlayerGlue extends MaxControlsVideoPlayerGlue<PlayerAdapter> implements OnActionLongClickedListener {
    private static final long TEN_SECONDS = TimeUnit.SECONDS.toMillis(10);
    /** How far behind the edge "Go live" starts playing, the same buffer the official app keeps. */
    private static final long LIVE_BUFFER_MS = 15_000;
    private static final String TAG = VideoPlayerGlue.class.getSimpleName();
    private static final int LAYOUT_REGULAR = 0;
    private static final int LAYOUT_LIVE = 1;
    private static final int LAYOUT_SHORTS = 2;
    private final PlaybackControlsRow.SkipPreviousAction mSkipPreviousAction;
    private final PlaybackControlsRow.SkipNextAction mSkipNextAction;
    private final Action mFastForwardAction;
    private final Action mRewindAction;
    private final Action mMoreAction;
    private final Action mGoLiveAction;
    private final Action mDivider = new Action(R.id.you_player_divider);
    private Action mPlayPauseAction;
    private final Map<Integer, Action> mActions = new HashMap<>();
    /** Optional actions in the order of the "More" menu, with the setting that enables each. */
    private final Map<Action, Integer> mOptionalActions = new LinkedHashMap<>();
    private final List<Action> mLeftActions = new ArrayList<>();
    private final List<Action> mRightActions = new ArrayList<>();
    private final List<Action> mMoreActions = new ArrayList<>();
    private final OnActionClickedListener mActionListener;
    private final PlayerTweaksData mPlayerTweaksData;
    private final GeneralData mGeneralData;
    private int mPreviousAction = KeyEvent.ACTION_UP;
    private int mLayout = LAYOUT_REGULAR;

    public VideoPlayerGlue(
            Context context,
            PlayerAdapter playerAdapter,
            OnActionClickedListener actionListener) {
        super(context, playerAdapter);

        mPlayerTweaksData = PlayerTweaksData.instance(getContext());
        mGeneralData = GeneralData.instance(getContext());

        mActionListener = actionListener;

        mSkipPreviousAction = new PlaybackControlsRow.SkipPreviousAction(context);
        mSkipNextAction = new PlaybackControlsRow.SkipNextAction(context);
        // Plain actions, not Leanback's rewind/fast forward: those take the media keys,
        // which keep scrubbing the seek bar instead of jumping 10 seconds
        mFastForwardAction = new Action(R.id.lb_control_fast_forward, context.getString(R.string.you_player_forward));
        mRewindAction = new Action(R.id.lb_control_fast_rewind, context.getString(R.string.you_player_replay));
        mMoreAction = new Action(R.id.you_player_action_more, context.getString(R.string.you_player_more));
        mGoLiveAction = new Action(R.id.you_player_action_go_live, context.getString(R.string.you_player_go_live));

        ThumbsUpAction thumbsUpAction = new ThumbsUpAction(context);
        ThumbsDownAction thumbsDownAction = new ThumbsDownAction(context);
        thumbsUpAction.setBoundAction(thumbsDownAction);
        thumbsDownAction.setBoundAction(thumbsUpAction);
        putAction(thumbsUpAction);
        putAction(thumbsDownAction);

        putAction(new HighQualityAction(context));
        putAction(new PlaybackModeAction(context));
        putAction(new ChannelAction(context));
        putAction(new ClosedCaptioningAction(context));
        putAction(new PlaylistAddAction(context));
        putAction(new SubscribeAction(context));
        putAction(new VideoInfoAction(context));
        putAction(new VideoSpeedAction(context));
        putAction(new VideoStatsAction(context));
        putAction(new SearchAction(context));
        putAction(new PipAction(context));
        putAction(new AFRAction(context));
        putAction(new ScreenDimmingAction(context));
        putAction(new ChatAction(context));
        putAction(new PlaybackQueueAction(context));
        putAction(new ContentBlockAction(context));
        putAction(new ShareAction(context));
        putAction(new SeekIntervalAction(context));
        putAction(new VideoZoomAction(context));
        putAction(new RotateAction(context));
        putAction(new FlipAction(context));
        putAction(new SoundOffAction(context));
        // PlayerAudio.dc.html: shown only for a video with a choice, see setButtonLabel()
        putAction(new Action(R.id.action_audio_track, context.getString(R.string.you_player_audio_track)));
        Action hdrAction = new MultiAction(R.id.action_hdr) {}; // index 1: on
        hdrAction.setLabel1(context.getString(R.string.video_feature_hdr));
        putAction(hdrAction);

        mOptionalActions.put(mSkipPreviousAction, PlayerTweaksData.PLAYER_BUTTON_PREVIOUS);
        mOptionalActions.put(mSkipNextAction, PlayerTweaksData.PLAYER_BUTTON_NEXT);
        putOptional(R.id.action_repeat, PlayerTweaksData.PLAYER_BUTTON_REPEAT_MODE);
        putOptional(R.id.action_video_speed, PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED);
        putOptional(R.id.action_pip, PlayerTweaksData.PLAYER_BUTTON_PIP);
        putOptional(R.id.action_screen_dimming, PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING);
        putOptional(R.id.action_chat, PlayerTweaksData.PLAYER_BUTTON_CHAT);
        putOptional(R.id.action_search, PlayerTweaksData.PLAYER_BUTTON_SEARCH);
        putOptional(R.id.action_share, PlayerTweaksData.PLAYER_BUTTON_SHARE);
        putOptional(R.id.action_seek_interval, PlayerTweaksData.PLAYER_BUTTON_SEEK_INTERVAL);
        putOptional(R.id.action_video_zoom, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ZOOM);
        putOptional(R.id.action_rotate, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ROTATE);
        putOptional(R.id.action_flip, PlayerTweaksData.PLAYER_BUTTON_VIDEO_FLIP);
        putOptional(R.id.action_sound_off, PlayerTweaksData.PLAYER_BUTTON_SOUND_OFF);
        putOptional(R.id.action_afr, PlayerTweaksData.PLAYER_BUTTON_AFR);
        putOptional(R.id.lb_control_high_quality, PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY);
        putOptional(R.id.action_channel, PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL);
        putOptional(R.id.action_thumbs_up, PlayerTweaksData.PLAYER_BUTTON_LIKE);
        putOptional(R.id.action_thumbs_down, PlayerTweaksData.PLAYER_BUTTON_DISLIKE);
        putOptional(R.id.lb_control_closed_captioning, PlayerTweaksData.PLAYER_BUTTON_SUBTITLES);
        putOptional(R.id.action_playlist_add, PlayerTweaksData.PLAYER_BUTTON_ADD_TO_PLAYLIST);
        putOptional(R.id.action_subscribe, PlayerTweaksData.PLAYER_BUTTON_SUBSCRIBE);
        putOptional(R.id.action_info, PlayerTweaksData.PLAYER_BUTTON_VIDEO_INFO);
        putOptional(R.id.action_playback_queue, PlayerTweaksData.PLAYER_BUTTON_PLAYBACK_QUEUE);
        putOptional(R.id.action_content_block, PlayerTweaksData.PLAYER_BUTTON_CONTENT_BLOCK);
        putOptional(R.id.action_video_stats, PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS);

        setSpeed(1.0f);
    }

    @Override
    protected void onCreatePrimaryActions(ArrayObjectAdapter adapter) {
        // The superclass creates the play/pause action it keeps in sync with the player
        super.onCreatePrimaryActions(adapter);
        mPlayPauseAction = (Action) adapter.get(adapter.size() - 1);
        adapter.clear();

        arrangeActions();
        adapter.addAll(0, mLeftActions);
    }

    @Override
    protected void onCreateSecondaryActions(ArrayObjectAdapter adapter) {
        adapter.addAll(0, mRightActions);
    }

    /**
     * Fills the left and right groups for the current layout. Everything else that is enabled goes
     * into the "More" menu.
     */
    private void arrangeActions() {
        mLeftActions.clear();
        mRightActions.clear();
        int moreIndex = -1;

        switch (mLayout) {
            case LAYOUT_LIVE:
                addOnScreen(mLeftActions, mPlayPauseAction);
                if (isBehindLiveEdge()) {
                    mLeftActions.add(mGoLiveAction);
                }
                addOnScreen(mRightActions, R.id.action_thumbs_up, R.id.lb_control_high_quality, R.id.action_chat);
                break;
            case LAYOUT_SHORTS:
                addOnScreen(mLeftActions, mActions.get(R.id.action_subscribe));
                addOnScreen(mRightActions, R.id.action_thumbs_up, R.id.action_thumbs_down, R.id.action_chat);
                break;
            default:
                mLeftActions.add(mRewindAction);
                addOnScreen(mLeftActions, mPlayPauseAction);
                mLeftActions.add(mFastForwardAction);
                addOnScreen(mLeftActions, mSkipNextAction);
                addOnScreen(mRightActions, R.id.action_thumbs_up, R.id.action_thumbs_down, R.id.action_playlist_add);
                int videoGroupSize = mRightActions.size();
                addOnScreen(mRightActions, R.id.action_video_speed, R.id.action_audio_track, R.id.lb_control_closed_captioning);
                moreIndex = mRightActions.size();
                // PlayerAudio.dc.html: quality and HDR close the group, after "More"
                addOnScreen(mRightActions, R.id.lb_control_high_quality, R.id.action_hdr);
                if (videoGroupSize > 0 && mRightActions.size() > videoGroupSize) {
                    mRightActions.add(videoGroupSize, mDivider);
                    moreIndex++;
                }
                break;
        }

        mMoreActions.clear();
        for (Action action : mOptionalActions.keySet()) {
            if (isEnabled(action) && !mLeftActions.contains(action) && !mRightActions.contains(action)) {
                mMoreActions.add(action);
            }
        }

        if (!mMoreActions.isEmpty()) {
            mRightActions.add(moreIndex >= 0 ? moreIndex : mRightActions.size(), mMoreAction);
        }
    }

    private void addOnScreen(List<Action> group, int... actionIds) {
        for (int id : actionIds) {
            addOnScreen(group, mActions.get(id));
        }
    }

    private void addOnScreen(List<Action> group, Action action) {
        if (isEnabled(action)) {
            group.add(action);
        }
    }

    private boolean isEnabled(Action action) {
        if (action == mPlayPauseAction) {
            return mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_PLAY_PAUSE);
        }

        if (action != null && (action.getId() == R.id.action_audio_track || action.getId() == R.id.action_hdr)) {
            return !TextUtils.isEmpty(action.getLabel2());
        }

        Integer button = mOptionalActions.get(action);
        return button == null || mPlayerTweaksData.isPlayerButtonEnabled(button);
    }

    /** Rebuilds both groups when the video switches between regular, live and Shorts layouts. */
    private void updateLayout() {
        int layout = isShorts() ? LAYOUT_SHORTS : isLive() ? LAYOUT_LIVE : LAYOUT_REGULAR;

        if (layout != mLayout) {
            mLayout = layout;
            rearrange();
        }
    }

    private void rearrange() {
        PlaybackControlsRow row = getControlsRow();

        if (row == null) {
            return;
        }

        arrangeActions();
        replace((ArrayObjectAdapter) row.getPrimaryActionsAdapter(), mLeftActions);
        replace((ArrayObjectAdapter) row.getSecondaryActionsAdapter(), mRightActions);
    }

    /**
     * One change for the whole group: emptied first, the bar would drop the focused button and the
     * focus would fall to the progress bar.
     */
    private static void replace(ArrayObjectAdapter adapter, List<Action> actions) {
        adapter.setItems(actions, null);
    }

    /** Live.dc.html: "Go live" is there only while the stream plays behind its edge. */
    private void updateGoLiveAction() {
        PlaybackControlsRow row = getControlsRow();
        if (mLayout != LAYOUT_LIVE || row == null) {
            return;
        }

        ArrayObjectAdapter adapter = (ArrayObjectAdapter) row.getPrimaryActionsAdapter();
        boolean shown = adapter.indexOf(mGoLiveAction) >= 0;
        boolean behind = isBehindLiveEdge();

        if (behind && !shown) {
            adapter.add(mGoLiveAction);
        } else if (!behind && shown) {
            adapter.remove(mGoLiveAction);
        }
    }

    @Override
    protected void onUpdateProgress() {
        super.onUpdateProgress();

        if (isControlsVisible()) {
            updateGoLiveAction();
        }
    }

    @Override
    public void setVideo(Video video) {
        super.setVideo(video);

        Action thumbsUp = mActions.get(R.id.action_thumbs_up);
        thumbsUp.setLabel2(video != null ? video.likeCount : null);
        updateLayout();
        invalidateUi(thumbsUp);
    }

    /** Quality button, Player.dc.html: the height of the current video track, e.g. "2160p". */
    @Override
    public void setQualityInfo(String info) {
        // The next video clears the info while it loads: the last label stays meanwhile, or the
        // buttons beside it jump twice
        if (TextUtils.isEmpty(info)) {
            return;
        }

        Action quality = mActions.get(R.id.lb_control_high_quality);
        quality.setLabel2(PlayerQualityLabel.from(info));
        invalidateUi(quality);
    }

    /** Text of a button that shows a value (audio track, HDR); no text hides the button. */
    public void setButtonLabel(int buttonId, CharSequence label) {
        Action action = mActions.get(buttonId);

        if (action == null || TextUtils.equals(action.getLabel2(), label)) {
            return;
        }

        boolean wasShown = isEnabled(action);
        action.setLabel2(label);

        if (isEnabled(action) != wasShown) {
            rearrange();
        } else {
            invalidateUi(action);
        }
    }

    /** Speed button, Player.dc.html: "1×", "1.5×". */
    public void setSpeed(float speed) {
        Action speedAction = mActions.get(R.id.action_video_speed);
        speedAction.setLabel2(new DecimalFormat("0.##").format(speed) + "×");
        invalidateUi(speedAction);
    }

    @Override
    protected PlaybackRowPresenter onCreateRowPresenter() {
        PlaybackRowPresenter rowPresenter = super.onCreateRowPresenter();

        ((PlaybackTransportRowPresenter) rowPresenter).setOnActionLongClickedListener(this);

        return rowPresenter;
    }

    @Override
    public void onActionClicked(Action action) {
        if (!dispatchAction(action)) {
            // Super class handles play/pause and delegates to abstract methods next()/previous().
            super.onActionClicked(action);
        }
    }

    @Override
    public boolean onActionLongClicked(Action action) {
        return dispatchLongClickAction(action);
    }

    @Override
    public void play() {
        super.play();
    }

    @Override
    public void pause() {
        super.pause();
    }

    @Override
    public void next() {
        mActionListener.onNext();
    }

    @Override
    public void previous() {
        mActionListener.onPrevious();
    }

    public void togglePlayback() {
        if (isPlaying()) {
            pause();
        } else {
            play();
        }
    }

    /** Skips backwards 10 seconds. */
    public void rewind() {
        if (isSeekBlocked()) {
            return;
        }

        long newPosition = getCurrentPosition() - TEN_SECONDS;
        newPosition = (newPosition < 0) ? 0 : newPosition;
        getPlayerAdapter().seekTo(newPosition);
    }

    /** Skips forward 10 seconds. */
    public void fastForward() {
        if (!isSeekBlocked() && getDuration() > -1) {
            long newPosition = getCurrentPosition() + TEN_SECONDS;
            newPosition = Math.min(newPosition, getDuration());
            getPlayerAdapter().seekTo(newPosition);
        }
    }

    public int getButtonState(int buttonId) {
        return getActionIndex(mActions.get(buttonId));
    }

    public void setButtonState(int buttonId, int buttonState) {
        setActionIndex(mActions.get(buttonId), buttonState);
    }

    public void setNextTitle(CharSequence title) {
        mSkipNextAction.setLabel1(title != null ? title : getContext().getString(R.string.lb_playback_controls_skip_next));
        invalidateUi(mSkipNextAction);
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if (!isSingleKeyDown(event.getAction())) {
            return false;
        }

        boolean handled = mActionListener.onKeyDown(keyCode);

        if (!handled) {
            Action action = findAction(keyCode);

            handled = dispatchAction(action);
        }

        // Ignore result to give a chance to handle this event in
        // com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.maxcontrols.PlaybackTransportRowPresenter.ViewHolder
        return handled || super.onKey(v, keyCode, event);
    }

    /**
     * Fixing sticky key press? <br/>
     * Notify key down only when there are paired action available.
     */
    private boolean isSingleKeyDown(int action) {
        boolean result = action == KeyEvent.ACTION_DOWN && mPreviousAction == KeyEvent.ACTION_UP;
        mPreviousAction = action;
        return result;
    }

    private boolean dispatchAction(Action action) {
        if (action == null) {
            return false;
        }

        if (checkShortActionDisabled(action)) {
            return true;
        }

        boolean handled = false;

        // Primary actions are handled manually.
        if (action == mRewindAction) {
            rewind();
            handled = true;
        } else if (action == mFastForwardAction) {
            fastForward();
            handled = true;
        } else if (action == mMoreAction) {
            showMoreMenu();
            handled = true;
        } else if (action == mGoLiveAction) {
            seekTo(Math.max(getControlsRow().getDuration() - LIVE_BUFFER_MS, 0));
            handled = true;
        } else if (mActions.containsKey((int) action.getId())) {
            mActionListener.onAction((int) action.getId(), getActionIndex(action));
            handled = true;
        }

        if (handled) {
            invalidateUi(action);

            if (action instanceof TwoStateAction) {
                invalidateUi(((TwoStateAction) action).getBoundAction());
            }
        }

        return handled;
    }

    /** The actions that don't fit on screen, as a list in the dialog panel. */
    private void showMoreMenu() {
        AppDialogPresenter dialog = AppDialogPresenter.instance(getContext());

        for (Action action : mMoreActions) {
            dialog.appendSingleButton(UiOptionItem.from(action.getLabel1(), option -> {
                dialog.closeDialog();
                onActionClicked(action);
            }));
        }

        dialog.showDialog(getContext().getString(R.string.you_player_more));
    }

    private boolean dispatchLongClickAction(Action action) {
        if (action == null) {
            return false;
        }

        if (checkLongActionDisabled(action)) {
            return false;
        }

        boolean handled = false;

        if (mActions.containsKey((int) action.getId())) {
            mActionListener.onLongAction((int) action.getId(), getActionIndex(action));
            handled = true;
        }

        return handled;
    }

    /**
     * Properly handle ui changes of multi-action buttons
     */
    private void invalidateUi(Action action) {
        if (action != null && getControlsRow() != null) {
            // Notify adapter of action changes to handle primary actions, such as, play/pause.
            notifyActionChanged(
                    action,
                    (ArrayObjectAdapter) getControlsRow().getPrimaryActionsAdapter());

            // Notify adapter of action changes to handle secondary actions, such as, thumbs up/down and repeat.
            notifyActionChanged(
                    action,
                    (ArrayObjectAdapter) getControlsRow().getSecondaryActionsAdapter());
        }
    }

    private void notifyActionChanged(
            Action action, ArrayObjectAdapter adapter) {
        if (adapter != null) {
            int index = adapter.indexOf(action);
            if (index >= 0) {
                adapter.notifyArrayItemRangeChanged(index, 1);
            }
        }
    }

    /**
     * Media keys find their actions also among the ones hidden behind "More".
     */
    private Action findAction(int keyCode) {
        PlaybackControlsRow controlsRow = getControlsRow();

        if (controlsRow == null) {
            return null;
        }

        for (ObjectAdapter adapter : Arrays.asList(controlsRow.getPrimaryActionsAdapter(), controlsRow.getSecondaryActionsAdapter())) {
            Action action = controlsRow.getActionForKeyCode(adapter, keyCode);
            if (action != null) {
                return action;
            }
        }

        for (Action action : mMoreActions) {
            if (action.respondsToKeyCode(keyCode)) {
                return action;
            }
        }

        return null;
    }

    private void putAction(Action action) {
        mActions.put((int) action.getId(), action);
    }

    private void putOptional(int actionId, int playerButton) {
        mOptionalActions.put(mActions.get(actionId), playerButton);
    }

    private int getActionIndex(Action action) {
        if (action instanceof PlaybackControlsRow.MultiAction) {
            PlaybackControlsRow.MultiAction multiAction = (PlaybackControlsRow.MultiAction) action;
            return multiAction.getIndex();
        }

        return 0;
    }

    private void setActionIndex(Action action, int actionIndex) {
        if (actionIndex == -1) { // button disabled
            disableAction(action);
        } else if (action instanceof MultiAction) {
            ((MultiAction) action).setIndex(actionIndex);
            invalidateUi(action);
        }
    }

    private void disableAction(Action action) {
        Drawable icon = action.getIcon();
        action.setIcon(ActionHelpers.createDrawable(getContext(), (BitmapDrawable) icon, ActionHelpers.getIconGrayedOutColor(getContext())));
        invalidateUi(action);
    }

    /**
     * Long press actions usually more important than short ones. So, try to use it first in case long click is disabled.
     */
    private boolean checkShortActionDisabled(Action action) {
        if (!mGeneralData.isOkButtonLongPressDisabled() && mPlayerTweaksData.isButtonLongClickEnabled()) {
            return false;
        }

        return (action == mActions.get(R.id.lb_control_closed_captioning) || action == mActions.get(R.id.action_video_speed)) &&
                dispatchLongClickAction(action); // replace short with long
    }

    private boolean checkLongActionDisabled(Action action) {
        if (!mGeneralData.isOkButtonLongPressDisabled() && mPlayerTweaksData.isButtonLongClickEnabled()) {
            return false;
        }

        return action.getId() == R.id.action_chat;
    }

    @Override
    protected void onAttachedToHost(PlaybackGlueHost host) {
        super.onAttachedToHost(host);

        Log.d(TAG, "On attached to host");
    }

    @Override
    public void onTopEdgeFocused() {
        mActionListener.onTopEdgeFocused();
    }

    /** Listens for when skip to next and previous actions have been dispatched. */
    public interface OnActionClickedListener {
        /** Skip to the previous item in the queue. */
        void onPrevious();

        /** Skip to the next item in the queue. */
        void onNext();

        void onPlay();

        void onPause();

        void onAction(int actionId, int actionIndex);

        void onLongAction(int actionId, int actionIndex);

        void onTopEdgeFocused();

        boolean onKeyDown(int keyCode);
    }
}
