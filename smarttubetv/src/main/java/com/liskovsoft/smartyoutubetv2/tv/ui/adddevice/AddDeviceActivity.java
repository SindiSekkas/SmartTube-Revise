package com.liskovsoft.smartyoutubetv2.tv.ui.adddevice;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.AddDevicePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * Pairing.dc.html: the code a phone's YouTube app takes to cast to this TV.
 */
public class AddDeviceActivity extends LeanbackActivity implements AddDeviceView {
    private AddDevicePresenter mPresenter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.you_pairing_screen);
        YouMotion.fadeIn(findViewById(R.id.you_pairing_screen));

        ((TextView) findViewById(R.id.you_pairing_wordmark)).setText(TopBarView.wordmark(this));
        View done = findViewById(R.id.you_pairing_done);
        done.setOnClickListener(v -> finish());
        done.requestFocus();

        mPresenter = AddDevicePresenter.instance(this);
        mPresenter.setView(this);
        mPresenter.onViewInitialized();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mPresenter.onViewDestroyed();
    }

    @Override
    public void finish() {
        super.finish();

        finishReally();
    }

    /** The code comes as digits in groups ("836 172 621 048"); anything else is the error of the request. */
    @Override
    public void showCode(String userCode) {
        if (userCode == null) {
            return;
        }

        boolean failed = !userCode.matches("[\\d\\s-]+");
        findViewById(R.id.you_pairing_label).setVisibility(failed ? View.GONE : View.VISIBLE);
        findViewById(R.id.you_pairing_code).setVisibility(failed ? View.GONE : View.VISIBLE);
        findViewById(R.id.you_pairing_error).setVisibility(failed ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.you_pairing_note)).setText(failed ? userCode : getString(R.string.you_pairing_gboard));

        if (!failed) {
            showDigits(userCode.replaceAll("\\D", ""));
        }
    }

    @Override
    public void close() {
        finish();
    }

    private void showDigits(String digits) {
        GridLayout code = findViewById(R.id.you_pairing_code);
        code.removeAllViews();
        int digitGap = YouViews.dp(this, 5);
        int groupGap = YouViews.dp(this, 14);

        for (int start = 0; start < digits.length(); start += 3) {
            int group = start / 3;
            LinearLayout boxes = new LinearLayout(this);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.leftMargin = group % 2 == 1 ? groupGap : 0;
            lp.topMargin = group >= 2 ? groupGap : 0;
            boxes.setLayoutParams(lp);

            for (int i = start; i < Math.min(start + 3, digits.length()); i++) {
                YouText box = new YouText(this);
                LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(YouViews.dp(this, 42), YouViews.dp(this, 56));
                boxLp.leftMargin = i == start ? 0 : digitGap;
                box.setLayoutParams(boxLp);
                box.setGravity(Gravity.CENTER);
                box.setBackgroundResource(R.drawable.you_pairing_char);
                box.setTextColor(ContextCompat.getColor(this, R.color.you_text));
                box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 25);
                box.setFace(YouFonts.DISPLAY_MEDIUM);
                box.setText(String.valueOf(digits.charAt(i)));
                boxes.addView(box);
            }

            code.addView(boxes);
        }
    }
}
