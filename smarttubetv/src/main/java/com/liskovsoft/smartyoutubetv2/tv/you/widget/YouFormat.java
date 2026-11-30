package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.text.TextUtils;

/**
 * Text clean-up shared by the screens.
 */
public final class YouFormat {
    private YouFormat() {
    }

    /**
     * Second line of a card. The data layer joins channel, views and date with bullets;
     * the design uses a middle dot with spaces: "Channel · 410K views · 1 week ago".
     */
    public static CharSequence meta(CharSequence secondTitle) {
        if (TextUtils.isEmpty(secondTitle)) {
            return "";
        }

        return secondTitle.toString()
                .replace('\n', ' ')
                .replaceAll("\\s*[•\u2022]\\s*", " · ")
                .trim();
    }
}
