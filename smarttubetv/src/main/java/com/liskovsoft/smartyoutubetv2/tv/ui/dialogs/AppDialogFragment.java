package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs;

import android.app.Fragment;
import android.os.Bundle;
import android.view.FocusFinder;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewPropertyAnimator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView;
import com.liskovsoft.smartyoutubetv2.common.misc.AppDataSourceManager;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.DialogPanel;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.OptionRows;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.PanelFactory;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.SegmentedControl;
import com.liskovsoft.smartyoutubetv2.tv.you.settings.SettingsLauncher;
import com.liskovsoft.smartyoutubetv2.tv.you.settings.SettingsScreen;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;

import java.util.ArrayList;
import java.util.List;

/**
 * The dialog view: a stack of panels over whatever is behind the translucent dialog activity.
 * {@link #show} pushes a panel and back pops it; a row that opens a category pushes one too.
 * The settings dialog ({@link SettingsLauncher}) puts the full settings screen under the stack.
 */
@SuppressWarnings("deprecation")
public class AppDialogFragment extends Fragment implements AppDialogView, OptionRows.Host {
    private static final String TAG = AppDialogFragment.class.getSimpleName();
    private static final Interpolator EASE = new DecelerateInterpolator();
    private final List<DialogPanel> mStack = new ArrayList<>();
    private AppDialogPresenter mPresenter;
    private OptionRows mRows;
    private PanelFactory mPanels;
    private FrameLayout mRoot;
    private View mScrim;
    private SettingsScreen mSettings;
    private View mSettingsFocus;
    private boolean mIsAwaitingSettingsSection;
    private boolean mIsTransparent;
    private boolean mIsOverlay;
    private boolean mIsPaused;
    private int mId;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mPresenter = AppDialogPresenter.instance(getActivity());
        mPresenter.setView(this);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        mRoot = (FrameLayout) inflater.inflate(R.layout.you_dialog_root, container, false);
        mScrim = mRoot.findViewById(R.id.you_dialog_scrim);
        mRows = new OptionRows(getActivity(), this);
        mPanels = new PanelFactory(getActivity(), mRoot, mRows, this::finish);

        return mRoot;
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Can not perform this action after onSaveInstanceState
        if (!Utils.checkActivity(getActivity())) {
            return;
        }

        try {
            // Another dialog may have taken the presenter in between.
            mPresenter.setView(this);
            mPresenter.onViewInitialized();
        } catch (IllegalStateException e) {
            Log.e(TAG, e.getMessage());
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // Transparent dialogs are destroyed with a delay
        mIsPaused = true;
    }

    @Override
    public void onResume() {
        super.onResume();
        mIsPaused = false;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        for (DialogPanel panel : mStack) {
            panel.removed();
        }

        mStack.clear();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (mPresenter.getView() == this) {
            mPresenter.onViewDestroyed();
        }
    }

    @Override
    public void show(List<OptionCategory> categories, CharSequence title, boolean isExpandable, boolean isTransparent, boolean isOverlay, int id) {
        if (mRoot == null || !Utils.checkActivity(getActivity())) {
            return;
        }

        mId = id;

        if (id == SettingsLauncher.DIALOG_ID) {
            showSettings();
            return;
        }

        List<OptionCategory> shown = new ArrayList<>();

        if (categories != null) {
            for (OptionCategory category : categories) {
                if (category.options != null && !category.options.isEmpty()) {
                    shown.add(category);
                }
            }
        }

        if (mSettings != null && mIsAwaitingSettingsSection && mStack.isEmpty()) {
            mIsAwaitingSettingsSection = false;
            mSettings.showContent(mRows.build(shown, title, isExpandable, true));
            return;
        }

        // Only the first panel decides whether the stack lets the video show through.
        if (mStack.isEmpty()) {
            mIsTransparent = isTransparent;
        }

        mIsOverlay = isOverlay;

        if (isExpandable && shown.size() == 1 && shown.get(0).type == OptionCategory.TYPE_SINGLE_BUTTON &&
                shown.get(0).options.size() == 1) {
            // A lone button is pressed rather than shown, as the old dialogs did.
            shown.get(0).options.get(0).onSelect(true);
            return;
        }

        push(mPanels.create(shown, title, isExpandable, mIsTransparent, isOverlay, id));
    }

    @Override
    public void open(OptionCategory category) {
        push(mPanels.create(category, mIsTransparent, mId));
    }

    @Override
    public void refresh() {
        DialogPanel top = top();

        if (top != null) {
            top.refresh();
        } else if (mSettings != null) {
            mSettings.refresh();
        }
    }

    @Override
    public void finish() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    @Override
    public void goBack() {
        if (canGoBack()) {
            pop();
        } else {
            finish();
        }
    }

    @Override
    public void clearBackstack() {
        while (mStack.size() > 1) {
            DialogPanel panel = mStack.remove(0);
            panel.removed();
            mRoot.removeView(panel.view);
        }
    }

