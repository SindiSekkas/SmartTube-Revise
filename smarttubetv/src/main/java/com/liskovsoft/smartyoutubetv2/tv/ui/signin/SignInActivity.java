package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.os.Bundle;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

/**
 * Adding an account outside the first run (settings, the account button, sign-in errors).
 */
public class SignInActivity extends LeanbackActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.you_signin_screen);
        SignInScreen screen = findViewById(R.id.you_signin_screen);
        screen.setOnDoneListener(this::finish);
    }
}
