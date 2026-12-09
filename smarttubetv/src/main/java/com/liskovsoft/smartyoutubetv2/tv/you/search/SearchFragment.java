package com.liskovsoft.smartyoutubetv2.tv.you.search;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.leanback.widget.BaseGridView;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.you.channel.FaceSpan;
import com.liskovsoft.smartyoutubetv2.tv.you.channel.PageChrome;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.List;

/**
 * Search screen of Search.dc.html: the field with an accent caret and the voice button, the on-screen
 * keyboard, suggestions from the tags provider and the results below, or "nothing found"
 * (States.dc.html). A remote with letters or a USB keyboard types into the field as well, and the
 * system keyboard opens from the field itself.
 */
public class SearchFragment extends Fragment implements SearchView {
    private static final int COLLAPSE_DP = 272;
    private static final int MAX_SUGGESTIONS = 5;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private SearchPresenter mPresenter;
    private SearchData mSearchData;
    private CrashRestorer mCrashRestorer;
    private VoiceInput mVoice;
    private SearchResultsAdapter mResults;
    private MediaServiceSearchTagProvider mTagsProvider;
    private View mPanel;
    private View mBody;
    private View mCaret;
    private View mSkeleton;
    private View mNothing;
    private TextView mNothingTitle;
    private TextView mVoiceLabel;
    private EditText mText;
    private SearchKeyboardView mKeyboard;
    private LinearLayout mSuggestions;
    private VerticalGridView mResultsList;
    private String mSubmittedQuery;
    private boolean mIsFragmentCreated;
    private boolean mLoading;
    private boolean mCollapsed;
    private boolean mFocusResults;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mPresenter = SearchPresenter.instance(getContext());
        mPresenter.setView(this);
        mSearchData = SearchData.instance(getContext());
        mResults = new SearchResultsAdapter(mPresenter);
        mVoice = new VoiceInput(this, new VoiceInput.Callback() {
            @Override
            public void onPartialResult(String text) {
                setText(text);
            }

            @Override
            public void onResult(String text) {
                submit(text);
            }

            @Override
            public void onListening(boolean listening) {
                mVoiceLabel.setText(listening ? R.string.you_search_listening : R.string.you_search_voice);
            }
        });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.you_search_page, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mPanel = view.findViewById(R.id.you_search_panel);
        mBody = view.findViewById(R.id.you_search_body);
        mCaret = view.findViewById(R.id.you_search_caret);
        mSkeleton = view.findViewById(R.id.you_search_skeleton);
        mNothing = view.findViewById(R.id.you_search_nothing);
        mNothingTitle = view.findViewById(R.id.you_search_nothing_title);
        mVoiceLabel = view.findViewById(R.id.you_search_voice_label);
        mText = view.findViewById(R.id.you_search_text);
        mKeyboard = view.findViewById(R.id.you_search_keyboard);
        mSuggestions = view.findViewById(R.id.you_search_suggestions);
        mResultsList = view.findViewById(R.id.you_search_results);

