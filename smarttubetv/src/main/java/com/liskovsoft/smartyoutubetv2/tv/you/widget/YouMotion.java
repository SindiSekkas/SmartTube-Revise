package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Fades for what a screen swaps in place: a section, tab or step that opens, placeholders giving way
 * to content, states that come and go. Things fade in over the panel time and out over the shorter
 * focus time, so the new state is never late.
 */
public final class YouMotion {
    private static final Interpolator IN = new DecelerateInterpolator();
    private static final Interpolator OUT = new AccelerateInterpolator();

    private YouMotion() {
    }

    /** Brings the view in from transparent: content that has just replaced what was there. */
    public static void fadeIn(View view) {
        view.animate().cancel();
        view.setAlpha(0);
        animateIn(view);
    }

    /** Fades the view out, then runs {@code then}; it doesn't run if another animation of the view takes over. */
    public static void fadeOut(View view, Runnable then) {
        view.animate().cancel();
        view.animate()
                .alpha(0)
                .setDuration(view.getResources().getInteger(R.integer.you_anim_focus))
                .setInterpolator(OUT)
                .withLayer()
                .withEndAction(then)
                .start();
    }

    /**
     * Shows or hides the view with a fade, ending GONE when hidden. Calls that don't change where
     * the view is heading are ignored, so it can be called on every state update.
     */
    public static void setShown(View view, boolean shown) {
        Object heading = view.getTag(R.id.you_motion_shown);
        boolean isShown = heading != null ? (Boolean) heading : view.getVisibility() == View.VISIBLE;

        if (shown == isShown) {
            return;
        }

        view.setTag(R.id.you_motion_shown, shown);

        if (!shown) {
            fadeOut(view, () -> view.setVisibility(View.GONE));
            return;
        }

        // Caught while fading out, it turns back from where it is.
        view.animate().cancel();
        if (view.getVisibility() != View.VISIBLE) {
            view.setAlpha(0);
            view.setVisibility(View.VISIBLE);
        }
        animateIn(view);
    }

    private static void animateIn(View view) {
        view.animate()
                .alpha(1)
                .setDuration(view.getResources().getInteger(R.integer.you_anim_panel))
                .setInterpolator(IN)
                .withLayer()
                .start();
    }
}
