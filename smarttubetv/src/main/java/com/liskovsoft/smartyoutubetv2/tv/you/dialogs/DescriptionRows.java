package com.liskovsoft.smartyoutubetv2.tv.you.dialogs;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.googlecommon.common.helpers.ServiceHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rows of a description, Description.dc.html: the video title, its numbers as chips, the text in
 * paragraphs and the chapters found in it. A chapter is a line that starts with a time code; when
 * the description belongs to a known video, choosing a chapter plays it from there.
 */
final class DescriptionRows {
    private static final Pattern CHAPTER = Pattern.compile("^\\s*\\(?((?:\\d{1,2}:)?\\d{1,2}:\\d{2})\\)?\\s*[-–—|:]?\\s*(\\S.*)$");
    /** Longer paragraphs are cut so that none is taller than the panel. */
    private static final int MAX_PARAGRAPH = 500;

    private DescriptionRows() {
    }

    /**
     * @param close closes the dialog after a chapter starts playing
     */
    static List<Row> build(Context context, CharSequence title, CharSequence text, Runnable close) {
        Video video = DialogVideo.withDescription(context, text);
        List<Row> rows = new ArrayList<>();
        List<String> paragraphs = new ArrayList<>();
        List<Chapter> chapters = new ArrayList<>();
        split(text != null ? text.toString() : "", paragraphs, chapters);

        boolean hasVideoTitle = video != null && !TextUtils.isEmpty(video.getTitleFull());
        rows.add(new TextRow(R.layout.you_dialog_row_heading, hasVideoTitle ? video.getTitleFull() : title));

        List<String> stats = stats(context, video);
        if (!stats.isEmpty()) {
            rows.add(gap(new ChipsRow(stats), 12));
        }

        for (int i = 0; i < paragraphs.size(); i++) {
            rows.add(gap(new TextRow(R.layout.you_dialog_row_text, paragraphs.get(i)), i == 0 ? 12 : 6));
        }

        if (!chapters.isEmpty()) {
            rows.add(gap(new TextRow(R.layout.you_dialog_row_label, context.getString(R.string.you_dialog_chapters)), 12));
            int playing = playingChapter(chapters, DialogVideo.positionMs(context, video));

            for (int i = 0; i < chapters.size(); i++) {
                Chapter chapter = chapters.get(i);
                chapter.isPlaying = i == playing;
                chapter.onClick = video == null ? null : () -> {
                    PlaybackPresenter.instance(context).setPosition(chapter.startMs);
                    close.run();
                };
                rows.add(gap(chapter, i == 0 ? 6 : 3));
            }
        }

        return rows;
    }

    /** Sorts the lines into paragraphs and chapters. Fewer than two time codes are just text. */
    private static void split(String text, List<String> paragraphs, List<Chapter> chapters) {
        String[] lines = text.split("\n");

        for (String line : lines) {
            Matcher matcher = CHAPTER.matcher(line);
            if (matcher.matches()) {
                chapters.add(new Chapter(matcher.group(1), matcher.group(2).trim()));
            }
        }

        if (chapters.size() < 2) {
            chapters.clear();
        }

        StringBuilder paragraph = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();

            if (!chapters.isEmpty() && CHAPTER.matcher(line).matches()) {
                continue;
            }

            if (trimmed.isEmpty() || paragraph.length() + trimmed.length() > MAX_PARAGRAPH) {
                flush(paragraph, paragraphs);
            }

            if (!trimmed.isEmpty()) {
                paragraph.append(paragraph.length() > 0 ? "\n" : "").append(trimmed);
            }
        }

        flush(paragraph, paragraphs);
    }

    private static void flush(StringBuilder paragraph, List<String> paragraphs) {
        if (paragraph.length() > 0) {
            paragraphs.add(paragraph.toString());
            paragraph.setLength(0);
        }
    }

    /** Views and date from the video's second line, without the channel name, and the likes. */
    private static List<String> stats(Context context, Video video) {
        List<String> stats = new ArrayList<>();

        if (video == null) {
            return stats;
        }

        CharSequence info = video.getSecondTitleFull();

        if (info != null) {
            for (String part : info.toString().split(Video.TERTIARY_TEXT_DELIM)) {
                String stat = part.trim();
                if (!stat.isEmpty() && !TextUtils.equals(stat, video.getAuthor())) {
                    stats.add(stat);
                }
            }
        }

        if (!TextUtils.isEmpty(video.likeCount)) {
            stats.add(Math.min(1, stats.size()), context.getString(R.string.you_dialog_likes, video.likeCount));
        }

        return stats;
    }

    private static int playingChapter(List<Chapter> chapters, long positionMs) {
        int playing = -1;

        for (int i = 0; i < chapters.size() && positionMs >= 0; i++) {
            if (chapters.get(i).startMs <= positionMs) {
                playing = i;
            }
        }

        return playing;
    }

    private static Row gap(Row row, int gapDp) {
        row.setGap(gapDp);
        return row;
    }

    private static final class ChipsRow extends Row {
        private final List<String> mStats;

        ChipsRow(List<String> stats) {
            mStats = stats;
        }

        @Override
        public int getLayout() {
            return R.layout.you_dialog_row_chips;
        }

        @Override
        public void bind(View view) {
            LinearLayout chips = (LinearLayout) view;
            Context context = view.getContext();
            chips.removeAllViews();

            for (String stat : mStats) {
                YouText chip = new YouText(context);
                chip.setText(stat);
                chip.setFace(YouFonts.BODY_SEMIBOLD);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
                chip.setTextColor(ContextCompat.getColor(context, R.color.you_text));
                chip.setGravity(Gravity.CENTER_VERTICAL);
                chip.setMaxLines(1);
                chip.setBackgroundResource(R.drawable.you_dialog_chip_bg);
                chip.setPadding(YouViews.dp(context, 10), 0, YouViews.dp(context, 10), 0);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, YouViews.dp(context, 24));
                params.leftMargin = chips.getChildCount() > 0 ? YouViews.dp(context, 5) : 0;
                chips.addView(chip, params);
            }
        }
    }

    private static final class Chapter extends Row {
        final String time;
        final String name;
        final long startMs;
        boolean isPlaying;
        Runnable onClick;

        Chapter(String time, String name) {
            this.time = time;
            this.name = name;
            this.startMs = ServiceHelper.timeTextToMillis(time);
        }

        @Override
        public int getLayout() {
            return R.layout.you_dialog_row_chapter;
        }

        @Override
        public void bind(View view) {
            ((TextView) view.findViewById(R.id.you_dialog_value)).setText(time);
            ((TextView) view.findViewById(R.id.you_dialog_title)).setText(name);
            view.findViewById(R.id.you_dialog_badge).setVisibility(isPlaying ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onClick(View view) {
            if (onClick != null) {
                onClick.run();
            }
        }
    }
}
