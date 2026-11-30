package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags;

import android.os.Bundle;
import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.you.search.SearchFragment;

public class SearchTagsActivity extends LeanbackActivity {
    private SearchFragment mFragment;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mFragment = (SearchFragment) getSupportFragmentManager().findFragmentById(android.R.id.content);

        if (mFragment == null) {
            mFragment = new SearchFragment();
            getSupportFragmentManager().beginTransaction().add(android.R.id.content, mFragment).commit();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // Letters and digits from a remote or a keyboard type into the search field wherever the focus is
        return mFragment.onUnhandledKey(event) || super.onKeyDown(keyCode, event);
    }

    @Override
    public void finishReally() {
        super.finishReally();

        mFragment.onFinish();
    }
}
