package com.liskovsoft.smartyoutubetv2.tv.ui.webbrowser;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.WebBrowserPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.QrCodeView;
import com.liskovsoft.smartyoutubetv2.tv.you.onboarding.StyledText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * ShareQr.dc.html: a link as a QR code over the screen it was opened from, so it opens on the
 * phone instead of on the TV. A video link shows the video and the moment it starts from.
 */
public class WebBrowserActivity extends MotherActivity implements WebBrowserView {
    private WebBrowserPresenter mPresenter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.you_system_qr);
        YouMotion.fadeIn(findViewById(R.id.you_system_qr));

        View done = findViewById(R.id.you_system_qr_done);
        done.setOnClickListener(v -> finish());
        done.requestFocus();
        YouViews.clipRound(findViewById(R.id.you_system_qr_thumb), YouViews.dp(this, 7));

        mPresenter = WebBrowserPresenter.instance(this);
        mPresenter.setView(this);
        mPresenter.onViewInitialized();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mPresenter.onViewDestroyed();
    }

    /** It faded in (YouMotion.fadeIn) and fades out the same way: the window has no animation of its own. */
    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, R.anim.you_dialog_exit);
    }

    /** The window stays translucent, as the manifest theme makes it. */
    @Override
    protected void initTheme() {
    }

    @Override
    public void showLink(String url, Video video) {
        ((QrCodeView) findViewById(R.id.you_system_qr_code)).setText(url);
        TextView lead = findViewById(R.id.you_system_qr_lead);
        findViewById(R.id.you_system_qr_video).setVisibility(video != null ? View.VISIBLE : View.GONE);

        if (video == null) {
            lead.setText(StyledText.format(this, R.string.you_qr_link, url.replaceFirst("^https?://", ""), YouFonts.MONO, R.color.you_text));
            return;
        }

        int startSec = Helpers.parseInt(Uri.parse(url).getQueryParameter("t"));
        lead.setText(startSec > 0 ?
                StyledText.format(this, R.string.you_qr_video_at, clock(startSec), YouFonts.MONO, R.color.you_accent) :
                getString(R.string.you_qr_video));

        ((TextView) findViewById(R.id.you_system_qr_video_title)).setText(video.getTitle());
        TextView author = findViewById(R.id.you_system_qr_video_author);
        author.setText(video.getAuthor());
        author.setVisibility(TextUtils.isEmpty(video.getAuthor()) ? View.GONE : View.VISIBLE);

        Glide.with(getApplicationContext())
                .load(video.getCardImageUrl())
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .into((ImageView) findViewById(R.id.you_system_qr_thumb));
    }

    private static String clock(int seconds) {
        int hours = seconds / 3600;
        String minutesSeconds = String.format("%02d:%02d", seconds / 60 % 60, seconds % 60);
        return hours > 0 ? hours + ":" + minutesSeconds : minutesSeconds.replaceFirst("^0", "");
    }
}
