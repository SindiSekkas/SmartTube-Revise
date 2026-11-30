package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * TextView in one of the interface faces, set with {@code app:youFont}.
 */
public class YouText extends TextView {
    public YouText(Context context) {
        this(context, null);
    }

    public YouText(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public YouText(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        int face = YouFonts.BODY;

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.YouText, defStyleAttr, 0);
            face = a.getInt(R.styleable.YouText_youFont, YouFonts.BODY);
            a.recycle();
        }

        setIncludeFontPadding(false);
        setFace(face);
    }

    public void setFace(int face) {
        setTypeface(YouFonts.get(getContext(), face));
    }
}
