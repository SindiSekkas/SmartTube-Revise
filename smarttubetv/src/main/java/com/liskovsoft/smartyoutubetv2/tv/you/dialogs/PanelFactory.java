package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.leanback.widget.VerticalGridView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.CommentsReceiver;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.BaseMenuPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Builds the panels of the dialog stack from the presenters' categories: side panels
 * (PlayerPanel.dc.html), the description and comments panels (Description.dc.html,
 * Comments.dc.html), context menus (VideoMenu.dc.html) and the small notices over the player.
 */
public final class PanelFactory {
    private static final float SCRIM_PANEL = 0.6f;
    private static final float SCRIM_MENU = 0.72f;
    /** Panels that let the video show through keep 90 % of their fill. */
    private static final int TRANSPARENT_ALPHA = 230;
    private static final int SLIDE_DP = 24;
    private static final int MENU_SLIDE_DP = 12;
    private static final int MAX_MENU_ROWS = 10;
    private final Context mContext;
    private final ViewGroup mRoot;
    private final OptionRows mRows;
    private final Runnable mClose;

    /**
     * @param root the view the panels will be added to
     * @param close closes the whole dialog
     */
    public PanelFactory(Context context, ViewGroup root, OptionRows rows, Runnable close) {
        mContext = context;
        mRoot = root;
        mRows = rows;
        mClose = close;
    }

    /** The panel of a dialog shown by a presenter. */
    public DialogPanel create(List<OptionCategory> categories, CharSequence title, boolean isExpandable, boolean isTransparent, boolean isOverlay, int id) {
        if (isOverlay) {
            return menu(categories, title, null, id, Gravity.BOTTOM | Gravity.END, 0);
        }

        if (id == BaseMenuPresenter.VIDEO_MENU_DIALOG_ID) {
            return menu(categories, title, VideoMenuPresenter.sVideoHolder.get(), id, Gravity.CENTER, SCRIM_MENU);
        }

        if (id == BaseMenuPresenter.MENU_DIALOG_ID) {
            return menu(categories, title, null, id, Gravity.CENTER, SCRIM_MENU);
        }

        boolean isSingle = isExpandable && categories.size() == 1;
        CharSequence panelTitle = TextUtils.isEmpty(title) && isSingle ? categories.get(0).title : title;

        if (isSingle && !OptionRows.isList(categories.get(0))) {
            return content(categories.get(0), panelTitle, isTransparent, id);
        }

        return side(mRows.build(categories, panelTitle, isExpandable, false), panelTitle, isTransparent, id);
    }

    /** A category of a panel, opened in a nested panel from its row. */
    public DialogPanel create(OptionCategory category, boolean isTransparent, int id) {
        if (OptionRows.isList(category)) {
            return side(mRows.items(category, category.title, false), category.title, isTransparent, id);
        }

        return content(category, category.title, isTransparent, id);
    }

    private DialogPanel content(OptionCategory category, CharSequence title, boolean isTransparent, int id) {
        OptionItem item = category.options.get(0);

        switch (category.type) {
            case OptionCategory.TYPE_COMMENTS:
                return comments(item.getCommentsReceiver(), category.title, id);
            case OptionCategory.TYPE_CHAT:
                return chat(item.getChatReceiver(), title, isTransparent, id);
            default:
                return description(title, item.getTitle(), id);
        }
    }

    private DialogPanel side(List<Row> rows, CharSequence title, boolean isTransparent, int id) {
        ViewGroup view = inflatePanel(R.layout.you_dialog_panel);
        setTitle(view, title);

        if (isTransparent) {
            view.getBackground().mutate().setAlpha(TRANSPARENT_ALPHA);
        }

        RowAdapter adapter = attachRows(view, rows);

        return new DialogPanel(view, id, isTransparent ? 0 : SCRIM_PANEL, dp(SLIDE_DP), 0, grid(view), adapter, null);
    }

    private DialogPanel description(CharSequence title, CharSequence text, int id) {
        ViewGroup view = inflatePanel(R.layout.you_dialog_panel_wide);
        RowAdapter adapter = attachRows(view, DescriptionRows.build(mContext, title, text, mClose));

        return new DialogPanel(view, id, SCRIM_PANEL, dp(SLIDE_DP), 0, grid(view), adapter, null);
    }

    /** Comments, with a tab for the description when the video's description is known. */
    private DialogPanel comments(CommentsReceiver receiver, CharSequence title, int id) {
        ViewGroup view = inflatePanel(R.layout.you_dialog_panel_wide);
        boolean isLeft = PlayerTweaksData.instance(mContext).isCommentsPlacedLeft();

        if (isLeft) {
            ((FrameLayout.LayoutParams) view.getLayoutParams()).gravity = Gravity.START;
        }

        Video video = DialogVideo.withTitle(mContext, title);
        VerticalGridView grid = grid(view);
        RowAdapter adapter = attachRows(view, new ArrayList<>());
        CommentsSection section = new CommentsSection(mContext, receiver, adapter, grid, video != null ? video.getAuthor() : null);
        List<Row> header = new ArrayList<>();

        if (video == null || TextUtils.isEmpty(video.description)) {
            header.add(new TextRow(R.layout.you_dialog_row_heading, title));
        } else {
            showTabs(view, grid, adapter, DescriptionRows.build(mContext, title, video.description, mClose));
        }

        section.start(header);

        if (mContext instanceof MotherActivity) {
            // Fast scrolling through cards of different heights loses focus without it.
            ((MotherActivity) mContext).enableThrottleKeyDown(true);
        }

        return new DialogPanel(view, id, SCRIM_PANEL, dp(isLeft ? -SLIDE_DP : SLIDE_DP), 0, grid, adapter, section::finish);
    }

