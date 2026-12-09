package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.PlaybackControlsRow.MultiAction;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.TwoStateAction;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.ToggleView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;

/**
 * One player control drawn from a Leanback {@link Action}, as in Player.dc.html and Live.dc.html:
 * a round icon button, the white play/pause circle, a pill with text (quality, speed, likes, chat)
 * or the accent "Go live" pill. Actions in the "on" state (liked, subtitles on, chat open) turn white.
 * The same view without a divider is the labelled button of the Shorts action column.
 */
public class PlayerButtonView extends LinearLayout {
    private View mDivider;
    private View mButton;
    private ImageView mIcon;
    private TextView mLabel;
    private ToggleView mToggle;
    private Action mBoundAction;
    private final GradientDrawable mFill = new GradientDrawable();

    public PlayerButtonView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mDivider = findViewById(R.id.you_player_button_divider);
        mButton = findViewById(R.id.button);
        mIcon = findViewById(R.id.icon);
        mLabel = findViewById(R.id.label);
        mToggle = findViewById(R.id.toggle);
        mFill.setCornerRadius(getResources().getDisplayMetrics().density * 100);
        mButton.setBackground(YouDrawables.ringed(getContext(), mFill));
    }

    public View getFocusableView() {
        return mButton;
    }

    public void bind(Action action) {
        if (isColumn()) {
            bindColumn(action);
        } else {
            bindRow(action);
        }

        CharSequence label = action.getLabel1();
        mButton.setContentDescription(TextUtils.isEmpty(action.getLabel2()) ? label : label + ", " + action.getLabel2());
    }

    private void bindRow(Action action) {
        boolean divider = action.getId() == R.id.you_player_divider;
        boolean toggle = action.getId() == R.id.action_hdr;
        mDivider.setVisibility(divider ? View.VISIBLE : View.GONE);
        mButton.setVisibility(divider ? View.GONE : View.VISIBLE);
        mToggle.setVisibility(toggle ? View.VISIBLE : View.GONE);
        if (divider) {
            return;
        }

        if (action.getId() == R.id.action_subscribe) {
            bindSubscribe(action);
            return;
        }

        boolean play = action instanceof PlaybackControlsRow.PlayPauseAction;
        boolean accent = action.getId() == R.id.you_player_action_go_live;
        boolean light = play || isOn(action);

        mFill.setColor(color(light ? R.color.you_text : accent ? R.color.you_accent : R.color.you_overlay_button));
        int content = color(light || accent ? R.color.you_on_accent : R.color.you_text);

        CharSequence text = buttonText(action);
        boolean pill = !TextUtils.isEmpty(text);
        mLabel.setText(text);
        mLabel.setTextColor(content);
        mLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        ((YouText) mLabel).setFace(YouFonts.BODY_BOLD);
        mLabel.setVisibility(pill ? View.VISIBLE : View.GONE);

        Drawable icon = icon(action);
        if (icon != null) {
            icon.setColorFilter(content, PorterDuff.Mode.SRC_IN);
        }
        if (accent) {
            // "Go live" puts its icon after the text
            icon.setBounds(0, 0, dp(11), dp(11));
            mLabel.setCompoundDrawables(null, null, icon, null);
            icon = null;
        } else {
            mLabel.setCompoundDrawables(null, null, null, null);
        }
        setIcon(icon, iconSizeDp(action));
        ((LayoutParams) mLabel.getLayoutParams()).leftMargin = icon != null ? dp(5) : 0;

        // PlayerAudio.dc.html: "HDR" with a switch after it, the accent track when on
        if (toggle) {
            mToggle.setChecked(((MultiAction) action).getIndex() == 1, action == mBoundAction);
        }

        // Text pills get side padding, icon buttons stay round
        int ring = dp(5);
        int start = pill ? ring + dp(icon != null ? 10 : toggle ? 11 : 12) : ring;
        int end = pill ? ring + dp(toggle ? 6 : 12) : ring;
        mButton.setPadding(start, ring, end, ring);
        int size = dp(play ? 58 : 42);
        mButton.setMinimumWidth(size);
        mButton.setMinimumHeight(size);
        mBoundAction = action;
    }

    /** Shorts.dc.html: a small white "Subscribe" pill next to the channel, dark once subscribed. */
    private void bindSubscribe(Action action) {
        boolean subscribed = isOn(action);
        mFill.setColor(color(subscribed ? R.color.you_card_focused : R.color.you_text));
        mLabel.setText(subscribed ? R.string.you_player_subscribed : R.string.you_player_subscribe);
        mLabel.setTextColor(color(subscribed ? R.color.you_text : R.color.you_on_accent));
        mLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        ((YouText) mLabel).setFace(YouFonts.BODY_EXTRA_BOLD);
        mLabel.setCompoundDrawables(null, null, null, null);
        mLabel.setVisibility(View.VISIBLE);
        ((LayoutParams) mLabel.getLayoutParams()).leftMargin = 0;
        setIcon(null, 13);

        int ring = dp(5);
        mButton.setPadding(ring + dp(11), ring, ring + dp(11), ring);
        mButton.setMinimumWidth(0);
        mButton.setMinimumHeight(dp(34));
    }

    /** Shorts.dc.html: counts under the buttons are bold and white, names are softer. */
    private void bindColumn(Action action) {
        boolean light = isOn(action);
        mFill.setColor(color(light ? R.color.you_text : R.color.you_card_focused));

        boolean count = !TextUtils.isEmpty(action.getLabel2());
        mLabel.setText(count ? action.getLabel2() : columnName(action));
        mLabel.setTextColor(color(count ? R.color.you_text : R.color.you_text_secondary));
        ((YouText) mLabel).setFace(count ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);

        Drawable icon = icon(action);
        if (icon != null) {
            icon.setColorFilter(color(light ? R.color.you_on_accent : R.color.you_text), PorterDuff.Mode.SRC_IN);
        }
        setIcon(icon, 16);
    }

    public void unbind() {
        mIcon.setImageDrawable(null);
        mButton.setContentDescription(null);
    }

    private boolean isColumn() {
        return mDivider == null;
    }

    private CharSequence buttonText(Action action) {
        long id = action.getId();
        if (id == R.id.action_chat) {
            return getContext().getString(R.string.you_player_chat);
        }
        if (id == R.id.you_player_action_go_live) {
            return action.getLabel1();
        }
        if (id == R.id.action_thumbs_up || id == R.id.lb_control_high_quality || id == R.id.action_video_speed
                || id == R.id.action_audio_track || id == R.id.action_hdr) {
            return action.getLabel2();
        }
        return null;
    }

    private CharSequence columnName(Action action) {
        return action.getId() == R.id.action_chat ? getContext().getString(R.string.you_player_comments) : action.getLabel1();
    }

    private Drawable icon(Action action) {
        int res = iconRes(action);
        if (res != 0) {
            return ContextCompat.getDrawable(getContext(), res).mutate();
        }
        // Quality and speed show their value as text; quality falls back to an icon until it is known
        long id = action.getId();
        if (id == R.id.lb_control_high_quality || id == R.id.action_video_speed) {
            return TextUtils.isEmpty(action.getLabel2()) ? ContextCompat.getDrawable(getContext(), R.drawable.you_ic_sliders).mutate() : null;
        }
        return action.getIcon();
    }

    private static int iconRes(Action action) {
        if (action instanceof PlaybackControlsRow.PlayPauseAction) {
            return ((MultiAction) action).getIndex() == PlaybackControlsRow.PlayPauseAction.INDEX_PLAY
                    ? R.drawable.you_ic_play : R.drawable.you_ic_pause;
        }

        long id = action.getId();
        if (id == R.id.lb_control_fast_rewind) {
            return R.drawable.you_ic_replay;
        } else if (id == R.id.lb_control_fast_forward) {
            return R.drawable.you_ic_forward;
        } else if (id == R.id.lb_control_skip_next) {
            return R.drawable.you_ic_skip_next;
        } else if (id == R.id.action_thumbs_up) {
            return R.drawable.you_ic_like;
        } else if (id == R.id.action_thumbs_down) {
            return R.drawable.you_ic_dislike;
        } else if (id == R.id.action_playlist_add) {
            return R.drawable.you_ic_playlist_add;
        } else if (id == R.id.action_audio_track) {
            return R.drawable.you_ic_audio;
        } else if (id == R.id.lb_control_closed_captioning) {
            return R.drawable.you_ic_cc;
        } else if (id == R.id.you_player_action_more) {
            return R.drawable.you_ic_more;
        } else if (id == R.id.action_chat) {
            return R.drawable.you_ic_comment;
        } else if (id == R.id.you_player_action_go_live) {
            return R.drawable.you_ic_fast_forward;
        }
        return 0;
    }

    private void setIcon(Drawable icon, float sizeDp) {
        mIcon.setImageDrawable(icon);
        mIcon.setVisibility(icon != null ? View.VISIBLE : View.GONE);
        int size = dp(sizeDp);
        ViewGroup.LayoutParams lp = mIcon.getLayoutParams();
        if (lp.width != size) {
            lp.width = size;
            lp.height = size;
            mIcon.setLayoutParams(lp);
        }
    }

    private static boolean isOn(Action action) {
        return action instanceof TwoStateAction && ((MultiAction) action).getIndex() == TwoStateAction.INDEX_ON;
    }

    private int color(int res) {
        return ContextCompat.getColor(getContext(), res);
    }

    private static float iconSizeDp(Action action) {
        long id = action.getId();
        if (action instanceof PlaybackControlsRow.PlayPauseAction) {
            return 17;
        } else if (id == R.id.lb_control_fast_rewind || id == R.id.lb_control_fast_forward) {
            return 14;
        } else if (id == R.id.action_thumbs_up || id == R.id.action_thumbs_down || id == R.id.action_chat || id == R.id.action_audio_track) {
            return 12;
        }
        return 13;
    }

    private int dp(float dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
