package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import com.liskovsoft.smartyoutubetv2.common.utils.AppScreens;
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.io.File;

/**
 * The input, proxy and file screens the presenters open (see {@link AppScreens}). They are windows
 * over a screen, and presenters often close their menu right before asking: then the window waits
 * for the screen that comes back and opens over it.
 */
public final class YouScreens implements AppScreens.Screens, Application.ActivityLifecycleCallbacks {
    private interface Show {
        void show(Activity activity);
    }

    private Activity mResumed;
    private Show mPending;

    @Override
    public void input(Context context, String title, String note, String value, boolean isPassword,
                      SimpleEditDialog.OnChange onChange, Runnable onDismiss) {
        open(context, activity -> InputDialog.show(activity, title, note, value, isPassword, onChange, onDismiss));
    }

    @Override
    public void proxy(Context context) {
        open(context, activity -> new ProxyPanel(activity).show());
    }

    @Override
    public void pickFile(Context context, File root, AppScreens.FileListener listener) {
        open(context, activity -> new FilePanel(activity, root, listener).show());
    }

    private void open(Context context, Show show) {
        Activity activity = context instanceof Activity && Utils.checkActivity((Activity) context) ? (Activity) context :
                Utils.checkActivity(mResumed) ? mResumed : null;

        if (activity != null) {
            show.show(activity);
        } else {
            mPending = show;
        }
    }

    @Override
    public void onActivityResumed(Activity activity) {
        mResumed = activity;

        if (mPending != null && Utils.checkActivity(activity)) {
            Show pending = mPending;
            mPending = null;
            pending.show(activity);
        }
    }

    @Override
    public void onActivityPaused(Activity activity) {
        if (mResumed == activity) {
            mResumed = null;
        }
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(Activity activity) {
    }

    @Override
    public void onActivityStopped(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
    }
}
