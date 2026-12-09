package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;

import com.liskovsoft.smartyoutubetv2.common.proxy.ProxySettings;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.channel.FaceSpan;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.Row;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.TextRow;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;

import java.util.ArrayList;
import java.util.List;

/**
 * Proxy.dc.html: the proxy of the app. Every change is saved and applied at once; the proxy can be
 * turned on once it has an address and a port, and checked while it is on.
 */
final class ProxyPanel extends OverlayPanel {
    private static final int TOGGLE_ROW = 1;
    private final ProxySettings mSettings;
    /** The answer of the last check, or null while there was none since the last change. */
    private CharSequence mCheckValue;
    private CharSequence mCheckDetails;

    ProxyPanel(Context context) {
        super(context, R.string.you_proxy_title);
        mSettings = new ProxySettings(context);
        showRows(TOGGLE_ROW);
    }

    private void showRows(int focus) {
        Context c = getContext();
        List<Row> rows = new ArrayList<>();
        rows.add(new TextRow(R.layout.you_dialog_row_lead, c.getString(R.string.you_proxy_lead)));
        rows.add(toggle(() -> c.getString(R.string.you_proxy_use),
                () -> mSettings.isComplete() ? null : c.getString(R.string.you_proxy_need_address),
                mSettings::isEnabled,
                this::toggleEnabled));
        rows.add(segments(new CharSequence[] {"HTTP(S)", "SOCKS"}, () -> mSettings.isSocks() ? 1 : 0, index -> {
            mSettings.setSocks(index == 1);
            changed();
        }));
        rows.add(button(() -> c.getString(R.string.you_proxy_address), null,
                () -> mono(mSettings.getHost()), true, this::editHost));
        rows.add(button(() -> c.getString(R.string.you_proxy_port), null,
                () -> mSettings.getPort() > 0 ? mono(String.valueOf(mSettings.getPort())) : c.getString(R.string.you_proxy_not_set), true, this::editPort));
        rows.add(button(() -> c.getString(R.string.you_proxy_login), null,
                () -> TextUtils.isEmpty(mSettings.getUsername()) ? c.getString(R.string.you_proxy_not_set) : mSettings.getUsername(), true, this::editUsername));
        rows.add(button(() -> c.getString(R.string.you_proxy_password), null,
                () -> TextUtils.isEmpty(mSettings.getPassword()) ? c.getString(R.string.you_proxy_not_set) : "••••••", true, this::editPassword));

        if (mSettings.isEnabled()) {
            rows.add(button(() -> c.getString(R.string.you_proxy_check), () -> mCheckDetails, () -> mCheckValue, false, this::check));
        }

        setRows(rows, focus);
    }

    private void toggleEnabled() {
        if (!mSettings.isComplete()) {
            return;
        }

        mSettings.setEnabled(!mSettings.isEnabled());
        mCheckValue = mCheckDetails = null;
        // The check row comes and goes with the switch.
        showRows(TOGGLE_ROW);
    }

    private void editHost() {
        Context c = getContext();
        InputDialog.show(c, c.getString(R.string.you_proxy_address), c.getString(R.string.proxy_host_hint), mSettings.getHost(),
                false, false, false, value -> {
                    mSettings.setHost(value);
                    changed();
                    return true;
                });
    }

    private void editPort() {
        Context c = getContext();
        InputDialog.show(c, c.getString(R.string.you_proxy_port), null, mSettings.getPort() > 0 ? String.valueOf(mSettings.getPort()) : null,
                false, true, true, value -> {
                    boolean taken = mSettings.setPort(value);
                    changed();
                    return taken;
                });
    }

    private void editUsername() {
        Context c = getContext();
        InputDialog.show(c, c.getString(R.string.you_proxy_login), c.getString(R.string.proxy_username_hint), mSettings.getUsername(),
                false, false, true, value -> {
                    mSettings.setUsername(value);
                    changed();
                    return true;
                });
    }

    private void editPassword() {
        Context c = getContext();
        InputDialog.show(c, c.getString(R.string.proxy_password_hint), null, null, true, false, true, value -> {
            mSettings.setPassword(value);
            changed();
            return true;
        });
    }

    private void check() {
        mCheckValue = getContext().getString(R.string.you_proxy_checking);
        mCheckDetails = null;
        refresh();
        mSettings.check((works, details) -> {
            mCheckValue = getContext().getString(works ? R.string.you_proxy_works : R.string.you_proxy_fails);
            mCheckDetails = mono(details);
            refresh();
        });
    }

    /** A change may turn the proxy off (no address) and makes the last check stale. */
    private void changed() {
        mCheckValue = mCheckDetails = null;
        refresh();

        if (!mSettings.isEnabled() && hasCheckRow()) {
            showRows(TOGGLE_ROW);
        }
    }

    private boolean hasCheckRow() {
        return getRowCount() > 7;
    }

    private CharSequence mono(String text) {
        if (TextUtils.isEmpty(text)) {
            return getContext().getString(R.string.you_proxy_not_set);
        }

        SpannableString span = new SpannableString(text);
        span.setSpan(new FaceSpan(YouFonts.get(getContext(), YouFonts.MONO)), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return span;
    }
}
