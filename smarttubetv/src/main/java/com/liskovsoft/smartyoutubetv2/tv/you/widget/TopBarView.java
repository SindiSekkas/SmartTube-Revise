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
 * reload for every tab the remote walks past. The fill follows the focus at once, and goes back
 * to the open section if the focus leaves the tabs before the pause is over.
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
    /** The tab of the open section. */
    private int mSelected = -1;
    /** The tab drawn as open: the focused one at once, while its section opens after the pause. */
    private int mHighlighted = -1;
    private int mPendingIndex = -1;
    private Runnable mPendingSelect;
    /** The account shown, "" when signed out. */
    private String mAccountName;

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

        // The tabs were rebuilt: a pending index points at the old ones.
        cancelSelect();
        mSelected = -1;
        mHighlighted = -1;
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

    /** Marks the tab of the open section. */
    public void setSelectedTab(int index) {
        mSelected = index;
        highlight(index);
    }

    private void highlight(int index) {
        if (index == mHighlighted) {
            return;
        }

        // Only the fill and the text colour mark the open tab, so no tab changes its width and the bar stays put.
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            mTabs.getChildAt(i).setSelected(i == index);
        }

        mHighlighted = index;
    }

    /** Shows the first letter of the signed-in account, or a person icon when signed out. */
    public void setAccount(CharSequence name) {
        String account = TextUtils.isEmpty(name) ? "" : name.toString();

        // Called on every return to the screen: a new background would restart the focus ring's fade.
        if (account.equals(mAccountName)) {
            return;
        }

        mAccountName = account;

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
            // 12 dp between the visible pills. Each tab's focus ring stands 5 dp out of its pill, so
            // two rings never meet, even while one fades out and the next fades in.
            lp.leftMargin = YouViews.dp(getContext(), 2);
        }
        tab.setLayoutParams(lp);
        tab.setGravity(Gravity.CENTER_VERTICAL);
        tab.setPadding(padH, 0, padH, 0);
        tab.setText(title);
        tab.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.you_text_body));
        tab.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.you_tab_text));
        tab.setBackgroundResource(R.drawable.you_tab_bg);
        tab.setFocusable(true);
        tab.setFace(YouFonts.BODY_SEMIBOLD);

        tab.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                highlight(index);
                scheduleSelect(index);
            } else {
                // Checked once the focus has landed, on another tab or outside them.
                post(this::dropSelectIfTabsLeft);
            }
        });
        tab.setOnClickListener(v -> select(index));
        return tab;
    }

    private void scheduleSelect(int index) {
        cancelSelect();
        mPendingIndex = index;
        mPendingSelect = () -> select(index);
        mHandler.postDelayed(mPendingSelect, SELECT_DELAY_MS);
    }

    private void cancelSelect() {
        if (mPendingSelect != null) {
            mHandler.removeCallbacks(mPendingSelect);
            mPendingSelect = null;
        }
        mPendingIndex = -1;
    }

    /**
     * The focus left the tabs before the pause was over (down into the feed, to search or "More"):
     * the open section stays, so nothing changes under the focus, and the fill goes back to it.
     */
    private void dropSelectIfTabsLeft() {
        View focused = mTabs.getFocusedChild();

        if (focused != null && mTabs.indexOfChild(focused) == mPendingIndex) {
            return;
        }

        cancelSelect();
        highlight(mSelected);
    }

    private void select(int index) {
        cancelSelect();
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
