package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.text.TextUtils;

import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.mediaserviceinterfaces.data.ChatItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.Collections;

/**
 * Live chat in a side panel: messages stream in at the end, and the list follows them while
 * the focus is on the newest one.
 */
final class ChatSection {
    private static final int MAX_MESSAGES = 100;

    private ChatSection() {
    }

    static void start(ChatReceiver receiver, RowAdapter adapter, VerticalGridView grid) {
        receiver.setCallback(item -> {
            boolean isFollowing = grid.getSelectedPosition() >= adapter.getItemCount() - 1;
            adapter.addRows(Collections.singletonList(row(item)));

            if (adapter.getItemCount() > MAX_MESSAGES) {
                adapter.removeRow(0);
            }

            if (isFollowing) {
                grid.setSelectedPositionSmooth(adapter.getItemCount() - 1);
            }
        });
    }

    private static Row row(ChatItem item) {
        CharSequence text = TextUtils.isEmpty(item.getMessage()) ? Utils.bold(item.getAuthorName()) :
                TextUtils.concat(Utils.bold(item.getAuthorName()), ": ", item.getMessage());
        Row row = new TextRow(R.layout.you_dialog_row_text, text);
        row.setGap(4);
        return row;
    }
}
