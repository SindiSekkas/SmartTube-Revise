package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.content.Context;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rows for the presenters' option categories, PlayerPanel.dc.html and Settings.dc.html. A few
 * short choices become a segmented control, switches become toggles, and a category with more
 * inside becomes a row with a chevron that opens it in a nested panel. The same rows are drawn
 * as panel rows or, on the settings screen, as cards.
 *
 * <p>The current choice of a radio list is kept here: presenters mark the item that was picked
 * but never clear the one picked before, so the items alone can't tell.
 */
public final class OptionRows {
    private static final int MAX_SEGMENT_TITLE = 10;
    private final Context mContext;
    private final Host mHost;
    private final Map<OptionCategory, Integer> mChoices = new IdentityHashMap<>();

    public interface Host {
        /** Shows a category of the current panel in a nested panel. */
        void open(OptionCategory category);

        /** Binds the visible rows again after an option changed others. */
        void refresh();
    }

    public OptionRows(Context context, Host host) {
        mContext = context;
        mHost = host;
    }

    /** True if the category is drawn as rows of its options rather than as a panel of its own. */
    public static boolean isList(OptionCategory category) {
        return category.type != OptionCategory.TYPE_LONG_TEXT && category.type != OptionCategory.TYPE_COMMENTS &&
                category.type != OptionCategory.TYPE_CHAT;
    }

    /**
     * Rows of a whole dialog: the options of its only category when the dialog is expandable,
     * otherwise one entry per category.
     */
    public List<Row> build(List<OptionCategory> categories, CharSequence title, boolean isExpandable, boolean cards) {
        if (isExpandable && categories.size() == 1 && isList(categories.get(0))) {
            return items(categories.get(0), title, cards);
        }

        List<Row> rows = new ArrayList<>();

        for (OptionCategory category : categories) {
            switch (category.type) {
                case OptionCategory.TYPE_RADIO_LIST:
                    if (isShort(category, cards)) {
                        if (!cards) {
                            rows.add(new TextRow(R.layout.you_dialog_row_label, category.title));
                        }
                        rows.add(new SegmentsRow(category, cards));
                    } else {
                        rows.add(new OpenRow(category, cards));
                    }
                    break;
                case OptionCategory.TYPE_SINGLE_SWITCH:
                    rows.add(new ToggleRow(category.options.get(0), cards));
                    break;
                case OptionCategory.TYPE_SINGLE_BUTTON:
                    rows.add(new ActionRow(category.options.get(0), false, cards));
                    break;
                default:
                    rows.add(new OpenRow(category, cards));
                    break;
            }
        }

        return spaced(rows, cards);
    }

    /** Rows of one category's options, under a label unless the panel title already names it. */
    public List<Row> items(OptionCategory category, CharSequence panelTitle, boolean cards) {
        List<Row> rows = new ArrayList<>();

        if (!cards && !TextUtils.isEmpty(category.title) && !TextUtils.equals(category.title, panelTitle)) {
            rows.add(new TextRow(R.layout.you_dialog_row_label, category.title));
        }

        switch (category.type) {
            case OptionCategory.TYPE_RADIO_LIST:
                if (isShort(category, cards)) {
                    rows.add(new SegmentsRow(category, cards));
                } else {
                    for (int i = 0; i < category.options.size(); i++) {
                        rows.add(new ChoiceRow(category, i, cards));
                    }
                }
                break;
            case OptionCategory.TYPE_CHECKBOX_LIST:
            case OptionCategory.TYPE_SINGLE_SWITCH:
                for (OptionItem item : category.options) {
                    rows.add(new ToggleRow(item, cards));
                }
                break;
            default:
                // Buttons are pressed once; the items of a string list toggle, as the old list did.
                boolean toggles = category.type == OptionCategory.TYPE_STRING_LIST;
                for (OptionItem item : category.options) {
                    rows.add(new ActionRow(item, toggles, cards));
                }
                break;
        }

        return spaced(rows, cards);
    }

    /** Rows of a context menu, VideoMenu.dc.html: buttons run their action, other categories open. */
    public List<Row> menu(List<OptionCategory> categories) {
        List<Row> rows = new ArrayList<>();

        for (OptionCategory category : categories) {
            if (category.type == OptionCategory.TYPE_SINGLE_BUTTON) {
                OptionItem item = category.options.get(0);
                rows.add(new MenuRow(item.getTitle(), () -> item.onSelect(true)));
            } else {
                rows.add(new MenuRow(category.title, () -> mHost.open(category)));
            }
        }

        for (int i = 1; i < rows.size(); i++) {
            rows.get(i).setGap(2);
        }

        return rows;
    }

    /** Title of the current choice of a radio list, for the row that opens it. */
    private CharSequence choiceTitle(OptionCategory category) {
        int choice = choice(category);
        return choice >= 0 ? category.options.get(choice).getTitle() : null;
    }

