package com.liskovsoft.smartyoutubetv2.tv.you.settings;

import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The one way into the settings screen, used by the top bar and anywhere else that opens settings.
 * The screen is a dialog with {@link #DIALOG_ID}, drawn by the dialog view as {@link SettingsScreen}.
 */
public final class SettingsLauncher {
    public static final int DIALOG_ID = 702;

    private SettingsLauncher() {
    }

    /** Opens the settings, after the settings password if one is set. */
    public static void open(Context context) {
        String password = GeneralData.instance(context).getSettingsPassword();

        if (password == null) {
            show(context);
            return;
        }

        SimpleEditDialog.showPassword(context, context.getString(R.string.enter_settings_password), null, value -> {
            if (Utils.passwordMatch(password, value)) {
                show(context);
                return true;
            }

            return false;
        });
    }

    private static void show(Context context) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        dialog.setId(DIALOG_ID);
        dialog.showDialog(context.getString(R.string.you_settings_title));
    }
}
