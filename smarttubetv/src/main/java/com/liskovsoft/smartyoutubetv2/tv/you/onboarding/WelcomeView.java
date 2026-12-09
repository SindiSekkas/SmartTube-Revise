package com.liskovsoft.smartyoutubetv2.tv.you.onboarding;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.sharedutils.helpers.DeviceHelpers;
import com.liskovsoft.sharedutils.locale.LocaleUpdater;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.SponsorBlockData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Welcome.dc.html: the greeting, the interface language and the questions. Every answer is saved
 * as soon as it's chosen; a new language recreates the screen in that language.
 */
public class WelcomeView extends LinearLayout {
    private static final String[] LANGUAGES = {"en", "ru"};

    public interface Listener {
        void onLanguageChanged();

        void onStart();

        void onSkip();
    }

    private static final int DUB_ORIGINAL = 0;
    private static final int DUB_MINE = 1;
    private static final int DUB_OTHER = 2;

    private Listener mListener;
    private FormatItem[] mQualities;
    private SegmentedControl mLanguage;
    private SegmentedControl mDub;
    private View mSwitch;
    private View mKnob;

    public WelcomeView(Context context) {
        super(context);
    }

    public WelcomeView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        Context context = getContext();

        ((TextView) findViewById(R.id.you_onboarding_wordmark)).setText(TopBarView.wordmark(context));
        ((TextView) findViewById(R.id.you_onboarding_title)).setText(title(context));

        SegmentedControl language = findViewById(R.id.you_onboarding_language);
        mLanguage = language;
        language.setOptions(new CharSequence[] {
                context.getString(R.string.you_onboarding_language_en),
                context.getString(R.string.you_onboarding_language_ru)
        }, currentLanguage());
        language.setOnSelectListener(this::selectLanguage);
        // It sits on the screen, not on the card.
        language.setBackgroundResource(R.drawable.you_onboarding_track_raised);

        mDub = findViewById(R.id.you_onboarding_dub);
        mDub.setOptions(new CharSequence[] {
                context.getString(R.string.you_onboarding_dub_original),
                context.getString(R.string.you_onboarding_dub_mine),
                otherDubTitle(context)
        }, currentDub());
        mDub.setReselectable(DUB_OTHER);
        mDub.setOnSelectListener(this::selectDub);

        SegmentedControl autoplay = findViewById(R.id.you_onboarding_autoplay);
        autoplay.setOptions(new CharSequence[] {
                context.getString(R.string.you_onboarding_autoplay_stop),
                context.getString(R.string.you_onboarding_autoplay_next)
        }, isAutoplay() ? 1 : 0);
        // Stop: a single video stops at its end, a playlist still goes on.
        autoplay.setOnSelectListener(index -> PlayerData.instance(context).setPlaybackMode(
                index == 1 ? PlayerConstants.PLAYBACK_MODE_ALL : PlayerConstants.PLAYBACK_MODE_LIST));

        mQualities = qualities();
        SegmentedControl quality = findViewById(R.id.you_onboarding_quality);
        quality.setOptions(new CharSequence[] {
                context.getString(R.string.you_onboarding_quality_max),
                context.getString(R.string.you_onboarding_quality_1080),
                context.getString(R.string.you_onboarding_quality_auto)
        }, currentQuality());
        quality.setOnSelectListener(index -> PlayerData.instance(context).setFormat(mQualities[index]));

        mSwitch = findViewById(R.id.you_onboarding_switch);
        mKnob = findViewById(R.id.you_onboarding_switch_knob);
        showSkipSegments(SponsorBlockData.instance(context).isSponsorBlockEnabled(), false);
        findViewById(R.id.you_onboarding_skip_segments).setOnClickListener(v -> toggleSkipSegments());

