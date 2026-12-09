package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.annotation.SuppressLint;
import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView;

public class WebBrowserPresenter extends BasePresenter<WebBrowserView> {
    @SuppressLint("StaticFieldLeak")
    private static WebBrowserPresenter sInstance;
    private String mUrl;
    private Video mVideo;

    private WebBrowserPresenter(Context context) {
        super(context);
    }

    public static WebBrowserPresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new WebBrowserPresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    public static void unhold() {
        sInstance = null;
    }

    @Override
    public void onViewInitialized() {
        if (mUrl != null) {
            getView().showLink(mUrl, mVideo);
        }
    }

    public void loadUrl(String url) {
        loadUrl(url, null);
    }

    /** @param video the video the link leads to, shown next to the code */
    public void loadUrl(String url, Video video) {
        mUrl = url;
        mVideo = video;

        getViewManager().startView(WebBrowserView.class);

        if (getView() != null) {
            getView().showLink(url, video);
        }
    }
}
