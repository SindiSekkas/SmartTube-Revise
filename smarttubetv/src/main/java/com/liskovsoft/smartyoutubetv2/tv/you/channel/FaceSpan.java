package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;

/**
 * Sets one of the interface faces on a part of a text (TypefaceSpan takes a Typeface only from API 28).
 */
public class FaceSpan extends MetricAffectingSpan {
    private final Typeface mTypeface;

    public FaceSpan(Typeface typeface) {
        mTypeface = typeface;
    }

    @Override
    public void updateDrawState(TextPaint paint) {
        paint.setTypeface(mTypeface);
    }

    @Override
    public void updateMeasureState(TextPaint paint) {
        paint.setTypeface(mTypeface);
    }
}
