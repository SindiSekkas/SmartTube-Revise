/*
 * Copyright (C) 2017 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build.VERSION;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import androidx.annotation.RestrictTo;
import androidx.core.content.ContextCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static androidx.annotation.RestrictTo.Scope.LIBRARY_GROUP;

/**
 * Seek bar of Player.dc.html: chapters are separate rounded pieces with gaps between them, the played
 * part is drawn in the accent colour over the buffered part, SponsorBlock segments are drawn on top in
 * their colours, and a white thumb gets an accent ring while the bar holds focus.
 * The widget does not deal with KeyEvent, it's client's responsibility to set a key listener.
 * @hide
 */
@RestrictTo(LIBRARY_GROUP)
public final class SeekBar extends View {
    /**
     * @hide
     */
    @RestrictTo(LIBRARY_GROUP)
    public abstract static class AccessibilitySeekListener {
        /**
         * Called to perform AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD
         */
        public abstract boolean onAccessibilitySeekForward();
        /**
         * Called to perform AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD
         */
        public abstract boolean onAccessibilitySeekBackward();
        /**
         * Touch event handling
         */
        public abstract boolean onAccessibilitySeekProgress(int progress);
    }

    private static class ColoredSegment {
        final float start;
        final float end;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        ColoredSegment(float start, float end, int color) {
            this.start = start;
            this.end = end;
            paint.setColor(color);
        }
    }

    /** Jumps longer than this (px) are animated, so holding a seek key moves the thumb smoothly. */
    private static final float ANIMATE_JUMP_PX = 2;
    private static final long SCRUB_ANIMATION_MS = 120;

    private final RectF mPiece = new RectF();
    private final RectF mSegment = new RectF();
    private final Paint mTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mSecondProgressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mProgressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mThumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Float> mChapterStarts = new ArrayList<>();
    private final List<ColoredSegment> mColoredSegments = new ArrayList<>();
    private final SparseIntArray mSegmentColors = new SparseIntArray();
    private final int mChapterMarkerColor;
    private final float mBarHeight;
    private final float mChapterGap;
    private final float mSegmentRadius;
    private final float mThumbRadius;
    private final float mRingRadius;
    private final ValueAnimator mScrubAnimator = ValueAnimator.ofFloat(0, 1);

    private int mProgress;
    private int mSecondProgress;
    private int mMax;
    private float mDisplayedProgress;
    private boolean mScrubAnimated = true;

    private AccessibilitySeekListener mAccessibilitySeekListener;

    public SeekBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;
        mBarHeight = 6 * density;
        mChapterGap = 3 * density;
        mSegmentRadius = 1.5f * density;
        mThumbRadius = 8 * density;
        // The ring is 2 dp wide and starts 2.5 dp outside the thumb
        mRingRadius = mThumbRadius + 3.5f * density;

        mTrackPaint.setColor(ContextCompat.getColor(context, R.color.you_track));
        mSecondProgressPaint.setColor(ContextCompat.getColor(context, R.color.you_track_buffered));
        mProgressPaint.setColor(ContextCompat.getColor(context, R.color.you_accent));
        mThumbPaint.setColor(ContextCompat.getColor(context, R.color.you_text));
        mRingPaint.setColor(ContextCompat.getColor(context, R.color.you_accent));
        mRingPaint.setStyle(Paint.Style.STROKE);
        mRingPaint.setStrokeWidth(2 * density);

        // Chapters arrive as thin black markers at their start
        mChapterMarkerColor = ContextCompat.getColor(context, R.color.black);
        mapSegmentColor(context, R.color.green, R.color.you_segment_sponsor);
        mapSegmentColor(context, R.color.cyan, R.color.you_segment_intro);
        mapSegmentColor(context, R.color.blue, R.color.you_segment_outro);
        mapSegmentColor(context, R.color.yellow, R.color.you_tint_orange_fg);
        mapSegmentColor(context, R.color.magenta, R.color.you_tint_purple_fg);
        mapSegmentColor(context, R.color.orange_peel, R.color.you_tint_red_fg);
        mapSegmentColor(context, R.color.light_blue, R.color.you_tint_blue_fg);
        mapSegmentColor(context, R.color.light_pink, R.color.you_tint_pink_fg);
        mapSegmentColor(context, R.color.electric_violet, R.color.you_tint_purple_fg);

