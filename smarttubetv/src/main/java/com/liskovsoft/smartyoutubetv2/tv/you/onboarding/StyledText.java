package com.liskovsoft.smartyoutubetv2.tv.you.onboarding;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;

/**
 * Strings with one styled part, like the address in "or open yt.be/activate and enter the code".
 * The part fills the string's single %s and gets its own face and colour.
 */
public final class StyledText {
    private StyledText() {
    }

    /**
     * @param face one of {@link YouFonts} faces
     * @param colorRes colour of the part, 0 to keep the text colour
     */
    public static CharSequence format(Context context, int stringRes, CharSequence part, int face, int colorRes) {
        String template = context.getString(stringRes);
        int start = template.indexOf("%s");
        SpannableStringBuilder text = new SpannableStringBuilder(template);

        if (start < 0) {
            return text;
        }

        text.replace(start, start + 2, part);
        int end = start + part.length();
        text.setSpan(new FaceSpan(YouFonts.get(context, face)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        if (colorRes != 0) {
            text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(context, colorRes)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        return text;
    }

    /** TypefaceSpan takes a Typeface only from Android 9, so the face is applied by hand. */
    private static final class FaceSpan extends MetricAffectingSpan {
        private final Typeface mTypeface;

        FaceSpan(Typeface typeface) {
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
}
