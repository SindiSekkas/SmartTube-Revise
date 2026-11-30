package com.liskovsoft.smartyoutubetv2.tv.you.onboarding;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.SignInScreen;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

/**
 * First run: Welcome.dc.html, SignIn.dc.html (skipped when an account is already there) and
 * Tutorial.dc.html, one after another in this activity. Until it's finished, the app opens here
 * instead of the browse screen (see MainApplication); links to a video or a channel still go straight there.
 * <p>
 * The steps live in one activity rather than three because ViewManager would send every closing
 * screen back to browse; this activity stays out of its back stack.
 */
public class OnboardingActivity extends MotherActivity {
    private static final String FINISHED_KEY = "you_onboarding_finished";
    private static final String STEP_KEY = "step";
    private static final int STEP_WELCOME = 0;
    private static final int STEP_SIGN_IN = 1;
    private static final int STEP_TUTORIAL = 2;

    private FrameLayout mContent;
    private int mStep;

    public static boolean isFinished(Context context) {
        return AppPrefs.instance(context).getBoolean(FINISHED_KEY, false);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mContent = new FrameLayout(this);
        setContentView(mContent);
        showStep(savedInstanceState != null ? savedInstanceState.getInt(STEP_KEY) : STEP_WELCOME);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STEP_KEY, mStep);
    }

    @Override
    public void onBackPressed() {
        switch (mStep) {
            case STEP_SIGN_IN:
                showStep(STEP_TUTORIAL);
                break;
            case STEP_TUTORIAL:
                finishOnboarding();
                break;
            default:
                super.onBackPressed();
        }
    }

    /** The step on screen fades out first; if steps change again meanwhile, the last one wins. */
    private void showStep(int step) {
        mStep = step;
        View current = mContent.getChildAt(0);

        if (current == null) {
            swapStep();
        } else {
            YouMotion.fadeOut(current, this::swapStep);
        }
    }

    private void swapStep() {
        int step = mStep;
        mContent.removeAllViews();

        View view;

        switch (step) {
            case STEP_SIGN_IN:
                view = inflate(R.layout.you_signin_screen);
                ((SignInScreen) view).setOnDoneListener(() -> showStep(STEP_TUTORIAL));
                break;
            case STEP_TUTORIAL:
                view = inflate(R.layout.you_onboarding_tutorial);
                bindTutorial(view);
                break;
            default:
                view = inflate(R.layout.you_onboarding_welcome);
                ((WelcomeView) view).setListener(mWelcomeListener);
        }

        mContent.addView(view);
        view.requestFocus();
        YouMotion.fadeIn(view);
    }

    private View inflate(int layout) {
        return getLayoutInflater().inflate(layout, mContent, false);
    }

    private void bindTutorial(View view) {
        ((TextView) view.findViewById(R.id.you_onboarding_wordmark)).setText(TopBarView.wordmark(this));
        // Manrope has no arrows, so they come from the mono face like on the keys.
        ((TextView) view.findViewById(R.id.you_onboarding_seek_hint)).setText(
                StyledText.format(this, R.string.you_onboarding_tutorial_seek_hint, "◀ ▶", YouFonts.MONO, 0));
        view.findViewById(R.id.you_onboarding_got_it).setOnClickListener(v -> finishOnboarding());
    }

    private void finishOnboarding() {
        AppPrefs.instance(this).putBoolean(FINISHED_KEY, true);
        ViewManager viewManager = ViewManager.instance(this);
        viewManager.setRoot(BrowseActivity.class);
        viewManager.startDefaultView();
        finish();
    }

    private final WelcomeView.Listener mWelcomeListener = new WelcomeView.Listener() {
        @Override
        public void onLanguageChanged() {
            // The screen comes back in the new language and fades in like any step.
            YouMotion.fadeOut(mContent.getChildAt(0), OnboardingActivity.this::recreate);
        }

        @Override
        public void onStart() {
            showStep(YouTubeServiceManager.instance().getSignInService().isSigned() ? STEP_TUTORIAL : STEP_SIGN_IN);
        }

        @Override
        public void onSkip() {
            finishOnboarding();
        }
    };
}
