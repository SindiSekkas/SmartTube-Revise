package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup;
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.CommentsReceiver;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat.ChatItemMessage;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Comment cards of Comments.dc.html, fed by a {@link CommentsReceiver}. The next page is asked
 * for when the focus gets near the end, a click opens the replies and a long click toggles the
 * like. When the panel goes away the receiver gets a backup, so the comments reopen in place.
 */
final class CommentsSection {
    private static final int LOAD_AHEAD = 5;
    /** A first page this short is followed by the next one right away. */
    private static final int MIN_PAGE = 10;
    private final Context mContext;
    private final CommentsReceiver mReceiver;
    private final RowAdapter mAdapter;
    private final VerticalGridView mGrid;
    private final String mVideoAuthor;
    private List<Row> mHeader;
    private CommentGroup mGroup;
    private CommentGroup mRequested;

    CommentsSection(Context context, CommentsReceiver receiver, RowAdapter adapter, VerticalGridView grid, String videoAuthor) {
        mContext = context;
        mReceiver = receiver;
        mAdapter = adapter;
        mGrid = grid;
        mVideoAuthor = videoAuthor;
    }

    void start(List<Row> header) {
        mHeader = header;
        List<Row> rows = new ArrayList<>(header);
        rows.add(message(mReceiver.getLoadingMessage()));
        mAdapter.setRows(rows);
        mGrid.setOnChildSelectedListener((parent, view, position, id) -> {
            if (mGrid.getAdapter() == mAdapter && position >= mAdapter.getItemCount() - LOAD_AHEAD) {
                loadMore();
            }
        });

        mReceiver.setCallback(new CommentsReceiver.Callback() {
            @Override
            public void onCommentGroup(CommentGroup group) {
                append(group);
            }

            @Override
            public void onBackup(CommentsReceiver.Backup backup) {
                restore((Backup) backup);
            }

            @Override
            public void onSync(CommentItem item) {
                sync(item);
            }
        });
        mReceiver.onStart();
    }

    /** Hands the loaded comments back to the receiver, or just lets it go if there are none. */
    void finish() {
        List<CommentItem> items = new ArrayList<>();

        for (Row row : mAdapter.getRows()) {
            if (row instanceof CommentRow) {
                items.add(((CommentRow) row).mItem);
            }
        }

        if (items.isEmpty()) {
            mReceiver.setCallback(null);
            return;
        }

        mReceiver.onFinish(new Backup(items, mGrid.getSelectedPosition(), mGroup));
    }

    private void append(CommentGroup group) {
        removeMessage();

        if (group == null || group.getComments() == null) {
            showEmpty();
            return;
        }

        List<Row> rows = new ArrayList<>();

        for (CommentItem item : group.getComments()) {
            // Long comments come in parts so that no card is taller than the panel.
            for (ChatItemMessage part : ChatItemMessage.fromSplit(mContext, item)) {
                CommentItem comment = part.getCommentItem();
                if (comment != null && !TextUtils.isEmpty(comment.getMessage())) {
                    rows.add(new CommentRow(comment, 5));
                }
            }
        }

        boolean isFirstPage = mGroup == null || mGroup.getNextCommentsKey() == null;
        mAdapter.addRows(rows);
        mGroup = group;
        showEmpty();

        if (isFirstPage && mGrid.getAdapter() == mAdapter) {
            // The loading line held the focus and is gone now.
            mGrid.setSelectedPosition(Math.max(0, indexOfFirstComment(mAdapter.getRows())));
            mGrid.requestFocus();
        }

        if (mAdapter.getItemCount() <= MIN_PAGE) {
            loadMore();
        }
    }

    private void restore(Backup backup) {
        List<Row> rows = new ArrayList<>(mHeader);

        for (CommentItem item : backup.items) {
            rows.add(new CommentRow(item, 5));
        }

        mAdapter.setRows(rows);
        mGroup = backup.group;
        mGrid.setSelectedPosition(backup.selected);
    }