    private void showTabs(View view, VerticalGridView grid, RowAdapter comments, List<Row> descriptionRows) {
        RowAdapter description = new RowAdapter();
        description.setRows(descriptionRows);

        SegmentedControl tabs = view.findViewById(R.id.you_dialog_tabs);
        tabs.setVisibility(View.VISIBLE);
        tabs.setSegments(Arrays.asList(mContext.getString(R.string.you_dialog_comments), mContext.getString(R.string.you_dialog_description)), false, true);
        tabs.select(0);
        tabs.setListener(index -> {
            // The open tab is already shown: building it again would flash the list and lose its place.
            if (index == tabs.getSelectedIndex()) {
                return;
            }

            tabs.select(index);
            grid.setAdapter(index == 0 ? comments : description);
            YouMotion.fadeIn(grid);
        });
    }

    private DialogPanel chat(ChatReceiver receiver, CharSequence title, boolean isTransparent, int id) {
        ViewGroup view = inflatePanel(R.layout.you_dialog_panel);
        setTitle(view, title);
        VerticalGridView grid = grid(view);
        RowAdapter adapter = attachRows(view, new ArrayList<>());
        ChatSection.start(receiver, adapter, grid);

        return new DialogPanel(view, id, isTransparent ? 0 : SCRIM_PANEL, dp(SLIDE_DP), 0, grid, adapter, () -> receiver.setCallback(null));
    }

    /** Context menu in the middle of the screen, or a notice in the corner over the player. */
    private DialogPanel menu(List<OptionCategory> categories, CharSequence title, Video video, int id, int gravity, float scrim) {
        ViewGroup view = inflate(R.layout.you_dialog_menu);
        boolean isNotice = gravity != Gravity.CENTER;
        ((FrameLayout.LayoutParams) view.getLayoutParams()).gravity = gravity;

        ((TextView) view.findViewById(R.id.you_dialog_title)).setText(title);
        view.findViewById(R.id.you_dialog_header).setVisibility(TextUtils.isEmpty(title) && video == null ? View.GONE : View.VISIBLE);
        view.findViewById(R.id.you_dialog_hint).setVisibility(isNotice ? View.GONE : View.VISIBLE);

        if (video != null) {
            bindVideo(view, video);
        }

        List<Row> rows = mRows.menu(categories);
        VerticalGridView grid = grid(view);
        // Rows are 34 dp with 2 dp between them, plus the ring room above the first and below the last.
        grid.getLayoutParams().height = dp(Math.min(rows.size(), MAX_MENU_ROWS) * 36 + 8);
        RowAdapter adapter = attachRows(view, rows);

        return new DialogPanel(view, id, scrim, isNotice ? dp(SLIDE_DP) : 0, isNotice ? 0 : dp(MENU_SLIDE_DP), grid, adapter, null);
    }

    /** Header of the video menu: thumbnail with watch progress, title, "channel · duration". */
    private void bindVideo(View view, Video video) {
        View frame = view.findViewById(R.id.you_dialog_thumb_frame);
        frame.setVisibility(View.VISIBLE);
        YouViews.clipRound(frame, dp(7));

        Glide.with(mContext.getApplicationContext())
                .load(video.getCardImageUrl())
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .transition(DrawableTransitionOptions.withCrossFade(mContext.getResources().getInteger(R.integer.you_anim_focus)))
                .into((ImageView) view.findViewById(R.id.you_dialog_thumb));

        if (video.percentWatched > 0) {
            float watched = Math.min(video.percentWatched, 100);
            view.findViewById(R.id.you_dialog_progress).setVisibility(View.VISIBLE);
            ((LinearLayout.LayoutParams) view.findViewById(R.id.you_dialog_progress_fill).getLayoutParams()).weight = watched;
            ((LinearLayout.LayoutParams) view.findViewById(R.id.you_dialog_progress_rest).getLayoutParams()).weight = 100 - watched;
        }

        String meta = TextUtils.isEmpty(video.badge) ? video.getAuthor() :
                TextUtils.isEmpty(video.getAuthor()) ? video.badge : video.getAuthor() + " · " + video.badge;
        TextView metaView = view.findViewById(R.id.you_dialog_meta);
        metaView.setText(meta);
        metaView.setVisibility(TextUtils.isEmpty(meta) ? View.GONE : View.VISIBLE);
    }

    private RowAdapter attachRows(View view, List<Row> rows) {
        RowAdapter adapter = new RowAdapter();
        VerticalGridView grid = grid(view);
        adapter.attach(grid);
        adapter.setRows(rows);
        grid.setSelectedPosition(adapter.getCurrentPosition());

        return adapter;
    }

    /** Side panel layouts let the list scroll under their bottom edge, clipped to the corners. */
    private ViewGroup inflatePanel(int layout) {
        ViewGroup view = inflate(layout);
        YouViews.clipRound(view, mContext.getResources().getDimension(R.dimen.you_radius_panel));
        return view;
    }

    private static void setTitle(View view, CharSequence title) {
        TextView titleView = view.findViewById(R.id.you_dialog_title);
        titleView.setText(title);
        titleView.setVisibility(TextUtils.isEmpty(title) ? View.GONE : View.VISIBLE);
    }

    private static VerticalGridView grid(View view) {
        return view.findViewById(R.id.you_dialog_grid);
    }

    private ViewGroup inflate(int layout) {
        return (ViewGroup) LayoutInflater.from(mContext).inflate(layout, mRoot, false);
    }

    private int dp(float dp) {
        return YouViews.dp(mContext, dp);
    }
}