    private int choice(OptionCategory category) {
        Integer choice = mChoices.get(category);

        if (choice != null) {
            return choice;
        }

        for (int i = 0; i < category.options.size(); i++) {
            if (category.options.get(i).isSelected()) {
                return i;
            }
        }

        return -1;
    }

    private void choose(OptionCategory category, int index) {
        mChoices.put(category, index);
        category.options.get(index).onSelect(true);
    }

    private static boolean isShort(OptionCategory category, boolean cards) {
        int count = category.options.size();

        if (count < 2 || count > (cards ? 4 : 5)) {
            return false;
        }

        for (OptionItem item : category.options) {
            // A segment has no room for a second line (the audio tracks: "Original · author's voice").
            if (TextUtils.isEmpty(item.getTitle()) || item.getTitle().length() > MAX_SEGMENT_TITLE
                    || !TextUtils.isEmpty(item.getDescription())) {
                return false;
            }
        }

        return true;
    }

    /**
     * Gaps of PlayerPanel.dc.html: 4 dp inside a group of alike rows, 6 dp under a label,
     * 13 dp between groups. Settings cards are 7 dp apart.
     */
    private static List<Row> spaced(List<Row> rows, boolean cards) {
        for (int i = 1; i < rows.size(); i++) {
            Row previous = rows.get(i - 1);
            Row row = rows.get(i);
            int gap = cards ? 7 : previous.getLayout() == R.layout.you_dialog_row_label ? 6 :
                    previous.getLayout() == row.getLayout() ? 4 : 13;
            row.setGap(gap);
        }

        return rows;
    }

    private static void setOptionalText(TextView view, CharSequence text) {
        view.setText(text);
        view.setVisibility(TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
    }

    private final class SegmentsRow extends Row {
        private final OptionCategory mCategory;
        private final boolean mCards;

        SegmentsRow(OptionCategory category, boolean cards) {
            mCategory = category;
            mCards = cards;
        }

        @Override
        public int getLayout() {
            return mCards ? R.layout.you_settings_card_segments : R.layout.you_dialog_row_segments;
        }

        @Override
        public void bind(View view) {
            SegmentedControl control = view.findViewById(R.id.you_dialog_segments);
            List<CharSequence> titles = new ArrayList<>();

            for (OptionItem item : mCategory.options) {
                titles.add(item.getTitle());
            }

            control.setSegments(titles, !mCards, !mCards);
            control.select(choice(mCategory));
            control.setListener(index -> select(control, index));

            if (mCards) {
                ((TextView) view.findViewById(R.id.you_dialog_title)).setText(mCategory.title);
                view.setOnKeyListener((v, keyCode, event) -> onCardKey(control, keyCode, event));
            }
        }

        @Override
        public void onClick(View view) {
            SegmentedControl control = view.findViewById(R.id.you_dialog_segments);
            select(control, (control.getSelectedIndex() + 1) % mCategory.options.size());
        }

        /** On a card, left and right move the choice; left past the first one leaves the card. */
        private boolean onCardKey(SegmentedControl control, int keyCode, KeyEvent event) {
            if (keyCode != KeyEvent.KEYCODE_DPAD_LEFT && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) {
                return false;
            }

            boolean right = keyCode == KeyEvent.KEYCODE_DPAD_RIGHT;
            int next = control.getSelectedIndex() + (right ? 1 : -1);

            if (next < 0 || next >= mCategory.options.size()) {
                return right;
            }

            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                select(control, next);
            }

            return true;
        }

        private void select(SegmentedControl control, int index) {
            choose(mCategory, index);
            control.select(index);
        }
    }

    private class ButtonRow extends Row {
        private final CharSequence mTitle;
        private final CharSequence mDescription;
        private final boolean mCards;

        ButtonRow(CharSequence title, CharSequence description, boolean cards) {
            mTitle = title;
            mDescription = description;
            mCards = cards;
        }

        @Override
        public int getLayout() {
            return mCards ? R.layout.you_settings_card_button : R.layout.you_dialog_row_button;
        }

        CharSequence getValue() {
            return null;
        }

        int getEndIcon() {
            return 0;
        }

        boolean isWarning() {
            return false;
        }

        @Override
        public void bind(View view) {
            TextView title = view.findViewById(R.id.you_dialog_title);
            title.setText(mTitle);
            title.setTextColor(ContextCompat.getColor(mContext, isWarning() ? R.color.you_warning : R.color.you_text));
            setOptionalText(view.findViewById(R.id.you_dialog_desc), mDescription);
            setOptionalText(view.findViewById(R.id.you_dialog_value), getValue());

            ImageView end = view.findViewById(R.id.you_dialog_end);
            int icon = getEndIcon();
            end.setVisibility(icon != 0 ? View.VISIBLE : View.GONE);

            if (icon != 0) {
                end.setImageResource(icon);
                end.setColorFilter(ContextCompat.getColor(mContext, icon == R.drawable.you_ic_check ? R.color.you_accent : R.color.you_text_caption));
            }
        }
    }

