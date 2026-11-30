package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.mediaserviceinterfaces.data.ChatItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;

import java.util.ArrayList;
import java.util.List;

/**
 * Live chat messages in the chat panel of Live.dc.html: the newest message at the bottom, each with
 * the author's initial in a tinted circle and the author's name in that tint.
 */
public class LiveChatView extends RecyclerView {
    private static final int MAX_MESSAGES = 20;
    private final MessagesAdapter mAdapter = new MessagesAdapter();
    private ChatReceiver mChatReceiver;

    public LiveChatView(@NonNull Context context) {
        this(context, null);
    }

    public LiveChatView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, true));
        setAdapter(mAdapter);
        setFocusable(false);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
    }

    public void setChatReceiver(ChatReceiver chatReceiver) {
        if (mChatReceiver != null) {
            mChatReceiver.setCallback(null);
        }

        mChatReceiver = chatReceiver;
        mAdapter.clear();

        if (mChatReceiver != null) {
            mChatReceiver.setCallback(this::addMessage);
        }
    }

    public boolean isActive() {
        return mChatReceiver != null;
    }

    private void addMessage(ChatItem chatItem) {
        if (TextUtils.isEmpty(chatItem.getMessage()) || chatItem.getMessage().trim().isEmpty()) {
            return;
        }

        mAdapter.add(chatItem);
        scrollToPosition(0);
    }

    private static class MessagesAdapter extends RecyclerView.Adapter<MessageHolder> {
        private final List<ChatItem> mItems = new ArrayList<>();

        void add(ChatItem item) {
            mItems.add(0, item);
            notifyItemInserted(0);

            if (mItems.size() > MAX_MESSAGES) {
                mItems.remove(mItems.size() - 1);
                notifyItemRemoved(mItems.size());
            }
        }

        void clear() {
            int count = mItems.size();
            mItems.clear();
            notifyItemRangeRemoved(0, count);
        }

        @NonNull
        @Override
        public MessageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new MessageHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.you_player_chat_message, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull MessageHolder holder, int position) {
            holder.bind(mItems.get(position));
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }
    }

    private static class MessageHolder extends RecyclerView.ViewHolder {
        private final TextView mInitial;
        private final TextView mText;

        MessageHolder(View view) {
            super(view);
            mInitial = view.findViewById(R.id.you_player_chat_initial);
            mText = view.findViewById(R.id.you_player_chat_text);
        }

        void bind(ChatItem item) {
            String author = item.getAuthorName() != null ? item.getAuthorName().trim() : "";
            int[] tint = YouDrawables.tintFor(itemView.getContext(), author);

            mInitial.setBackground(YouDrawables.oval(tint[0]));
            mInitial.setTextColor(tint[1]);
            // Handles like "@name" show the first letter of the name
            String name = author.startsWith("@") ? author.substring(1) : author;
            mInitial.setText(name.isEmpty() ? "" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase());

            SpannableStringBuilder text = new SpannableStringBuilder(author);
            text.setSpan(new ForegroundColorSpan(tint[1]), 0, author.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new FaceSpan(YouFonts.get(itemView.getContext(), YouFonts.BODY_BOLD)), 0, author.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.append(' ').append(item.getMessage());
            mText.setText(text);
        }
    }

    /** Draws a part of the text in another face of the interface font (the author's name in bold). */
    private static class FaceSpan extends MetricAffectingSpan {
        private final Typeface mFace;

        FaceSpan(Typeface face) {
            mFace = face;
        }

        @Override
        public void updateDrawState(TextPaint paint) {
            paint.setTypeface(mFace);
        }

        @Override
        public void updateMeasureState(@NonNull TextPaint paint) {
            paint.setTypeface(mFace);
        }
    }
}