    private void sync(CommentItem item) {
        List<Row> rows = mAdapter.getRows();

        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row instanceof CommentRow && Helpers.equals(((CommentRow) row).mItem.getId(), item.getId())) {
                mAdapter.replaceRow(i, new CommentRow(item, row.getGap()));
            }
        }
    }

    private void loadMore() {
        if (mGroup != null && mGroup.getNextCommentsKey() != null && mRequested != mGroup) {
            mRequested = mGroup;
            mReceiver.onLoadMore(mGroup);
        }
    }

    private void showEmpty() {
        if (indexOfFirstComment(mAdapter.getRows()) < 0) {
            mAdapter.addRows(Collections.singletonList(message(mReceiver.getErrorMessage())));
        }
    }

    private void removeMessage() {
        int last = mAdapter.getItemCount() - 1;

        if (last >= 0 && mAdapter.getRow(last) instanceof MessageRow) {
            mAdapter.removeRow(last);
        }
    }

    private static int indexOfFirstComment(List<Row> rows) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) instanceof CommentRow) {
                return i;
            }
        }

        return -1;
    }

    private static Row message(CharSequence text) {
        Row row = new MessageRow(text);
        row.setGap(5);
        return row;
    }

    private boolean isVideoAuthor(String name) {
        return mVideoAuthor != null && name != null && normalize(name).equals(normalize(mVideoAuthor));
    }

    /** Comment authors are often handles ("@techgarage"), channel names are not ("Tech Garage"). */
    private static String normalize(String name) {
        return name.replace("@", "").replace(" ", "").toLowerCase();
    }

    private static String initial(String name) {
        String trimmed = name != null ? name.replace("@", "").trim() : "";
        return trimmed.isEmpty() ? "" : trimmed.substring(0, trimmed.offsetByCodePoints(0, 1)).toUpperCase();
    }

    private static final class Backup implements CommentsReceiver.Backup {
        final List<CommentItem> items;
        final int selected;
        final CommentGroup group;

        Backup(List<CommentItem> items, int selected, CommentGroup group) {
            this.items = items;
            this.selected = selected;
            this.group = group;
        }
    }

    private static final class MessageRow extends Row {
        private final CharSequence mText;

        MessageRow(CharSequence text) {
            mText = text;
        }

        @Override
        public int getLayout() {
            return R.layout.you_dialog_row_message;
        }

        @Override
        public void bind(View view) {
            ((TextView) view.findViewById(R.id.you_dialog_title)).setText(mText);
        }
    }

    private final class CommentRow extends Row {
        private final CommentItem mItem;

        CommentRow(CommentItem item, int gapDp) {
            mItem = item;
            setGap(gapDp);
        }

        @Override
        public int getLayout() {
            return R.layout.you_dialog_row_comment;
        }

        @Override
        public void bind(View view) {
            String name = mItem.getAuthorName();
            int[] tint = YouDrawables.tintFor(mContext, name);
            TextView avatar = view.findViewById(R.id.you_dialog_avatar);
            avatar.setText(initial(name));
            avatar.setTextColor(tint[1]);
            avatar.setBackground(YouDrawables.oval(tint[0]));

            ((TextView) view.findViewById(R.id.you_dialog_title)).setText(name);
            ((TextView) view.findViewById(R.id.you_dialog_value)).setText(mItem.getPublishedDate());
            ((TextView) view.findViewById(R.id.you_dialog_desc)).setText(mItem.getMessage());
            view.findViewById(R.id.you_dialog_badge).setVisibility(isVideoAuthor(name) ? View.VISIBLE : View.GONE);

            int likeColor = ContextCompat.getColor(mContext, mItem.isLiked() ? R.color.you_accent : R.color.you_text_secondary);
            boolean hasLikes = !TextUtils.isEmpty(mItem.getLikeCount());
            TextView likes = view.findViewById(R.id.you_dialog_likes);
            ImageView likeIcon = view.findViewById(R.id.you_dialog_like_icon);
            likes.setText(mItem.getLikeCount());
            likes.setTextColor(likeColor);
            likes.setVisibility(hasLikes ? View.VISIBLE : View.GONE);
            likeIcon.setColorFilter(likeColor);
            likeIcon.setVisibility(hasLikes || mItem.isLiked() ? View.VISIBLE : View.GONE);

            boolean hasReplies = !mItem.isEmpty();
            view.findViewById(R.id.you_dialog_replies).setVisibility(hasReplies ? View.VISIBLE : View.GONE);
            ((TextView) view.findViewById(R.id.you_dialog_replies_text)).setText(mItem.getReplyCount());
        }

        @Override
        public void onClick(View view) {
            mReceiver.onCommentClicked(mItem);
        }

        @Override
        public boolean onLongClick(View view) {
            mReceiver.onCommentLongClicked(mItem);
            return true;
        }
    }
}
