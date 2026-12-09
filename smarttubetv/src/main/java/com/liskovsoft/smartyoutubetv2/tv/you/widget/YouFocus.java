package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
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
        // Not view.animate(): a RecyclerView's item animator cancels that one whenever it slides or removes
        // a card, which left the card that took the focus small and a recycled card still grown.
        // One animator per view, so each focus change takes over from where the last one is.
        ObjectAnimator animator = new ObjectAnimator();
        animator.setTarget(view);
        animator.setDuration(view.getResources().getInteger(R.integer.you_anim_focus));
        animator.setInterpolator(EASE);

        view.setOnFocusChangeListener((v, hasFocus) -> {
            float to = hasFocus ? scale : 1f;
            animator.cancel();
            animator.setValues(PropertyValuesHolder.ofFloat(View.SCALE_X, to), PropertyValuesHolder.ofFloat(View.SCALE_Y, to));
            animator.start();
            if (previous != null) {
                previous.onFocusChange(v, hasFocus);
            }
        });
    }
}
