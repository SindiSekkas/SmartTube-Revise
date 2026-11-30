package com.liskovsoft.smartyoutubetv2.tv.you.search;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * On-screen keyboard of Search.dc.html: twelve 36 dp keys a row, three rows of characters and a row
 * with digits, layout, space and the accent "Search" key. English QWERTY and Russian ЙЦУКЕН share
 * the grid, so switching layouts only relabels the keys and focus stays where it was.
 */
public class SearchKeyboardView extends LinearLayout {
    public interface Listener {
        void onText(String text);

        void onBackspace();

        void onSearch();
    }

    private static final String[][] ENGLISH = {
            {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p", "'", "-"},
            {"a", "s", "d", "f", "g", "h", "j", "k", "l", "@", "#"},
            {"z", "x", "c", "v", "b", "n", "m", "!", "?", "&", ",", "."}
    };
    private static final String[][] RUSSIAN = {
            {"й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х", "ъ"},
            {"ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э"},
            {"я", "ч", "с", "м", "и", "т", "ь", "б", "ю", "ё", ",", "."}
    };
    private static final String[][] DIGITS = {
            {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "+"},
            {"@", "#", "$", "%", "&", "*", "(", ")", "/", "=", ":"},
            {"!", "?", "'", "\"", "_", ";", "~", "[", "]", "|", ",", "."}
    };
    private static final int KEY_DP = 36;
    private static final int GAP_DP = 5;
    /** Every key is 4 dp larger than its visible shape on each side; the ring is drawn there. */
    private static final int RING_DP = 4;

    private final YouText[][] mCharKeys = new YouText[3][];
    private YouText mModeKey;
    private YouText mLanguageKey;
    private Listener mListener;
    private boolean mRussian;
    private boolean mDigits;

    public SearchKeyboardView(Context context) {
        this(context, null);
    }

    public SearchKeyboardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setClipChildren(false);

        mRussian = "ru".equals(getResources().getConfiguration().locale.getLanguage());

        for (int row = 0; row < 3; row++) {
            LinearLayout keys = addRow();
            mCharKeys[row] = new YouText[ENGLISH[row].length];

            for (int col = 0; col < mCharKeys[row].length; col++) {
                YouText key = createKey(keys, 1, R.drawable.you_search_key_normal);
                key.setOnClickListener(v -> onText(((YouText) v).getText().toString()));
                mCharKeys[row][col] = key;
            }

            if (row == 1) {
                addBackspace(keys);
            }
        }

        LinearLayout bottom = addRow();
        mModeKey = createFunctionKey(bottom, 2, R.drawable.you_search_key_muted, R.color.you_text_secondary);
        mModeKey.setOnClickListener(v -> {
            mDigits = !mDigits;
            relabel();
        });
        mLanguageKey = createFunctionKey(bottom, 2, R.drawable.you_search_key_muted, R.color.you_text_secondary);
        mLanguageKey.setOnClickListener(v -> {
            mRussian = !mRussian;
            mDigits = false;
            relabel();
        });
        YouText space = createFunctionKey(bottom, 6, R.drawable.you_search_key_muted, R.color.you_text_secondary);
        space.setText(R.string.you_search_key_space);
        space.setOnClickListener(v -> onText(" "));
        YouText search = createFunctionKey(bottom, 2, R.drawable.you_search_key_primary, R.color.you_on_accent);
        search.setText(R.string.you_search_key_search);
        search.setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onSearch();
            }
        });

        relabel();
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    /** The first letter key, where focus starts. */
    public View getFirstKey() {
        return mCharKeys[0][0];
    }

    private void relabel() {
        String[][] layout = mDigits ? DIGITS : mRussian ? RUSSIAN : ENGLISH;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < mCharKeys[row].length; col++) {
                mCharKeys[row][col].setText(layout[row][col]);
            }
        }

        // Each switch key names the layout it opens.
        mModeKey.setText(!mDigits ? "123" : mRussian ? "АБВ" : "ABC");
        mLanguageKey.setText(mRussian ? "EN" : "RU");
    }

    private void onText(String text) {
        if (mListener != null) {
            mListener.onText(text);
        }
    }

    private LinearLayout addRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setClipChildren(false);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = getChildCount() > 0 ? dp(GAP_DP - 2 * RING_DP) : 0;
        addView(row, lp);
        return row;
    }

    private YouText createKey(LinearLayout row, int span, int backgroundResId) {
        YouText key = new YouText(getContext());
        key.setGravity(Gravity.CENTER);
        key.setFocusable(true);
        key.setBackgroundResource(backgroundResId);
        key.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        key.setTextColor(ContextCompat.getColor(getContext(), R.color.you_text));
        key.setFace(YouFonts.BODY_SEMIBOLD);
        row.addView(key, keyParams(row, span));
        return key;
    }

    private YouText createFunctionKey(LinearLayout row, int span, int backgroundResId, int textColorResId) {
        YouText key = createKey(row, span, backgroundResId);
        key.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        key.setTextColor(ContextCompat.getColor(getContext(), textColorResId));
        key.setFace(YouFonts.BODY_BOLD);
        return key;
    }

    private void addBackspace(LinearLayout row) {
        ImageView key = new ImageView(getContext());
        key.setFocusable(true);
        key.setBackgroundResource(R.drawable.you_search_key_muted);
        key.setImageResource(R.drawable.you_ic_backspace);
        key.setColorFilter(ContextCompat.getColor(getContext(), R.color.you_text_secondary));
        int padding = dp(RING_DP + 10);
        key.setPadding(padding, padding, padding, padding);
        key.setContentDescription(getResources().getString(R.string.you_search_key_backspace));
        key.setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onBackspace();
            }
        });
        row.addView(key, keyParams(row, 1));
    }

    /** {@code span} keys wide with the gaps between them, plus the ring space; keys overlap by their ring space. */
    private LayoutParams keyParams(LinearLayout row, int span) {
        LayoutParams lp = new LayoutParams(dp(span * KEY_DP + (span - 1) * GAP_DP + 2 * RING_DP), dp(KEY_DP + 2 * RING_DP));
        lp.leftMargin = row.getChildCount() > 0 ? dp(GAP_DP - 2 * RING_DP) : 0;
        return lp;
    }

    private int dp(float value) {
        return YouViews.dp(getContext(), value);
    }
}
