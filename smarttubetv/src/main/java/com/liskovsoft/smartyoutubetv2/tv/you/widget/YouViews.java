package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Outline;
import android.os.Build;
import android.view.View;
import android.view.ViewOutlineProvider;

public final class YouViews {
    private YouViews() {
    }

    public static int dp(Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    /**
     * Clips the view and its children to a rounded rectangle, the way the mockups use
     * {@code overflow: hidden}. Android 4.x has no outline clipping and keeps square corners.
     */
    public static void clipRound(View view, float radiusPx) {
        if (Build.VERSION.SDK_INT >= 21) {
            clipRoundApi21(view, radiusPx);
        }
    }

    @TargetApi(21)
    private static void clipRoundApi21(View view, float radiusPx) {
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radiusPx);
            }
        });
        view.setClipToOutline(true);
    }
}
