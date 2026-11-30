package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextClock;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.List;

/**
 * Logo, section tabs, search, account and clock (Main.dc.html header).
 * Moving focus across the tabs opens the section after a short pause, so the feed doesn't
 * reload for every tab the remote walks past.
 */
public class TopBarView extends LinearLayout {
    private static final long SELECT_DELAY_MS = 350;

    public interface Listener {
        void onTabSelected(int index);

        void onSearchClicked();

        void onAccountClicked();
    }

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private LinearLayout mTabs;
    private YouText mAccount;
    private Listener mListener;
    private int mSelected = -1;
    private Runnable mPendingSelect;

    public TopBarView(Context context) {
        super(context);
    }

    public TopBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mTabs = findViewById(R.id.you_top_tabs);
        mAccount = findViewById(R.id.you_top_account);

        YouText logo = findViewById(R.id.you_top_logo);
        logo.setText(wordmark(getContext()));

        TextClock clock = findViewById(R.id.you_top_clock);
        clock.setTypeface(YouFonts.get(getContext(), YouFonts.DISPLAY));

        findViewById(R.id.you_top_search).setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onSearchClicked();
            }
        });
        mAccount.setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onAccountClicked();
            }
        });
        setAccount(null);
    }

    /** "you." with the dot in the accent colour. */
    public static CharSequence wordmark(Context context) {
        SpannableString text = new SpannableString("you.");
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(context, R.color.you_accent)),
                3, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    public void setTabs(List<? extends CharSequence> titles, int selected) {
        mTabs.removeAllViews();

        for (int i = 0; i < titles.size(); i++) {
            mTabs.addView(createTab(titles.get(i), i));
        }

        mSelected = -1;
        setSelectedTab(selected);
    }

    public int getTabCount() {
        return mTabs.getChildCount();
    }

    public int getSelectedTab() {
        return mSelected;
    }

    public View getTab(int index) {
        return index >= 0 && index < mTabs.getChildCount() ? mTabs.getChildAt(index) : null;
    }

    public void setSelectedTab(int index) {
        if (index == mSelected) {
            return;
        }

        for (int i = 0; i < mTabs.getChildCount(); i++) {
            YouText tab = (YouText) mTabs.getChildAt(i);
            boolean selected = i == index;
            tab.setSelected(selected);
            tab.setFace(selected ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);
            // The open tab carries the accent dot and is 2 dp wider on the right (Main.dc.html).
            int ring = YouViews.dp(getContext(), 5);
            tab.setPadding(ring + YouViews.dp(getContext(), 11), 0,
                    ring + YouViews.dp(getContext(), selected ? 13 : 11), 0);
            tab.setCompoundDrawablesWithIntrinsicBounds(
                    selected ? ContextCompat.getDrawable(getContext(), R.drawable.you_dot_accent) : null, null, null, null);
        }

        mSelected = index;
    }

    /** Shows the first letter of the signed-in account, or a person icon when signed out. */
    public void setAccount(CharSequence name) {
        if (TextUtils.isEmpty(name)) {
            Drawable icon = ContextCompat.getDrawable(getContext(), R.drawable.you_ic_user).mutate();
            icon.setColorFilter(ContextCompat.getColor(getContext(), R.color.you_text), PorterDuff.Mode.SRC_IN);
            LayerDrawable fill = new LayerDrawable(new Drawable[] {
                    YouDrawables.oval(ContextCompat.getColor(getContext(), R.color.you_card)), icon});
            int inset = YouViews.dp(getContext(), 7.5f);
            fill.setLayerInset(1, inset, inset, inset, inset);
            mAccount.setText("");
            mAccount.setBackground(YouDrawables.ringed(getContext(), fill));
            return;
        }

        int[] tint = YouDrawables.tintFor(getContext(), name);
        mAccount.setText(name.subSequence(0, 1).toString().toUpperCase());
        mAccount.setTextColor(tint[1]);
        mAccount.setBackground(YouDrawables.ringed(getContext(), YouDrawables.oval(tint[0])));
    }

    private YouText createTab(CharSequence title, int index) {
        YouText tab = new YouText(getContext());
        int ring = YouViews.dp(getContext(), 5);
        int padH = YouViews.dp(getContext(), 11) + ring;

        LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        if (index > 0) {
            // 4 dp between the visible pills; each tab carries 5 dp of ring space on both sides.
            lp.leftMargin = -YouViews.dp(getContext(), 6);
        }
        tab.setLayoutParams(lp);
        tab.setGravity(Gravity.CENTER_VERTICAL);
        tab.setPadding(padH, 0, padH, 0);
        tab.setCompoundDrawablePadding(YouViews.dp(getContext(), 6));
        tab.setText(title);
        tab.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.you_text_body));
        tab.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.you_tab_text));
        tab.setBackgroundResource(R.drawable.you_tab_bg);
        tab.setFocusable(true);
        tab.setFace(YouFonts.BODY_SEMIBOLD);

        tab.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                scheduleSelect(index);
            }
        });
        tab.setOnClickListener(v -> select(index));
        return tab;
    }

    private void scheduleSelect(int index) {
        if (mPendingSelect != null) {
            mHandler.removeCallbacks(mPendingSelect);
        }
        mPendingSelect = () -> select(index);
        mHandler.postDelayed(mPendingSelect, SELECT_DELAY_MS);
    }

    private void select(int index) {
        if (mPendingSelect != null) {
            mHandler.removeCallbacks(mPendingSelect);
            mPendingSelect = null;
        }
        boolean changed = index != mSelected;
        setSelectedTab(index);
        if (changed && mListener != null) {
            mListener.onTabSelected(index);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        mHandler.removeCallbacksAndMessages(null);
    }
}
