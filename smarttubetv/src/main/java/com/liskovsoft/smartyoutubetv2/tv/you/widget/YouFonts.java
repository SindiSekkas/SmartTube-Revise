package com.liskovsoft.smartyoutubetv2.tv.you.widget;

import android.content.Context;
import android.graphics.Typeface;

import androidx.core.content.res.ResourcesCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The three faces of the interface, read from the APK once and kept for the life of the process.
 * Loading them up front means a screen never draws a frame in the system font first.
 */
public final class YouFonts {
    public static final int BODY = 0;
    public static final int BODY_MEDIUM = 1;
    public static final int BODY_SEMIBOLD = 2;
    public static final int BODY_BOLD = 3;
    public static final int BODY_EXTRA_BOLD = 4;
    public static final int DISPLAY = 5;
    public static final int DISPLAY_MEDIUM = 6;
    public static final int DISPLAY_SEMIBOLD = 7;
    public static final int MONO = 8;
    public static final int MONO_MEDIUM = 9;

    private static final int[] RES = {
            R.font.manrope_regular,
            R.font.manrope_medium,
            R.font.manrope_semibold,
            R.font.manrope_bold,
            R.font.manrope_extrabold,
            R.font.unbounded_regular,
            R.font.unbounded_medium,
            R.font.unbounded_semibold,
            R.font.jetbrains_mono_regular,
            R.font.jetbrains_mono_medium
    };

    private static final Typeface[] sCache = new Typeface[RES.length];

    private YouFonts() {
    }

    /** Loads every face. Call once from Application.onCreate(). */
    public static void preload(Context context) {
        for (int i = 0; i < RES.length; i++) {
            get(context, i);
        }
    }

    public static Typeface get(Context context, int face) {
        if (face < 0 || face >= RES.length) {
            face = BODY;
        }

        Typeface typeface = sCache[face];

        if (typeface == null) {
            try {
                typeface = ResourcesCompat.getFont(context.getApplicationContext(), RES[face]);
            } catch (RuntimeException e) {
                // A broken font file must not take the screen down with it.
                typeface = Typeface.DEFAULT;
            }
            sCache[face] = typeface;
        }

        return typeface;
    }
}
