package com.liskovsoft.smartyoutubetv2.tv.you.onboarding;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.sharedutils.helpers.DeviceHelpers;
import com.liskovsoft.sharedutils.locale.LocaleUpdater;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.SponsorBlockData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Welcome.dc.html: the greeting and three questions. Every answer is saved as soon as it's chosen;
 * a new language recreates the screen in that language.
 */
public class WelcomeView extends LinearLayout {
    private static final String[] LANGUAGES = {"en", "ru"};

    public interface Listener {
        void onLanguageChanged();

        void onStart();

        void onSkip();
    }

    private Listener mListener;
    private FormatItem[] mQualities;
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
        language.setOptions(new CharSequence[] {
                context.getString(R.string.you_onboarding_language_en),
                context.getString(R.string.you_onboarding_language_ru)
        }, currentLanguage());
        language.setOnSelectListener(this::selectLanguage);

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
