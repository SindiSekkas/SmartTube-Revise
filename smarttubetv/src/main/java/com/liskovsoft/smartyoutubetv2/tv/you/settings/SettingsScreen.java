package com.liskovsoft.smartyoutubetv2.tv.you.settings;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.sharedutils.helpers.AppInfoHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.Row;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.RowAdapter;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Settings.dc.html: the sections on the left and the open section's options on the right.
 *
 * <p>The options come through the usual dialog flow. Moving to a section runs its
 * {@link SettingsItem}, its settings presenter shows a dialog, and the dialog view hands the
 * rows to {@link #showContent}.
 */
public final class SettingsScreen {
    /** Moving quickly through the sections only opens the one the focus stops at. */
    private static final long SECTION_DELAY_MS = 200;
    private final ViewGroup mView;
    private final TextView mTitle;
    private final VerticalGridView mSections;
    private final VerticalGridView mContent;
    private final RowAdapter mSectionsAdapter = new RowAdapter();
    private final RowAdapter mContentAdapter = new RowAdapter();
    private final List<SettingsItem> mItems;
    private final Listener mListener;
    private int mOpenSection = -1;
    private final Runnable mOpen = this::openSection;

    public interface Listener {
        void onSectionOpened(SettingsItem item);
    }

    public SettingsScreen(Context context, ViewGroup parent, List<SettingsItem> items, Listener listener) {
        mItems = items;
        mListener = listener;
        mView = (ViewGroup) LayoutInflater.from(context).inflate(R.layout.you_settings_screen, parent, false);
        mTitle = mView.findViewById(R.id.you_settings_title);
        mSections = mView.findViewById(R.id.you_settings_nav);
        mContent = mView.findViewById(R.id.you_settings_content);

        ((TextView) mView.findViewById(R.id.you_settings_logo)).setText(TopBarView.wordmark(context));
        ((TextView) mView.findViewById(R.id.you_settings_version)).setText(
                context.getString(R.string.you_settings_version, AppInfoHelpers.getAppVersionName(context)));

        List<Row> sections = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            Row row = new SectionRow(i);
            row.setGap(3);
            sections.add(row);
        }

        mSectionsAdapter.attach(mSections);
        mSectionsAdapter.setRows(sections);
        mContentAdapter.attach(mContent);

        // Selection is reported during layout, when the lists can't be changed yet.
        mSections.setOnChildSelectedListener((grid, view, position, id) -> mView.post(() -> onSectionSelected(position)));
    }

    public ViewGroup getView() {
        return mView;
    }

    /** Puts the open section's options on the right. */
    public void showContent(List<Row> rows) {
        mContentAdapter.setRows(rows);
        mContent.setSelectedPosition(0);
    }

    public void refresh() {
        mContentAdapter.refresh();
    }

    public boolean isContentFocused() {
        return mContent.hasFocus();
    }

    public void focusSections() {
        mSections.requestFocus();
    }

    private void onSectionSelected(int position) {
        if (position == mOpenSection) {
            return;
        }

        boolean isFirst = mOpenSection < 0;
        mOpenSection = position;
        mSectionsAdapter.refresh();
        mTitle.setText(mItems.get(position).title);
        // The previous section's options go at once, so they can't be pressed by mistake.
        mContentAdapter.setRows(Collections.emptyList());

        mView.removeCallbacks(mOpen);
        mView.postDelayed(mOpen, isFirst ? 0 : SECTION_DELAY_MS);
    }

    private void openSection() {
        mListener.onSectionOpened(mItems.get(mOpenSection));
    }

    private final class SectionRow extends Row {
        private final int mIndex;

        SectionRow(int index) {
            mIndex = index;
        }

        @Override
        public int getLayout() {
            return R.layout.you_settings_nav_row;
        }

        @Override
        public void bind(View view) {
            boolean isOpen = mIndex == mOpenSection;
            YouText title = view.findViewById(R.id.you_dialog_title);
            title.setText(mItems.get(mIndex).title);
            title.setFace(isOpen ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);
            view.setActivated(isOpen);
        }

        @Override
        public void onClick(View view) {
            mContent.requestFocus();
        }
    }
}
