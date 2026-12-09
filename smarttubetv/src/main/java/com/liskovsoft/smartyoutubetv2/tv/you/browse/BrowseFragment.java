package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;

import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.PasswordError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.SignInError;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection;
import com.liskovsoft.smartyoutubetv2.tv.you.settings.SettingsLauncher;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.ArrayList;
import java.util.List;

/**
 * The Browse screen, Main.dc.html: the top bar with the presenter's sections as tabs (the ones that
 * don't fit go into a "More" popover) over the feed of the open section, with the loading and error
 * states of States.dc.html. Row sections use {@link RowsPane}, grids {@link GridPane} and Channels
 * {@link ChannelsPane}.
 */
public class BrowseFragment extends Fragment implements BrowseView {
    /** Main.dc.html fits six sections before "More". */
    private static final int MAX_TABS = 6;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mApplyTabs = this::applyTabs;
    private final List<BrowseSection> mSections = new ArrayList<>();
    private final List<BrowseSection> mTabs = new ArrayList<>();
    private final List<BrowseSection> mMore = new ArrayList<>();
    private final SparseArray<View> mPanes = new SparseArray<>();
    private BrowsePresenter mPresenter;
    private CrashRestorer mCrashRestorer;
    private TopBarView mTopBar;
    private FrameLayout mContent;
    private SkeletonView mSkeleton;
    private View mError;
    private View mErrorAction;
    private View mErrorSearch;
    private View mLoading;
    private MoreMenu mMoreMenu;
    private BrowseSection mSection;
    private VideoSection mPane;
    private int mPaneType = -1;
    private boolean mIsLoading;
    private boolean mFocusOnContent;
    /** What had the focus in the top bar when it was asked into the feed; moving on from it calls that off. */
    private View mFocusFrom;
    private boolean mIsFragmentCreated;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mPresenter = BrowsePresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.you_browse_fragment, container, false);

        mTopBar = root.findViewById(R.id.you_browse_top_bar);
        mContent = root.findViewById(R.id.you_browse_content);
        mSkeleton = root.findViewById(R.id.you_browse_skeleton);
        mError = root.findViewById(R.id.you_browse_error);
        mErrorAction = root.findViewById(R.id.you_browse_error_action);
        mErrorSearch = root.findViewById(R.id.you_browse_error_search);
        mErrorSearch.setOnClickListener(v -> SearchPresenter.instance(getContext()).startSearch(null));
        mLoading = root.findViewById(R.id.you_browse_loading);
        mMoreMenu = new MoreMenu(root.findViewById(R.id.you_browse_more), this::openAndEnter);
        mTopBar.setListener(new TopBarListener());
        updateAccount();

        return root;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPresenter.onViewInitialized();

        mCrashRestorer.restoreHeader((index, video) -> {
            selectSection(index, true);
            selectSectionItem(video);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        mCrashRestorer.persistHeaderIndex(outState, mSections.indexOf(mSection));
        mCrashRestorer.persistVideo(outState, mPresenter.getCurrentVideo());
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
        updateAccount();
    }

    @Override
    public void onPause() {
        super.onPause();

        if (!mIsFragmentCreated) {
            mPresenter.onViewPaused();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mPresenter.onViewDestroyed();
    }

    /**
     * Back closes the "More" menu, then goes from the feed up to the tab of the open section.
     * Returns false on the tabs, where Back keeps its usual meaning (exit).
     */
    public boolean onBackPressed() {
        if (mMoreMenu.isShown()) {
            mMoreMenu.hide();
            return true;
        }

        if (mContent.hasFocus()) {
            mFocusOnContent = false;
            focusSelectedTab();
            return true;
        }

        return false;
    }

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        int existing = mSections.indexOf(section);

        if (existing != -1 && (index == -1 || existing == index)) {
            return;
        }

        if (existing != -1) {
            mSections.remove(existing);
        }

        if (index == -1 || index > mSections.size()) {
            mSections.add(section);
        } else {
            mSections.add(index, section);
        }

        scheduleTabs();
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (section != null && mSections.remove(section)) {
            scheduleTabs();
        }
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        scheduleTabs();
        // Sections are rebuilt when the account changes.
        updateAccount();
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index < 0 || mSections.isEmpty() || mTopBar == null) {
            return;
        }

        BrowseSection section = mSections.get(Math.min(index, mSections.size() - 1));

        // Settings open from the account button, never as a section here.
        if (section.getType() == BrowseSection.TYPE_SETTINGS_GRID) {
            section = firstFeedSection();
        }

        if (section == null) {
            return;
        }

        mFocusOnContent = focusOnContent;
        mFocusFrom = mTopBar.findFocus();
        openSection(section);
        focusContentIfNeeded();
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (mContent == null || group == null || mSection == null) {
            return;
        }

        // Playlists switch between rows and a grid while the section stays open.
        if (mSection.getType() != mPaneType) {
            changeContent(() -> showPane(mSection));
        }

        if (mPane == null) {
            return;
        }

        changeContent(() -> {
            YouMotion.setShown(mError, false);
            revealPane((View) mPane);
            mPane.update(group);
        });
    }

    @Override
    public void updateSection(SettingsGroup group) {
        // Settings open from the account button (SettingsLauncher), never as a section of this screen.
    }

    @Override
    public void clearSection(BrowseSection section) {
        if (mPane != null) {
            changeContent(mPane::clear);
        }
    }

    @Override
    public void selectSectionItem(int index) {
        if (mPane != null && index >= 0) {
            mPane.setPosition(index);
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (mPane != null && item != null) {
            mPane.selectItem(item);
        }
    }

    @Override
    public void showError(ErrorFragmentData data) {
        if (mContent == null || data == null) {
            return;
        }

        changeContent(() -> {
            bindError(data);
            YouMotion.setShown(mError, true);
            if (mPane != null) {
                ((View) mPane).setVisibility(View.GONE);
            }
        });
    }

    @Override
    public void showProgressBar(boolean show) {
        // Presenters call this from background threads too.
        if (Looper.myLooper() == Looper.getMainLooper()) {
            setLoading(show);
        } else {
            mHandler.post(() -> setLoading(show));
        }
    }

    @Override
    public boolean isProgressBarShowing() {
        return mIsLoading;
    }

    @Override
    public void focusOnContent() {
        mFocusOnContent = true;
        mFocusFrom = mTopBar.findFocus();
        focusContentIfNeeded();
    }

    @Override
    public boolean isEmpty() {
        return mPane == null || mPane.isEmpty();
    }

    @Override
    public void updateBadge() {
        // The redesigned top bar has no badge: the clock takes its place.
    }

    private void openSection(BrowseSection section) {
        mSection = section;
        updateTabSelection();
        changeContent(() -> {
            showPane(section);
            mSkeleton.build(section.getType(), isHome(section), rowGap(section));

            boolean error = section.getType() == BrowseSection.TYPE_ERROR;
            if (error) {
                bindError((ErrorFragmentData) section.getData());
            }
            YouMotion.setShown(mError, error);
        });
        mPresenter.onSectionFocused(section.getId());
    }

    /**
     * Opens the section and moves into its feed as soon as there is something to focus. The open section
     * isn't loaded again: OK on its tab goes back into the feed where it was, or waits for the one on its
     * way. Only an open section with nothing to enter (an error, an empty feed) loads again.
     */
    private void openAndEnter(BrowseSection section) {
        mFocusOnContent = true;
        mFocusFrom = mTopBar.findFocus();

        if (!section.equals(mSection) || !mIsLoading && !focusContent()) {
            openSection(section);
        }

        focusContentIfNeeded();
    }

    /** Shows the pane for the section's type, creating it the first time, and empties the others. */
    private void showPane(BrowseSection section) {
        int type = section.getType();
        View pane = type == BrowseSection.TYPE_ERROR ? null : mPanes.get(type);

        if (pane == null && type != BrowseSection.TYPE_ERROR) {
            pane = createPane(type);
            mPanes.put(type, pane);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            if (pane instanceof GridPane) {
                params.topMargin = getResources().getDimensionPixelSize(R.dimen.you_browse_grid_top);
            }
            mContent.addView(pane, 0, params);
        }

        for (int i = 0; i < mPanes.size(); i++) {
            View other = mPanes.valueAt(i);
            if (other != pane) {
                other.setVisibility(View.GONE);
                ((VideoSection) other).clear();
            }
        }

        if (pane instanceof RowsPane) {
            ((RowsPane) pane).setStyle(isHome(section), rowGap(section));
        }

        if (pane != null) {
            revealPane(pane);
        }

        mPane = (VideoSection) pane;
        mPaneType = type;
    }

    /** A pane that comes back after another one or after an error fades in; an open pane stays as it is. */
    private static void revealPane(View pane) {
        if (pane.getVisibility() != View.VISIBLE) {
            pane.setVisibility(View.VISIBLE);
            YouMotion.fadeIn(pane);
        }
    }

    private View createPane(int type) {
        Context context = getContext();

        switch (type) {
            case BrowseSection.TYPE_ROW:
                return new RowsPane(context, mPresenter);
            case BrowseSection.TYPE_SHORTS_GRID:
                return GridPane.shorts(context, mPresenter);
            case BrowseSection.TYPE_MULTI_GRID:
                return new ChannelsPane(context, mPresenter);
            default:
                return GridPane.videos(context, mPresenter);
        }
    }

    /**
     * Runs a change of the feed. If it takes the focus away (the focused cards are gone), the focus
     * waits on the open section's tab and comes back once there is something to focus again;
     * it never lands on another tab, which would open that section.
     */
    private void changeContent(Runnable change) {
        boolean hadFocus = mContent.hasFocus();

        change.run();
        updateState();

        // An emptied pane keeps the focus until its next layout and then holds it itself, with no ring
        // anywhere: that focus is gone too.
        boolean lost = !mContent.hasFocus() || mPane != null && mPane.isEmpty() && ((View) mPane).hasFocus();

        if (hadFocus && lost) {
            focusSelectedTab();
            mFocusOnContent = true;
            mFocusFrom = mTopBar.findFocus();
        }

        focusContentIfNeeded();
    }

    private void focusContentIfNeeded() {
        if (!mFocusOnContent) {
            return;
        }

        // The remote moved on in the top bar (another tab, search, the account) while the feed was on its way:
        // the focus stays there.
        View focused = mTopBar.findFocus();
        if (focused != null && focused != mFocusFrom && focused != mTopBar.getTab(mTopBar.getSelectedTab())) {
            mFocusOnContent = false;
            return;
        }

        if (focusContent()) {
            mFocusOnContent = false;
        }
    }

    private boolean focusContent() {
        if (mMoreMenu.isShown()) {
            return false;
        }

        if (YouMotion.isShown(mError)) {
            return mErrorAction.getVisibility() == View.VISIBLE && mErrorAction.requestFocus();
        }

        return mPane != null && !mPane.isEmpty() && ((View) mPane).requestFocus();
    }

    private void focusSelectedTab() {
        View tab = mTopBar.getTab(mTopBar.getSelectedTab());

        if (tab != null) {
            tab.requestFocus();
        }
    }

    private void setLoading(boolean loading) {
        mIsLoading = loading;

        if (mContent != null) {
            updateState();
        }
    }

    /** Placeholders while the section is empty, a quiet spinner in the corner while it appends. */
    private void updateState() {
        boolean error = YouMotion.isShown(mError);
        boolean empty = mPane == null || mPane.isEmpty();

        YouMotion.setShown(mSkeleton, mIsLoading && empty && !error);
        YouMotion.setShown(mLoading, mIsLoading && !empty && !error);

        // The error takes the skeleton's place at once: fading out under it, the placeholder cards show
        // through its text.
        if (error && mSkeleton.getVisibility() == View.VISIBLE) {
            mSkeleton.animate().cancel();
            mSkeleton.setVisibility(View.GONE);
        }
    }

    private void bindError(ErrorFragmentData data) {
        boolean account = data instanceof SignInError || data instanceof PasswordError;
        // Signed out, YouTube sends Home without a feed, only "sign in or search": say that and offer both.
        boolean homeSignedOut = data instanceof SignInError && mSection != null && isHome(mSection);
        String message = homeSignedOut ? mError.getContext().getString(R.string.you_browse_home_signed_out)
                : data.getMessage() != null ? data.getMessage().trim() : "";
        int lineEnd = message.indexOf('\n');
        String title = lineEnd == -1 ? message : message.substring(0, lineEnd);
        String text = lineEnd == -1 ? "" : message.substring(lineEnd + 1).trim();
        String action = data.getActionText();

        ImageView icon = mError.findViewById(R.id.you_browse_error_icon);
        icon.setImageResource(account ? R.drawable.you_ic_user : R.drawable.you_ic_eye_off);
        icon.setColorFilter(ContextCompat.getColor(icon.getContext(), R.color.you_text_secondary));
        setText(R.id.you_browse_error_title, title);
        setText(R.id.you_browse_error_text, text);
        setText(R.id.you_browse_error_action, action != null ? sentenceCase(action) : null);
        mErrorAction.setOnClickListener(v -> data.onAction());
        mErrorSearch.setVisibility(homeSignedOut ? View.VISIBLE : View.GONE);
    }

    private void setText(int id, CharSequence text) {
        TextView view = mError.findViewById(id);
        view.setText(text);
        view.setVisibility(text == null || text.length() == 0 ? View.GONE : View.VISIBLE);
    }

    private void scheduleTabs() {
        mHandler.removeCallbacks(mApplyTabs);
        mHandler.post(mApplyTabs);
    }

    /** Puts the sections into the top bar: the first six as tabs, the rest behind "More". */
    private void applyTabs() {
        mTabs.clear();
        mMore.clear();

        for (BrowseSection section : mSections) {
            if (section.getType() != BrowseSection.TYPE_SETTINGS_GRID) {
                (mTabs.size() < MAX_TABS ? mTabs : mMore).add(section);
            }
        }

        List<String> titles = new ArrayList<>();
        for (BrowseSection section : mTabs) {
            titles.add(section.getTitle());
        }
        if (!mMore.isEmpty()) {
            titles.add(getString(R.string.you_browse_more));
        }

        View focused = getView() != null ? getView().findFocus() : null;
        boolean onTabs = focused == null || isTab(focused);

        mTopBar.setTabs(titles, selectedTab());

        for (int i = 0; i < mTabs.size(); i++) {
            BrowseSection section = mTabs.get(i);
            View tab = mTopBar.getTab(i);
            // OK opens the section and goes into it; just passing over a tab opens it after a pause.
            tab.setOnClickListener(v -> openAndEnter(section));
            tab.setOnLongClickListener(v -> {
                mPresenter.onSectionLongPressed(section.getId());
                return true;
            });
        }

        decorateMoreTab();

        // The focused tab was rebuilt: put the focus back on the open section, not on whichever tab took it.
        if (onTabs) {
            focusSelectedTab();
        }
    }

    private void updateTabSelection() {
        if (mTopBar.getTabCount() > 0) {
            mTopBar.setSelectedTab(selectedTab());
            decorateMoreTab();
        }
    }

    /** "More" opens its menu on OK instead of opening a section on focus, and has a chevron. */
    private void decorateMoreTab() {
        TextView more = mMore.isEmpty() ? null : (TextView) mTopBar.getTab(mTabs.size());

        if (more == null) {
            return;
        }

        more.setOnFocusChangeListener(null);
        more.setOnClickListener(v -> mMoreMenu.show(more, mMore, mSection));

        // Main.dc.html: an 11 dp chevron 4 dp after the label, 9 dp of padding after it.
        Context context = more.getContext();
        Drawable chevron = DrawableCompat.wrap(ContextCompat.getDrawable(context, R.drawable.you_ic_chevron_down).mutate());
        DrawableCompat.setTintList(chevron, more.getTextColors());
        int size = YouViews.dp(context, 11);
        chevron.setBounds(0, 0, size, size);
        more.setCompoundDrawables(more.getCompoundDrawables()[0], null, chevron, null);
        more.setCompoundDrawablePadding(YouViews.dp(context, 4));
        more.setPadding(more.getPaddingLeft(), 0, YouViews.dp(context, 9 + 5), 0);
    }

    private int selectedTab() {
        int index = mTabs.indexOf(mSection);

        if (index == -1 && mMore.contains(mSection)) {
            index = mTabs.size();
        }

        return index;
    }

    private boolean isTab(View view) {
        for (int i = 0; i < mTopBar.getTabCount(); i++) {
            if (mTopBar.getTab(i) == view) {
                return true;
            }
        }

        return false;
    }

    private BrowseSection firstFeedSection() {
        for (BrowseSection section : mSections) {
            if (section.getType() != BrowseSection.TYPE_SETTINGS_GRID) {
                return section;
            }
        }

        return null;
    }

    private void updateAccount() {
        if (mTopBar != null) {
            Account account = MediaServiceManager.instance().getSelectedAccount();
            mTopBar.setAccount(account != null ? account.getName() : null);
        }
    }

    private static boolean isHome(BrowseSection section) {
        return section.getId() == MediaGroup.TYPE_HOME;
    }

    private int rowGap(BrowseSection section) {
        return getResources().getDimensionPixelSize(section.getId() == MediaGroup.TYPE_USER_PLAYLISTS
                ? R.dimen.you_browse_row_gap_playlists : R.dimen.you_browse_row_gap);
    }

    /** Buttons of the design are in sentence case: "SIGN IN" reads "Sign in". */
    private static String sentenceCase(String text) {
        if (text.isEmpty() || !text.equals(text.toUpperCase())) {
            return text;
        }

        return text.substring(0, 1) + text.substring(1).toLowerCase();
    }

    private final class TopBarListener implements TopBarView.Listener {
        @Override
        public void onTabSelected(int index) {
            if (index < mTabs.size()) {
                // Passing over a tab opens its section and leaves the focus on the tabs, even if OK on
                // another tab had asked for the feed.
                mFocusOnContent = false;
                openSection(mTabs.get(index));
            }
        }

        @Override
        public void onSearchClicked() {
            SearchPresenter.instance(getContext()).startSearch(null);
        }

        @Override
        public void onAccountClicked() {
            SettingsLauncher.open(getContext());
        }
    }
}