        findViewById(R.id.you_onboarding_start).setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onStart();
            }
        });
        findViewById(R.id.you_onboarding_skip).setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onSkip();
            }
        });
    }

    /** The screen starts on the first question; the interface language is one step up. */
    @Override
    public boolean requestFocus(int direction, android.graphics.Rect previouslyFocusedRect) {
        return mDub != null && mDub.requestFocus() || super.requestFocus(direction, previouslyFocusedRect);
    }

    /**
     * Right or down from the interface language goes to the first question: by distance alone it
     * would skip it for the quality, which sits closer to the left edge of the card.
     */
    @Override
    public View focusSearch(View focused, int direction) {
        if ((direction == FOCUS_RIGHT || direction == FOCUS_DOWN) && focused != null && focused.getParent() == mLanguage
                && (direction == FOCUS_DOWN || mLanguage.indexOfChild(focused) == mLanguage.getChildCount() - 1)) {
            return mDub.getChildAt(currentDub());
        }

        return super.focusSearch(focused, direction);
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    /** "Hi! This is you." with the dot of the wordmark. */
    private static CharSequence title(Context context) {
        SpannableStringBuilder title = new SpannableStringBuilder(context.getString(R.string.you_onboarding_welcome_title));
        title.append(".", new ForegroundColorSpan(ContextCompat.getColor(context, R.color.you_accent)), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return title;
    }

    private int currentLanguage() {
        String language = GlobalPreferences.instance(getContext()).getPreferredLanguage();
        return language != null && language.startsWith(LANGUAGES[1]) ? 1 : 0;
    }

    private void selectLanguage(int index) {
        GlobalPreferences.instance(getContext()).setPreferredLanguage(LANGUAGES[index]);
        LocaleUpdater.clearCache();

        if (mListener != null) {
            mListener.onLanguageChanged();
        }
    }

    private String myLanguage() {
        return LANGUAGES[currentLanguage()];
    }

    private String audioLanguage() {
        String language = PlayerData.instance(getContext()).getAudioLanguage();
        return language != null ? language : "";
    }

    private int currentDub() {
        String language = audioLanguage();

        if (language.isEmpty()) {
            return DUB_ORIGINAL;
        }

        return language.startsWith(myLanguage()) ? DUB_MINE : DUB_OTHER;
    }

    /** "Other language ›" until one is picked, then its name. */
    private CharSequence otherDubTitle(Context context) {
        return currentDub() == DUB_OTHER ? DubPicker.name(audioLanguage())
                : context.getString(R.string.you_onboarding_dub_other) + " ›";
    }

    private void selectDub(int index) {
        PlayerData playerData = PlayerData.instance(getContext());

        switch (index) {
            case DUB_ORIGINAL:
                playerData.setAudioLanguage("");
                break;
            case DUB_MINE:
                playerData.setAudioLanguage(myLanguage());
                break;
            default:
                // Stays on the current choice until a language is picked.
                mDub.setSelection(currentDub());
                showDubPicker();
                return;
        }

        mDub.setOptionTitle(DUB_OTHER, otherDubTitle(getContext()));
    }

    private void showDubPicker() {
        if (!(getParent() instanceof ViewGroup)) {
            return;
        }

        int focusability = getDescendantFocusability();
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        DubPicker.show((ViewGroup) getParent(), audioLanguage(), new DubPicker.Listener() {
            @Override
            public void onPicked(String language) {
                PlayerData.instance(getContext()).setAudioLanguage(language);
                mDub.setSelection(currentDub());
                mDub.setOptionTitle(DUB_OTHER, otherDubTitle(getContext()));
            }

            @Override
            public void onClosed() {
                setDescendantFocusability(focusability);
                mDub.getChildAt(currentDub()).requestFocus();
            }
        });
    }

    private boolean isAutoplay() {
        int mode = PlayerData.instance(getContext()).getPlaybackMode();
        return mode == PlayerConstants.PLAYBACK_MODE_ALL || mode == PlayerConstants.PLAYBACK_MODE_SHUFFLE;
    }

    /**
     * Maximum is what the device decodes best, 1080p keeps its codec family where it can,
     * Auto lets the player follow the connection.
     */
    private FormatItem[] qualities() {
        return new FormatItem[] {
                PlayerData.instance(getContext()).getDefaultVideoFormat(),
                DeviceHelpers.isVP9ResolutionSupported(1080) ? FormatItem.VIDEO_FHD_VP9_60 : FormatItem.VIDEO_FHD_AVC_60,
                FormatItem.VIDEO_AUTO
        };
    }

    private int currentQuality() {
        FormatItem current = PlayerData.instance(getContext()).getFormat(FormatItem.TYPE_VIDEO);

        for (int i = 0; i < mQualities.length; i++) {
            if (mQualities[i].equals(current)) {
                return i;
            }
        }

        return 0;
    }

    private void toggleSkipSegments() {
        SponsorBlockData data = SponsorBlockData.instance(getContext());
        boolean enabled = !data.isSponsorBlockEnabled();
        data.setSponsorBlockEnabled(enabled);
        showSkipSegments(enabled, true);
    }

    private void showSkipSegments(boolean enabled, boolean animate) {
        mSwitch.setActivated(enabled);
        float x = enabled ? YouViews.dp(getContext(), 16) : 0;

        if (animate) {
            mKnob.animate()
                    .translationX(x)
                    .setDuration(getResources().getInteger(R.integer.you_anim_focus))
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            mKnob.setTranslationX(x);
        }
    }
}