        PageChrome.bindTopBar(view, null, getString(R.string.you_search));
        setupField();
        setupKeyboard();
        setupResults();
        view.findViewById(R.id.you_search_voice).setOnClickListener(v -> mVoice.start());
        view.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) ->
                setCollapsed(newFocus != null && PageChrome.contains(mBody, newFocus)));

        View firstKey = mKeyboard.getFirstKey();
        firstKey.post(firstKey::requestFocus);

        mPresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restorePlayback();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        mCrashRestorer.persistVideo(outState, mPresenter.getCurrentVideo());
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void onPause() {
        super.onPause();
        mVoice.release();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);
        mPresenter.onViewDestroyed();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        mVoice.onActivityResult(requestCode, resultCode, data);
    }

    public void onFinish() {
        mPresenter.onFinish();
    }

    /**
     * A key nothing on the screen used: printable characters and Delete go to the field.
     * @return whether the key was taken
     */
    public boolean onUnhandledKey(KeyEvent event) {
        if (mText == null || mText.hasFocus()) {
            return false;
        }

        if (event.getKeyCode() == KeyEvent.KEYCODE_DEL) {
            backspace();
            return true;
        }

        int codePoint = event.getUnicodeChar();

        if (codePoint > 0 && !Character.isISOControl(codePoint)) {
            mText.append(new String(Character.toChars(codePoint)));
            return true;
        }

        return false;
    }

    @Override
    public void updateSearch(VideoGroup group) {
        mResults.update(group);

        if (mResults.isEmpty()) {
            return;
        }

        YouMotion.setShown(mNothing, false);
        YouMotion.setShown(mSkeleton, false);

        if (mFocusResults) {
            mFocusResults = false;
            mResultsList.requestFocus();
        }
    }

    @Override
    public void clearSearch() {
        mResults.clear();
        YouMotion.setShown(mNothing, false);
    }

    @Override
    public void clearSearchTags() {
        removeSuggestions(0);
    }

    @Override
    public void removeSearchTag(Tag tag) {
        View row = mSuggestions.findViewWithTag(tag);

        if (row != null) {
            if (row.hasFocus()) {
                mKeyboard.getFirstKey().requestFocus();
            }
            mSuggestions.removeView(row);
        }
    }

    @Override
    public void setTagsProvider(MediaServiceSearchTagProvider provider) {
        mTagsProvider = provider;
        loadSuggestions(getSearchText());
    }

    @Override
    public void showProgressBar(boolean show) {
        // Presenters may call it from a background thread.
        mHandler.post(() -> {
            boolean finished = mLoading && !show;
            mLoading = show;
            YouMotion.setShown(mSkeleton, show && mResults.isEmpty());

            // A search cancelled for a new one ends just before the new one starts: with a search still
            // running, nothing has been found yet.
            if (finished && mResults.isEmpty() && !TextUtils.isEmpty(mSubmittedQuery) && !mPresenter.hasPendingActions()) {
                mNothingTitle.setText(getString(R.string.you_search_nothing_found, mSubmittedQuery));
                YouMotion.setShown(mNothing, true);
            }
        });
    }

    @Override
    public void startSearch(String searchText) {
        if (searchText != null) {
            submit(searchText);
        } else {
            mKeyboard.getFirstKey().requestFocus();
            loadSuggestions(getSearchText());
        }
    }

    @Override
    public String getSearchText() {
        return mText.getText().toString();
    }

    @Override
    public void startVoiceRecognition() {
        mVoice.start();
    }

    @Override
    public void finishReally() {
        LeanbackActivity activity = (LeanbackActivity) getActivity();

        if (activity != null) {
            activity.finishReally();
        }
    }

    private void setupField() {
        if (mSearchData.isTypingCorrectionDisabled()) {
            mText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        }

        mText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                loadSuggestions(s.toString());
            }
        });
        mText.setOnEditorActionListener((v, actionId, event) -> {
            hideSystemKeyboard();
            submit(getSearchText());
            return true;
        });
        // The field shows its own blinking caret while it has focus, the static accent one otherwise.
        mText.setOnFocusChangeListener((v, hasFocus) -> {
            mText.setCursorVisible(hasFocus);
            mCaret.setVisibility(hasFocus ? View.INVISIBLE : View.VISIBLE);
            if (hasFocus) {
                mText.setSelection(mText.length());
            }
        });
    }

    private void setupKeyboard() {
        mKeyboard.setListener(new SearchKeyboardView.Listener() {
            @Override
            public void onText(String text) {
                mText.append(text);
            }

            @Override
            public void onBackspace() {
                backspace();
            }

            @Override
            public void onSearch() {
                submit(getSearchText());
            }
        });
    }

    private void setupResults() {
        mResultsList.setVerticalSpacing(YouViews.dp(getContext(), 32));
        mResultsList.setWindowAlignment(BaseGridView.WINDOW_ALIGN_BOTH_EDGE);
        mResultsList.setWindowAlignmentOffset(0);
        mResultsList.setWindowAlignmentOffsetPercent(0);
        mResultsList.setItemAlignmentOffsetPercent(0);
        mResultsList.setAdapter(mResults);
    }

    private void submit(String query) {
        if (TextUtils.isEmpty(query) || query.trim().isEmpty()) {
            return;
        }

        if (!query.equals(getSearchText())) {
            setText(query);
        }

        mSubmittedQuery = query;
        mFocusResults = mSearchData.isFocusOnResultsEnabled();
        mPresenter.onSearch(query);
    }

    private void setText(String text) {
        mText.setText(text);
        mText.setSelection(mText.length());
    }

    private void backspace() {
        Editable text = mText.getText();
        int end = text.length();

        if (end > 0) {
            text.delete(end - Character.charCount(Character.codePointBefore(text, end)), end);
        }
    }

    private void hideSystemKeyboard() {
        InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(mText.getWindowToken(), 0);
        }
    }

    private void loadSuggestions(String query) {
        if (mTagsProvider != null) {
            mTagsProvider.search(query, this::showSuggestions);
        }
    }

    private void showSuggestions(List<Tag> tags) {
        if (getContext() == null) {
            return;
        }

        int count = tags != null ? Math.min(tags.size(), MAX_SUGGESTIONS) : 0;
        String typed = getSearchText();
        LayoutInflater inflater = LayoutInflater.from(getContext());

        // The rows there are take the new suggestions in place, so the focus stays on the row the user is on.
        for (int i = 0; i < count; i++) {
            Tag tag = tags.get(i);
            View row = mSuggestions.getChildAt(i);

            if (row == null) {
                row = inflater.inflate(R.layout.you_search_suggestion, mSuggestions, false);
                // 4 dp between the visible rows; each row carries 5 dp of ring space above and below.
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) row.getLayoutParams();
                lp.topMargin = i > 0 ? -YouViews.dp(getContext(), 6) : 0;
                mSuggestions.addView(row, lp);
            }

            ((TextView) row.findViewById(R.id.you_search_suggestion_text)).setText(highlight(tag.tag, typed));
            row.setTag(tag);
            row.setOnClickListener(v -> submit(tag.tag));
            row.setOnLongClickListener(v -> {
                mPresenter.onTagLongClicked(tag);
                return true;
            });
        }

        removeSuggestions(count);
    }

    /** Removes the rows from {@code from} on. */
    private void removeSuggestions(int from) {
        // A removed view takes focus with it; keep it on the last row left, or on the keyboard.
        View focused = mSuggestions.getFocusedChild();
        if (focused != null && mSuggestions.indexOfChild(focused) >= from) {
            (from > 0 ? mSuggestions.getChildAt(from - 1) : mKeyboard.getFirstKey()).requestFocus();
        }
        mSuggestions.removeViews(from, mSuggestions.getChildCount() - from);
    }

    /** The typed part as is, the completion in bold white. */
    private CharSequence highlight(String suggestion, String typed) {
        SpannableString text = new SpannableString(suggestion);
        int start = suggestion.regionMatches(true, 0, typed, 0, typed.length()) ? typed.length() : 0;

        if (start < suggestion.length()) {
            text.setSpan(new FaceSpan(YouFonts.get(getContext(), YouFonts.BODY_BOLD)), start, suggestion.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(getContext(), R.color.you_text)),
                    start, suggestion.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        return text;
    }

    private void setCollapsed(boolean collapsed) {
        if (collapsed == mCollapsed) {
            return;
        }

        mCollapsed = collapsed;
        float y = collapsed ? -YouViews.dp(getContext(), COLLAPSE_DP) : 0;
        PageChrome.slide(mPanel, y);
        PageChrome.slide(mBody, y);
    }
}
