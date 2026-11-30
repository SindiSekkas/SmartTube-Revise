package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

public final class YouDrawables {
    /** Background/foreground pairs used for avatars and image placeholders. */
    private static final int[][] TINTS = {
            {R.color.you_tint_blue_bg, R.color.you_tint_blue_fg},
            {R.color.you_tint_purple_bg, R.color.you_tint_purple_fg},
            {R.color.you_tint_pink_bg, R.color.you_tint_pink_fg},
            {R.color.you_tint_yellow_bg, R.color.you_tint_yellow_fg},
            {R.color.you_tint_orange_bg, R.color.you_tint_orange_fg},
            {R.color.you_tint_teal_bg, R.color.you_tint_teal_fg},
            {R.color.you_tint_green_bg, R.color.you_tint_green_fg},
            {R.color.you_tint_red_bg, R.color.you_tint_red_fg}
    };

    private YouDrawables() {
    }

    /** A stable tint for a name, so a channel keeps its colours between screens. */
    public static int[] tintFor(Context context, CharSequence key) {
        int index = key == null ? 0 : Math.abs(key.toString().hashCode() % TINTS.length);
        return new int[] {
                ContextCompat.getColor(context, TINTS[index][0]),
                ContextCompat.getColor(context, TINTS[index][1])
        };
    }

    public static GradientDrawable oval(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    /** Puts the focus ring 5 dp around the given fill, as the you_btn_* drawables do. */
    public static Drawable ringed(Context context, Drawable fill) {
        Drawable ring = ContextCompat.getDrawable(context, R.drawable.you_focus_ring_pill);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {ring, fill});
        int inset = YouViews.dp(context, 5);
        layers.setLayerInset(1, inset, inset, inset, inset);
        return layers;
    }
}