    /** Row that opens a category in a nested panel; a radio list shows its current choice. */
    private final class OpenRow extends ButtonRow {
        private final OptionCategory mCategory;

        OpenRow(OptionCategory category, boolean cards) {
            super(category.title, null, cards);
            mCategory = category;
        }

        @Override
        CharSequence getValue() {
            return mCategory.type == OptionCategory.TYPE_RADIO_LIST ? choiceTitle(mCategory) : null;
        }

        @Override
        int getEndIcon() {
            return R.drawable.you_ic_chevron_right;
        }

        @Override
        public void onClick(View view) {
            mHost.open(mCategory);
        }
    }

    /** One option of a radio list, with the accent check when it is the current choice. */
    private final class ChoiceRow extends ButtonRow {
        private final OptionCategory mCategory;
        private final int mIndex;

        ChoiceRow(OptionCategory category, int index, boolean cards) {
            super(category.options.get(index).getTitle(), category.options.get(index).getDescription(), cards);
            mCategory = category;
            mIndex = index;
        }

        @Override
        public boolean isCurrent() {
            return choice(mCategory) == mIndex;
        }

        @Override
        int getEndIcon() {
            return isCurrent() ? R.drawable.you_ic_check : 0;
        }

        @Override
        public void onClick(View view) {
            choose(mCategory, mIndex);
            mHost.refresh();
        }
    }

    private final class ActionRow extends ButtonRow {
        private final OptionItem mItem;
        private final boolean mToggles;

        ActionRow(OptionItem item, boolean toggles, boolean cards) {
            super(item.getTitle(), item.getDescription(), cards);
            mItem = item;
            mToggles = toggles;
        }

        @Override
        boolean isWarning() {
            return ActionStyle.isDestructive(mContext, mItem.getTitle());
        }

        @Override
        public void onClick(View view) {
            mItem.onSelect(!mToggles || !mItem.isSelected());
        }
    }

    private final class ToggleRow extends Row {
        private final OptionItem mItem;
        private final boolean mCards;

        ToggleRow(OptionItem item, boolean cards) {
            mItem = item;
            mCards = cards;
        }

        @Override
        public int getLayout() {
            return mCards ? R.layout.you_settings_card_toggle : R.layout.you_dialog_row_toggle;
        }

        @Override
        public void bind(View view) {
            ((TextView) view.findViewById(R.id.you_dialog_title)).setText(mItem.getTitle());
            setOptionalText(view.findViewById(R.id.you_dialog_desc), mItem.getDescription());
            ((ToggleView) view.findViewById(R.id.you_dialog_toggle)).setChecked(mItem.isSelected(), false);
        }

        /** Same rules as the old check lists: warn about options this one needs, clear the ones it excludes. */
        @Override
        public void onClick(View view) {
            boolean checked = !mItem.isSelected();
            OptionItem[] excluded = checked ? mItem.getRadio() : null;

            if (checked && mItem.getRequired() != null) {
                for (OptionItem required : mItem.getRequired()) {
                    if (!required.isSelected()) {
                        MessageHelpers.showMessage(mContext, mContext.getString(R.string.require_checked, required.getTitle()));
                    }
                }
            }

            if (excluded != null) {
                for (OptionItem item : excluded) {
                    item.onSelect(false);
                }
            }

            mItem.onSelect(checked);
            ((ToggleView) view.findViewById(R.id.you_dialog_toggle)).setChecked(checked, true);

            if (excluded != null) {
                mHost.refresh();
            }
        }
    }

    /** Context menu row: icon and title; actions that remove something are in the warning colour. */
    private final class MenuRow extends Row {
        private final CharSequence mTitle;
        private final Runnable mAction;

        MenuRow(CharSequence title, Runnable action) {
            mTitle = title;
            mAction = action;
        }

        @Override
        public int getLayout() {
            return R.layout.you_dialog_row_menu;
        }

        @Override
        public void bind(View view) {
            int color = ContextCompat.getColor(mContext, ActionStyle.isDestructive(mContext, mTitle) ? R.color.you_warning : R.color.you_text);
            TextView title = view.findViewById(R.id.you_dialog_title);
            title.setText(mTitle);
            title.setTextColor(color);

            ImageView icon = view.findViewById(R.id.you_dialog_icon);
            int iconRes = ActionStyle.iconFor(mContext, mTitle);
            icon.setVisibility(iconRes != 0 ? View.VISIBLE : View.INVISIBLE);

            if (iconRes != 0) {
                icon.setImageResource(iconRes);
                icon.setColorFilter(color);
            }
        }

        @Override
        public void onClick(View view) {
            mAction.run();
        }
    }
}
