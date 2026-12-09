package com.liskovsoft.smartyoutubetv2.common.app.views;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

/** A link shown as a QR code, to open on the phone. */
public interface WebBrowserView {
    /** @param video the video the link leads to, or null for any other link */
    void showLink(String url, Video video);
}
