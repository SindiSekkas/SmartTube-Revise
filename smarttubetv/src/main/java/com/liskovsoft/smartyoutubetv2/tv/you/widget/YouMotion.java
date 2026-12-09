package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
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
        view.setTag(R.id.you_motion_fade_in, null); // a fade-in still waiting to start won't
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
     * the view is heading are ignored, so it can be called on every state update. A view that is
     * fading out takes no focus any more. Views driven by it change visibility only through it.
     */
    public static void setShown(View view, boolean shown) {
        if (shown == isShown(view)) {
            return;
        }

        view.setTag(R.id.you_motion_shown, shown);

        if (!shown) {
            setFocusBlocked(view, true);
            fadeOut(view, () -> view.setVisibility(View.GONE));
            return;
        }

        // Caught while fading out, it turns back from where it is.
        view.animate().cancel();
        setFocusBlocked(view, false);
        if (view.getVisibility() != View.VISIBLE) {
            view.setAlpha(0);
            view.setVisibility(View.VISIBLE);
        }
        animateIn(view);
    }

    /** Where the view is heading: shown, even while it still fades in, or hidden while it fades out. */
    public static boolean isShown(View view) {
        Object heading = view.getTag(R.id.you_motion_shown);
        return heading != null ? (Boolean) heading : view.getVisibility() == View.VISIBLE;
    }

    /** Keeps the focus out of a container while it fades away, and lets it back in when it returns. */
    private static void setFocusBlocked(View view, boolean blocked) {
        if (!(view instanceof ViewGroup)) {
            return;
        }

        ViewGroup group = (ViewGroup) view;
        Object saved = group.getTag(R.id.you_motion_focusability);

        if (blocked && saved == null) {
            group.setTag(R.id.you_motion_focusability, group.getDescendantFocusability());
            group.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        } else if (!blocked && saved != null) {
            group.setDescendantFocusability((Integer) saved);
            group.setTag(R.id.you_motion_focusability, null);
        }
    }

    /**
     * The frame after a swap lays out and draws what was swapped in. On a weak TV that one frame can
     * outlast the whole fade, which then shows up finished, as a jump. So the fade starts on the
     * frame after it, once the new content is ready and only waits for its turn on screen.
     */
    private static void animateIn(View view) {
        Object fade = new Object();
        view.setTag(R.id.you_motion_fade_in, fade);

        view.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                view.getViewTreeObserver().removeOnPreDrawListener(this);
                // Runs after this frame is drawn; skipped if another fade has taken over meanwhile.
                view.post(() -> {
                    if (view.getTag(R.id.you_motion_fade_in) != fade) {
                        return;
                    }

                    view.setTag(R.id.you_motion_fade_in, null);
                    view.animate()
                            .alpha(1)
                            .setDuration(view.getResources().getInteger(R.integer.you_anim_panel))
                            .setInterpolator(IN)
                            .withLayer()
                            .start();
                });
                return true;
            }
        });
        view.invalidate();
    }
}
