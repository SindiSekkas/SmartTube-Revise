package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The switch of PlayerPanel.dc.html and Settings.dc.html: an accent track with a dark knob on the
 * right when on, a grey track with a grey knob on the left when off. Sized by its layout (36 x 20 dp).
 */
public class ToggleView extends View {
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mTrack = new RectF();
    private final ArgbEvaluator mColors = new ArgbEvaluator();
    private final int mTrackOn;
    private final int mTrackOff;
    private final int mKnobOn;
    private final int mKnobOff;
    private float mPosition;
    private ValueAnimator mAnimator;

    public ToggleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mTrackOn = ContextCompat.getColor(context, R.color.you_accent);
        mTrackOff = ContextCompat.getColor(context, R.color.you_border);
        mKnobOn = ContextCompat.getColor(context, R.color.you_on_accent);
        mKnobOff = ContextCompat.getColor(context, R.color.you_text_caption);
    }

    public void setChecked(boolean checked, boolean animate) {
        float target = checked ? 1 : 0;

        if (mAnimator != null) {
            mAnimator.cancel();
        }

        if (!animate) {
            mPosition = target;
            invalidate();
            return;
        }

        mAnimator = ValueAnimator.ofFloat(mPosition, target);
        mAnimator.setDuration(getResources().getInteger(R.integer.you_anim_focus));
        mAnimator.setInterpolator(new DecelerateInterpolator());
        mAnimator.addUpdateListener(animator -> {
            mPosition = (float) animator.getAnimatedValue();
            invalidate();
        });
        mAnimator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float height = getHeight();
        float padding = height / 10; // 2 dp of 20
        float knob = height - padding * 2;

        mTrack.set(0, 0, getWidth(), height);
        mPaint.setColor((int) mColors.evaluate(mPosition, mTrackOff, mTrackOn));
        canvas.drawRoundRect(mTrack, height / 2, height / 2, mPaint);

        float centerX = padding + knob / 2 + mPosition * (getWidth() - knob - padding * 2);
        mPaint.setColor((int) mColors.evaluate(mPosition, mKnobOff, mKnobOn));
        canvas.drawCircle(centerX, height / 2, knob / 2, mPaint);
    }
}
