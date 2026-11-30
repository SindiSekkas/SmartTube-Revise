package com.liskovsoft.smartyoutubetv2.common.app.views;

import java.util.List;

public interface AppUpdateView {
    /**
     * @param source host the update comes from, e.g. github.com
     */
    void showUpdate(String versionName, List<String> changelog, long sizeBytes, String source);
    void close();
}
