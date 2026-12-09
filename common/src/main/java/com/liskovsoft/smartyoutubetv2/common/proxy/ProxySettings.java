package com.liskovsoft.smartyoutubetv2.common.proxy;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import com.liskovsoft.sharedutils.okhttp.OkHttpManager;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;


import okhttp3.Request;
import okhttp3.Response;

/**
 * The proxy as the proxy panel edits it: the saved values, applying them to the app and a check
 * of the connection through it.
 */
public final class ProxySettings {
    public interface CheckListener {
        /** @param details each test address with its answer: "youtube.com 200 · google.com 200" */
        void onChecked(boolean works, String details);
    }

    private final Context mContext;
    private final ProxyManager mManager;
    private Proxy.Type mType;
    private String mHost;
    private int mPort;
    private String mUsername;
    private String mPassword;
    private boolean mEnabled;

    public ProxySettings(Context context) {
        mContext = context.getApplicationContext();
        mManager = new ProxyManager(mContext);
        mType = mManager.getProxyType() == Proxy.Type.SOCKS ? Proxy.Type.SOCKS : Proxy.Type.HTTP;

        // No proxy saved yet: it has no address to read.
        if (mManager.getProxyType() != Proxy.Type.DIRECT) {
            mHost = mManager.getProxyHost();
            mPort = mManager.getProxyPort();
            mUsername = mManager.getProxyUsername();
            mPassword = mManager.getProxyPassword();
        }

        mEnabled = GeneralData.instance(mContext).isProxyEnabled() && isComplete();
    }

    public boolean isSupported() {
        return mManager.isProxySupported();
    }

    /** Address and port are set: the proxy can be turned on. */
    public boolean isComplete() {
        return !TextUtils.isEmpty(mHost) && mPort > 0 && mPort < 65536;
    }

    public boolean isEnabled() {
        return mEnabled;
    }

    public boolean isSocks() {
        return mType == Proxy.Type.SOCKS;
    }

    public String getHost() {
        return mHost;
    }

    public int getPort() {
        return mPort;
    }

    public String getUsername() {
        return mUsername;
    }

    public String getPassword() {
        return mPassword;
    }

    public void setEnabled(boolean enabled) {
        mEnabled = enabled && isComplete();
        // Proxy with authentication supported only by OkHttp
        PlayerTweaksData.instance(mContext).setPlayerDataSource(
                mEnabled ? PlayerTweaksData.PLAYER_DATA_SOURCE_OKHTTP : Utils.getFasterDataSource());
        apply();
    }

    public void setSocks(boolean socks) {
        mType = socks ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
        apply();
    }

    public void setHost(String host) {
        mHost = host.trim();
        apply();
    }

    /** @return false for a value that isn't a port */
    public boolean setPort(String port) {
        int value = port.trim().isEmpty() ? 0 : com.liskovsoft.sharedutils.helpers.Helpers.parseInt(port.trim());

        if (value < 0 || value > 65535) {
            return false;
        }

        mPort = value;
        apply();
        return true;
    }

    public void setUsername(String username) {
        mUsername = username;
        apply();
    }

    public void setPassword(String password) {
        mPassword = password;
        apply();
    }

    /** Asks each test address through the proxy, off the main thread, and answers on it. */
    public void check(CheckListener listener) {
        String[] urls = mContext.getString(R.string.proxy_test_urls).split("\n");
        Handler main = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            StringBuilder details = new StringBuilder();
            boolean works = true;

            for (String url : urls) {
                String host = url.replaceFirst("^https?://(www\\.)?", "");
                String answer;

                try (Response response = OkHttpManager.instance().getClient().newCall(new Request.Builder().url(url).head().build()).execute()) {
                    answer = String.valueOf(response.code());
                } catch (Exception e) {
                    works = false;
                    answer = e.getClass().getSimpleName().replace("Exception", "").toLowerCase();
                }

                details.append(details.length() > 0 ? " · " : "").append(host).append(' ').append(answer);
            }

            boolean result = works;
            main.post(() -> listener.onChecked(result, details.toString()));
        }).start();
    }

    /** Saves the values, turns the proxy on or off for the app and its web pages, and drops the old HTTP client. */
    private void apply() {
        if (!isComplete()) {
            mEnabled = false;
        }

        Proxy proxy = isComplete() ? new Proxy(mType, PasswdInetSocketAddress.createUnresolved(mHost, mPort, credential(), credentialPassword())) : null;

        GeneralData.instance(mContext).setProxyEnabled(mEnabled);
        mManager.saveProxyInfoToPrefs(proxy, mEnabled);
        mManager.configureSystemProxy();
        OkHttpManager.unhold();
    }

    /** A login without a password, or the other way round, can't be used: neither is sent then. */
    private String credential() {
        return TextUtils.isEmpty(mUsername) || TextUtils.isEmpty(mPassword) ? null : mUsername;
    }

    private String credentialPassword() {
        return TextUtils.isEmpty(mUsername) || TextUtils.isEmpty(mPassword) ? null : mPassword;
    }
}
