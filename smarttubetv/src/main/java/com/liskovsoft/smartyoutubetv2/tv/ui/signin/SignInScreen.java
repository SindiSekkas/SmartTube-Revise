package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.onboarding.StyledText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * SignIn.dc.html: the device code as a QR code and in boxes while the presenter waits for the
 * person to confirm it on their phone. Used by {@link SignInActivity} and by the first run.
 */
public class SignInScreen extends LinearLayout implements SignInView {
    /** The presenter sends the same address along with the code. */
    private static final String SIGN_IN_URL = "https://yt.be/activate";

    private SignInPresenter mPresenter;
    private Runnable mOnDone;
    private ValueAnimator mPulse;
    private QrCodeView mQr;
    private LinearLayout mCode;

    public SignInScreen(Context context) {
        super(context);
    }

    public SignInScreen(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mQr = findViewById(R.id.you_signin_qr);
        mCode = findViewById(R.id.you_signin_code);

        ((TextView) findViewById(R.id.you_signin_wordmark)).setText(TopBarView.wordmark(getContext()));
        showUrl(SIGN_IN_URL);
        findViewById(R.id.you_signin_skip).setOnClickListener(v -> close());

        mPulse = ObjectAnimator.ofPropertyValuesHolder(findViewById(R.id.you_signin_halo),
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 0.55f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 0.55f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.3f));
        mPulse.setDuration(900);
        mPulse.setRepeatCount(ValueAnimator.INFINITE);
        mPulse.setRepeatMode(ValueAnimator.REVERSE);
        mPulse.setInterpolator(new AccelerateDecelerateInterpolator());
    }

    /** Called on "Without account" and once the account is added. */
    public void setOnDoneListener(Runnable onDone) {
        mOnDone = onDone;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        mPulse.start();
        mPresenter = SignInPresenter.instance(getContext());
        mPresenter.setView(this);
        mPresenter.onViewInitialized();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        mPulse.cancel();
        mPresenter.onViewDestroyed();
        // Stop asking for the code: leaving the screen means signing in without it.
        YTSignInPresenter.instance(getContext()).onViewDestroyed();
    }

    @Override
    public void showCode(String userCode, String signInUrl) {
        showCode(userCode, signInUrl, null);
    }

    @Override
    public void showCode(String userCode, String signInUrl, String fullSignInUrl) {
        if (TextUtils.isEmpty(userCode)) {
            return;
        }

        // An empty address means the code request failed and userCode holds the error.
        boolean failed = TextUtils.isEmpty(signInUrl);
        findViewById(R.id.you_signin_waiting).setVisibility(failed ? INVISIBLE : VISIBLE);
        findViewById(R.id.you_signin_qr_frame).setVisibility(failed ? GONE : VISIBLE);
        findViewById(R.id.you_signin_code_hint).setVisibility(failed ? GONE : VISIBLE);
        mCode.setVisibility(failed ? GONE : VISIBLE);
        findViewById(R.id.you_signin_error_title).setVisibility(failed ? VISIBLE : GONE);
        TextView error = findViewById(R.id.you_signin_error_message);
        error.setVisibility(failed ? VISIBLE : GONE);

        if (failed) {
            error.setText(userCode);
            return;
        }

        showUrl(signInUrl);
        mQr.setText(fullSignInUrl != null ? fullSignInUrl : signInUrl);
        showCodeBoxes(userCode);
    }

    @Override
    public void close() {
        if (mOnDone != null) {
            mOnDone.run();
        }
    }

    private void showUrl(String signInUrl) {
        // A word joiner after each slash keeps the address on one line.
        String address = signInUrl.replaceFirst("^https?://", "").replace("/", "/⁠");
        ((TextView) findViewById(R.id.you_signin_step_scan)).setText(
                StyledText.format(getContext(), R.string.you_signin_step_scan, address, YouFonts.MONO, R.color.you_accent));
        ((TextView) findViewById(R.id.you_signin_code_hint)).setText(
                StyledText.format(getContext(), R.string.you_signin_code_hint, address, YouFonts.MONO, R.color.you_text));
    }

    /** One box per character, in the groups the code comes in ("KQX PMR 7TD"). */
    private void showCodeBoxes(String userCode) {
        mCode.removeAllViews();
        Context context = getContext();
        int boxWidth = YouViews.dp(context, 26);
        int charGap = YouViews.dp(context, 5);
        int groupGap = YouViews.dp(context, 14);

        for (String group : userCode.trim().split("[\\s-]+")) {
            for (int i = 0; i < group.length(); i++) {
                YouText box = new YouText(context);
                LayoutParams lp = new LayoutParams(boxWidth, LayoutParams.MATCH_PARENT);
                lp.setMarginStart(mCode.getChildCount() == 0 ? 0 : i == 0 ? groupGap : charGap);
                box.setLayoutParams(lp);
                box.setGravity(Gravity.CENTER);
                box.setBackgroundResource(R.drawable.you_signin_char);
                box.setTextColor(ContextCompat.getColor(context, R.color.you_text));
                box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                box.setFace(YouFonts.DISPLAY_MEDIUM);
                box.setText(String.valueOf(group.charAt(i)));
                mCode.addView(box);
            }
        }
    }
}
