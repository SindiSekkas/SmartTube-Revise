package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Focus feedback shared by every screen: the focused card grows by 4 % from its top edge,
 * while the accent ring fades in through the drawable selectors (see you_focus_ring_*.xml).
 */
public final class YouFocus {
    public static final float CARD_SCALE = 1.04f;
    private static final Interpolator EASE = new DecelerateInterpolator(1.6f);

    private YouFocus() {
    }

    /** Grows the view from its top edge while it holds focus. */
    public static void scaleFromTop(View view) {
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            v.setPivotX((r - l) / 2f);
            v.setPivotY(0);
        });
        listen(view, CARD_SCALE);
    }

    /** Grows the view from its centre while it holds focus. */
    public static void scaleFromCenter(View view, float scale) {
        listen(view, scale);
    }

    private static void listen(View view, float scale) {
        View.OnFocusChangeListener previous = view.getOnFocusChangeListener();
        view.setOnFocusChangeListener((v, hasFocus) -> {
            animateScale(v, hasFocus ? scale : 1f);
            if (previous != null) {
                previous.onFocusChange(v, hasFocus);
            }
        });
    }

    public static void animateScale(View view, float scale) {
        view.animate()
                .scaleX(scale)
                .scaleY(scale)
                .setDuration(view.getResources().getInteger(R.integer.you_anim_focus))
                .setInterpolator(EASE)
                .start();
    }
}
