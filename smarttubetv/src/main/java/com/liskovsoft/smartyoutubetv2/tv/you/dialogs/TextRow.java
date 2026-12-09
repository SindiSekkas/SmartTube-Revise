package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.view.View;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * A row that is only text: a section label, a heading, a paragraph or a status line,
 * depending on the layout it is drawn with.
 */
public final class TextRow extends Row {
    private final int mLayout;
    private final CharSequence mText;

    public TextRow(int layout, CharSequence text) {
        mLayout = layout;
        mText = text;
    }

    @Override
    public int getLayout() {
        return mLayout;
    }

    @Override
    public void bind(View view) {
        ((TextView) view.findViewById(R.id.you_dialog_title)).setText(mText);
    }
}