    @Override
    public boolean canGoBack() {
        // The settings screen is under the stack, so even its first panel can be closed.
        return mStack.size() > (mSettings != null ? 0 : 1);
    }

    @Override
    public boolean isShown() {
        return isVisible() && getUserVisibleHint();
    }

    @Override
    public boolean isTransparent() {
        return mIsTransparent;
    }

    @Override
    public boolean isOverlay() {
        return mIsOverlay;
    }

    @Override
    public boolean isPaused() {
        return mIsPaused;
    }

    @Override
    public int getViewId() {
        return mId;
    }

    public void onFinish() {
        if (mSettings != null) {
            mSettings.close();
        }

        mPresenter.onFinish();
    }

    /**
     * Back key: closes the top panel, or on the settings screen moves from the options to the
     * sections. Returns false when the dialog should close.
     */
    public boolean handleBack() {
        if (canGoBack()) {
            pop();
            return true;
        }

        if (mSettings != null && mSettings.isContentFocused()) {
            mSettings.focusSections();
            return true;
        }

        return false;
    }

    /**
     * Left and right close a panel, as they always did, unless they move the focus inside it.
     * The settings screen uses them to move between its two columns.
     */
    public boolean closesOnSideKey(int keyCode) {
        DialogPanel top = top();

        if (mSettings != null || top == null) {
            return mSettings == null;
        }

        View focused = top.view.findFocus();

        if (focused == null) {
            return true;
        }

        if (focused.getParent() instanceof SegmentedControl) {
            return false;
        }

        int direction = keyCode == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT : View.FOCUS_RIGHT;

        return FocusFinder.getInstance().findNextFocus((ViewGroup) top.view, focused, direction) == null;
    }

    private void showSettings() {
        while (!mStack.isEmpty()) {
            DialogPanel panel = mStack.remove(mStack.size() - 1);
            panel.removed();
            mRoot.removeView(panel.view);
        }

        mIsTransparent = false;
        mIsOverlay = false;

        if (mSettings == null) {
            List<SettingsItem> items = AppDataSourceManager.instance().getSettingItems(getActivity());
            mSettings = new SettingsScreen(getActivity(), mRoot, items, this::openSettingsSection);
            mRoot.addView(mSettings.getView(), 0);
            mSettings.openFirstSection();
            // The window fades out when it closes (AppDialogActivity.finish) but has no animation to
            // open with, so the screen fades in itself.
            YouMotion.fadeIn(mSettings.getView());
        }

        updateScrim();
    }

    /** The section's presenter answers with a dialog, which goes into the screen instead of a panel. */
    private void openSettingsSection(SettingsItem item) {
        mIsAwaitingSettingsSection = true;
        item.onClick.run();
    }

    private DialogPanel top() {
        return mStack.isEmpty() ? null : mStack.get(mStack.size() - 1);
    }

    private void push(DialogPanel panel) {
        DialogPanel below = top();

        if (below != null) {
            below.saveFocus();
            cover(below.view);
        } else if (mSettings != null) {
            mSettingsFocus = mSettings.getView().findFocus();
            mSettings.getView().setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }

        mStack.add(panel);
        mRoot.addView(panel.view);
        updateScrim();

        panel.view.setAlpha(0);
        panel.view.setTranslationX(panel.enterX);
        panel.view.setTranslationY(panel.enterY);
        animate(panel.view).alpha(1).translationX(0).translationY(0);
        panel.requestFocus();
    }

    private void pop() {
        DialogPanel panel = mStack.remove(mStack.size() - 1);
        panel.removed();
        panel.view.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        animate(panel.view).alpha(0).translationX(panel.enterX).translationY(panel.enterY)
                .withEndAction(() -> mRoot.removeView(panel.view));

        DialogPanel below = top();

        if (below != null) {
            uncover(below.view);
            below.refresh();
            below.requestFocus();
        } else if (mSettings != null) {
            mSettings.getView().setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
            mSettings.refresh();

            if (mSettingsFocus == null || !mSettingsFocus.requestFocus()) {
                mSettings.focusSections();
            }
        }

        updateScrim();
    }

    /** Hides a panel under the one that opens over it. */
    private void cover(ViewGroup view) {
        view.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        animate(view).alpha(0).withEndAction(() -> view.setVisibility(View.INVISIBLE));
    }

    private void uncover(ViewGroup view) {
        view.setVisibility(View.VISIBLE);
        view.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        // Covered while it still slid in, it stopped where it was caught; it ends the slide now.
        animate(view).alpha(1).translationX(0).translationY(0);
    }

    private void updateScrim() {
        DialogPanel top = top();
        animate(mScrim).alpha(top != null ? top.scrim : 0);
    }

    private ViewPropertyAnimator animate(View view) {
        view.animate().cancel();
        return view.animate()
                .setDuration(getResources().getInteger(R.integer.you_anim_panel))
                .setInterpolator(EASE);
    }
}
