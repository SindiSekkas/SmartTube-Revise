package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;

import java.io.File;

/**
 * Screens of the app module that presenters open over the current one: text and password input,
 * the proxy panel and the file picker. The app sets them on start; this module can't see its views.
 */
public final class AppScreens {
    public interface Screens {
        void input(Context context, String title, String note, String value, boolean isPassword,
                   SimpleEditDialog.OnChange onChange, Runnable onDismiss);

        void proxy(Context context);

        /** @param root the folder the TV's storage starts from */
        void pickFile(Context context, File root, FileListener listener);
    }

    public interface FileListener {
        void onFile(File file);
    }

    public static Screens sScreens;

    private AppScreens() {
    }
}
