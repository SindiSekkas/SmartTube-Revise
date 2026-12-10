package com.liskovsoft.smartyoutubetv2.tv.you.onboarding;

import android.content.Context;
import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.Locale;

/**
 * The dub languages of the welcome screen ("Other language", DubPicker.dc.html): a panel on the
 * right over the screen, two columns of languages with their own names. OK picks one, Back closes.
 * It lives in the onboarding activity itself: a dialog activity would hand the screen back to browse.
 */
public final class DubPicker extends FrameLayout {
    /** Languages YouTube dubs videos into most, the interface ones first. */
    private static final String[] LANGUAGES = {
            "ru", "uk", "en", "es", "de", "fr", "pt", "it", "pl", "tr",
            "nl", "ja", "ko", "zh", "hi", "ar", "id", "vi", "th", "cs"
    };

    public interface Listener {
        void onPicked(String language);

        void onClosed();
    }

    private final Listener mListener;
    private VerticalGridView mGrid;
    private boolean mClosing;

    private DubPicker(Context context, String selected, Listener listener) {
        super(context);
        mListener = listener;
        setBackgroundColor(Color.argb(178, 13, 14, 16)); // you_bg at 70%: the screen below stays readable

        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundResource(R.drawable.you_onboarding_picker);
        // The focus rings of the outer languages reach 3 dp into the padding.
        panel.setClipToPadding(false);
        panel.setClipChildren(false);
        int pad = YouViews.dp(context, 26);
        panel.setPadding(pad, YouViews.dp(context, 24), pad, YouViews.dp(context, 20));
        LayoutParams panelLp = new LayoutParams(YouViews.dp(context, 390), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END);
        int margin = YouViews.dp(context, 20);
        panelLp.setMargins(margin, margin, margin, margin);
        addView(panel, panelLp);

        YouText title = new YouText(context);
        title.setText(R.string.you_onboarding_dub_picker_title);
        title.setTextColor(ContextCompat.getColor(context, R.color.you_text));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setLetterSpacing(-0.02f);
        title.setFace(YouFonts.DISPLAY_MEDIUM);
        panel.addView(title);

        YouText lead = new YouText(context);
        lead.setText(R.string.you_onboarding_dub_picker_lead);
        lead.setTextColor(ContextCompat.getColor(context, R.color.you_text_secondary));
        lead.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        lead.setLineSpacing(0, 1.1f);
        LinearLayout.LayoutParams leadLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        leadLp.topMargin = YouViews.dp(context, 5);
        panel.addView(lead, leadLp);

        VerticalGridView grid = new VerticalGridView(context);
        mGrid = grid;
        grid.setNumColumns(2);
        // Clipped: scrolled languages go under its top edge, not over the text above it. Each item
        // keeps its focus ring inside its own bounds.
        grid.setAdapter(new LanguageAdapter(selected));
        int ring = YouViews.dp(context, 3);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        gridLp.topMargin = YouViews.dp(context, 13) - ring;
        // Each item carries 3 dp of ring space on every side: the grid reaches into the padding by that much.
        gridLp.leftMargin = -ring;
        gridLp.rightMargin = -ring;
        panel.addView(grid, gridLp);

        int position = indexOf(selected);
        grid.setSelectedPosition(Math.max(position, 0));
    }

    /** Puts the picker over {@code host} and moves the focus into it. */
    public static void show(ViewGroup host, String selected, Listener listener) {
        DubPicker picker = new DubPicker(host.getContext(), selected, listener);
        host.addView(picker, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // The grid takes the focus before its cards are laid out and hands it to the selected one then.
        picker.mGrid.requestFocus();
        YouMotion.fadeIn(picker);
    }

    /** The language's name in the interface language, capitalized: "Испанский", "Spanish". */
    public static String name(String language) {
        return capitalize(new Locale(language).getDisplayLanguage());
    }

    private static String capitalize(String name) {
        return name.isEmpty() ? name : name.substring(0, 1).toUpperCase() + name.substring(1);
    }

    private static int indexOf(String language) {
        for (int i = 0; i < LANGUAGES.length; i++) {
            if (language != null && language.startsWith(LANGUAGES[i])) {
                return i;
            }
        }

        return -1;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                close();
            }
            return true;
        }

        return super.dispatchKeyEvent(event);
    }

    /** The screen below stays where it is: the focus doesn't leave the panel. */
    @Override
    public View focusSearch(View focused, int direction) {
        View next = super.focusSearch(focused, direction);
        return next != null && isInside(next) ? next : focused;
    }

    private boolean isInside(View view) {
        for (Object parent = view; parent instanceof View; parent = ((View) parent).getParent()) {
            if (parent == this) {
                return true;
            }
        }

        return false;
    }

    private void close() {
        if (mClosing) {
            return;
        }

        mClosing = true;
        mListener.onClosed();
        YouMotion.fadeOut(this, () -> {
            if (getParent() != null) {
                ((ViewGroup) getParent()).removeView(this);
            }
        });
    }

    private void pick(String language) {
        if (mClosing) {
            return;
        }

        mListener.onPicked(language);
        close();
    }

    private final class LanguageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final String mSelected;

        LanguageAdapter(String selected) {
            mSelected = selected;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            YouText item = new YouText(context);
            // 36 dp row plus 3 dp of ring space on every side; the grid's own kind of params
            item.setLayoutParams(((RecyclerView) parent).getLayoutManager().generateLayoutParams(
                    new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, YouViews.dp(context, 42))));
            item.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            item.setPadding(YouViews.dp(context, 14), 0, YouViews.dp(context, 12), 0);
            item.setMaxLines(1);
            item.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            item.setTextColor(ContextCompat.getColorStateList(context, R.color.you_tab_text));
            item.setBackgroundResource(R.drawable.you_onboarding_segment);
            item.setFocusable(true);
            return new RecyclerView.ViewHolder(item) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            YouText item = (YouText) holder.itemView;
            String language = LANGUAGES[position];
            Locale locale = new Locale(language);
            String name = name(language);
            String own = capitalize(locale.getDisplayLanguage(locale));

            SpannableStringBuilder text = new SpannableStringBuilder(name);
            if (!own.equals(name)) {
                text.append("   ");
                text.append(own, new ForegroundColorSpan(ContextCompat.getColor(item.getContext(), R.color.you_text_caption)),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            item.setText(text);

            boolean selected = mSelected != null && mSelected.startsWith(language);
            item.setSelected(selected);
            item.setFace(selected ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD);
            item.setOnClickListener(v -> pick(language));
        }

        @Override
        public int getItemCount() {
            return LANGUAGES.length;
        }
    }
}