        mScrubAnimator.setDuration(SCRUB_ANIMATION_MS);
        mScrubAnimator.setInterpolator(new DecelerateInterpolator());
        setWillNotDraw(false);
    }

    private void mapSegmentColor(Context context, int sponsorBlockColor, int youColor) {
        mSegmentColors.put(ContextCompat.getColor(context, sponsorBlockColor), ContextCompat.getColor(context, youColor));
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float top = (getHeight() - mBarHeight) / 2;
        float bottom = top + mBarHeight;
        float radius = mBarHeight / 2;
        float playedX = fraction(mDisplayedProgress) * width;
        float bufferedX = fraction(mSecondProgress) * width;

        int pieces = mChapterStarts.size() + 1;
        for (int i = 0; i < pieces; i++) {
            float start = i == 0 ? 0 : mChapterStarts.get(i - 1) * width + mChapterGap / 2;
            float end = i == pieces - 1 ? width : mChapterStarts.get(i) * width - mChapterGap / 2;
            if (end <= start) {
                continue;
            }
            mPiece.set(start, top, end, bottom);
            canvas.drawRoundRect(mPiece, radius, radius, mTrackPaint);
            drawPieceUpTo(canvas, bufferedX, radius, mSecondProgressPaint);
            drawPieceUpTo(canvas, playedX, radius, mProgressPaint);
        }

        for (ColoredSegment segment : mColoredSegments) {
            mSegment.set(segment.start * width, top, segment.end * width, bottom);
            canvas.drawRoundRect(mSegment, mSegmentRadius, mSegmentRadius, segment.paint);
        }

        float centerY = getHeight() / 2f;
        canvas.drawCircle(playedX, centerY, mThumbRadius, mThumbPaint);
        if (isFocused()) {
            canvas.drawCircle(playedX, centerY, mRingRadius, mRingPaint);
        }
    }

    /**
     * Fills the current chapter piece up to x. The piece keeps its rounded start and gets a straight
     * cut at x, like the overflow-clipped fill of the mockup.
     */
    private void drawPieceUpTo(Canvas canvas, float x, float radius, Paint paint) {
        if (x <= mPiece.left) {
            return;
        }
        canvas.save();
        canvas.clipRect(mPiece.left, mPiece.top, Math.min(x, mPiece.right), mPiece.bottom);
        canvas.drawRoundRect(mPiece, radius, radius, paint);
        canvas.restore();
    }

    private float fraction(float progress) {
        return mMax > 0 ? Math.max(0, Math.min(1, progress / mMax)) : 0;
    }

    /**
     * Set progress within 0 and {@link #getMax()}
     */
    public void setProgress(int progress) {
        mProgress = Math.max(0, Math.min(progress, mMax));

        float jumpPx = Math.abs(fraction(mProgress) - fraction(mDisplayedProgress)) * getWidth();
        mScrubAnimator.cancel();
        mScrubAnimator.removeAllUpdateListeners();

        if (mScrubAnimated && isFocused() && jumpPx > ANIMATE_JUMP_PX) {
            float from = mDisplayedProgress;
            float to = mProgress;
            mScrubAnimator.addUpdateListener(animation -> {
                mDisplayedProgress = from + (to - from) * animation.getAnimatedFraction();
                invalidate();
            });
            mScrubAnimator.start();
        } else {
            mDisplayedProgress = mProgress;
            invalidate();
        }
    }

    /**
     * Jumps of the thumb are animated only while the bar is on screen. A hidden panel gets no
     * progress, so the first one after it shows must not slide in from where it was hidden.
     */
    public void setScrubAnimated(boolean animated) {
        mScrubAnimated = animated;
    }

    /**
     * Set secondary progress within 0 and {@link #getMax()}
     */
    public void setSecondaryProgress(int progress) {
        mSecondProgress = Math.max(0, Math.min(progress, mMax));
        invalidate();
    }

    /**
     * Get progress within 0 and {@link #getMax()}
     */
    public int getProgress() {
        return mProgress;
    }

    /**
     * Get max value.
     */
    public int getMax() {
        return mMax;
    }

    /**
     * Set max value.
     */
    public void setMax(int max) {
        mMax = max;
        invalidate();
    }

    /**
     * Set color for progress.
     */
    public void setProgressColor(int color) {
        mProgressPaint.setColor(color);
        mRingPaint.setColor(color);
    }

    /**
     * Set color for second progress which is usually for buffering indication.
     */
    public void setSecondaryProgressColor(int color) {
        mSecondProgressPaint.setColor(color);
    }

    /**
     * Returns where the thumb is drawn, in px from the left edge of the bar.
     */
    public float getThumbX() {
        return fraction(mProgress) * getWidth();
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return SeekBar.class.getName();
    }

    public void setAccessibilitySeekListener(AccessibilitySeekListener listener) {
        mAccessibilitySeekListener = listener;
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        if (mAccessibilitySeekListener != null) {
            switch (action) {
                case AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD:
                    return mAccessibilitySeekListener.onAccessibilitySeekForward();
                case AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD:
                    return mAccessibilitySeekListener.onAccessibilitySeekBackward();
            }
        }
        return super.performAccessibilityAction(action, arguments);
    }

    /**
     * Adds chapter markers and SponsorBlock segments to the ones already shown. Null clears them all.
     */
    public void setSegments(List<SeekBarSegment> segments) {
        if (segments == null) {
            mChapterStarts.clear();
            mColoredSegments.clear();
            invalidate();
            return;
        }

        for (SeekBarSegment segment : segments) {
            if (segment.endProgress < 0 || segment.startProgress < 0 || segment.startProgress >= 1) {
                continue;
            }

            if (segment.color == mChapterMarkerColor) {
                mChapterStarts.add(segment.startProgress);
            } else {
                int color = mSegmentColors.get(segment.color, segment.color);
                mColoredSegments.add(new ColoredSegment(segment.startProgress, Math.min(segment.endProgress, 1), color));
            }
        }

        Collections.sort(mChapterStarts);
        invalidate();
    }

    // Touch interceptor

    private int mScaledTouchSlop;
    private int mPaddingLeft;
    private int mPaddingRight;
    private int mTouchProgressOffset;
    private float mTouchDownX;
    private boolean mIsDragging;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                mTouchDownX = event.getX();
                startDrag(event);
                break;

            case MotionEvent.ACTION_MOVE:
                if (mIsDragging) {
                    trackTouchEvent(event);
                } else {
                    final float x = event.getX();
                    if (Math.abs(x - mTouchDownX) > mScaledTouchSlop) {
                        startDrag(event);
                    }
                }
                break;

            case MotionEvent.ACTION_UP:
                if (mIsDragging) {
                    trackTouchEvent(event);
                    onStopTrackingTouch();
                    setPressed(false);
                } else {
                    // Touch up when we never crossed the touch slop threshold should
                    // be interpreted as a tap-seek to that location.
                    onStartTrackingTouch();
                    trackTouchEvent(event);
                    onStopTrackingTouch();
                }
                // ProgressBar doesn't know to repaint the thumb drawable
                // in its inactive state when the touch stops (because the
                // value has not apparently changed)
                invalidate();
                break;

            case MotionEvent.ACTION_CANCEL:
                if (mIsDragging) {
                    onStopTrackingTouch();
                    setPressed(false);
                }
                invalidate(); // see above explanation
                break;
        }
        return true;
    }

    private void startDrag(MotionEvent event) {
        setPressed(true);

        onStartTrackingTouch();
        trackTouchEvent(event);
    }

    private void setHotspot(float x, float y) {
        if (VERSION.SDK_INT < 21) {
            return;
        }

        final Drawable bg = getBackground();
        if (bg != null) {
            bg.setHotspot(x, y);
        }
    }

    private void trackTouchEvent(MotionEvent event) {
        final int x = Math.round(event.getX());
        final int y = Math.round(event.getY());
        final int width = getWidth();
        final int availableWidth = width;

        final float scale;
        float progress = 0.0f;
        if (x < mPaddingLeft) {
            scale = 0.0f;
        } else if (x > width - mPaddingRight) {
            scale = 1.0f;
        } else {
            scale = (x - mPaddingLeft) / (float) availableWidth;
            progress = mTouchProgressOffset;
        }

        final int range = getMax() - getMin();
        progress += scale * range + getMin();

        setHotspot(x, y);
        setProgress(Math.round(progress));
        if (mAccessibilitySeekListener != null) {
            mAccessibilitySeekListener.onAccessibilitySeekProgress(mProgress);
        }
    }

    /**
     * This is called when the user has started touching this widget.
     */
    void onStartTrackingTouch() {
        mIsDragging = true;
    }

    /**
     * This is called when the user either releases his touch or the touch is
     * canceled.
     */
    void onStopTrackingTouch() {
        mIsDragging = false;
    }

    public synchronized int getMin() {
        return 0;
    }
}
