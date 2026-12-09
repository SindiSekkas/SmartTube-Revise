package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.text.format.Formatter;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.sharedutils.helpers.PermissionHelpers;
import com.liskovsoft.smartyoutubetv2.common.utils.AppScreens;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.QrCodeView;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.Row;
import com.liskovsoft.smartyoutubetv2.tv.you.dialogs.TextRow;
import com.liskovsoft.smartyoutubetv2.tv.you.onboarding.StyledText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FilePicker.dc.html and FileFromPhone.dc.html: a file to import, sent from the phone through a
 * page the TV serves, or picked from the TV's storage. Back goes up a folder before it closes.
 */
final class FilePanel extends OverlayPanel {
    private static final int SOURCE_ROW = 1;
    private final File mRoot;
    private final AppScreens.FileListener mListener;
    private UploadServer mServer;
    private String mAddress;
    private ValueAnimator mPulse;
    private File mFolder;
    private boolean mFromPhone = true;
    private boolean mAskedForStorage;

    FilePanel(Activity activity, File root, AppScreens.FileListener listener) {
        super(activity, R.string.you_files_title);
        setOwnerActivity(activity);
        mRoot = root;
        mFolder = root;
        mListener = listener;
        setOnDismissListener(d -> stopServer());
        showRows();
    }

    @Override
    public void onBackPressed() {
        if (!mFromPhone && mFolder != null && !mFolder.equals(mRoot) && mFolder.getParentFile() != null) {
            mFolder = mFolder.getParentFile();
            showRows();
        } else {
            super.onBackPressed();
        }
    }

    /** Storage access asked for on the TV tab: its answer comes back as the window's focus. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);

        if (hasFocus && mAskedForStorage) {
            mAskedForStorage = false;
            showRows();
        }
    }

    private void showRows() {
        Context c = getContext();
        List<Row> rows = new ArrayList<>();
        rows.add(new TextRow(R.layout.you_dialog_row_lead, c.getString(R.string.you_files_lead)));
        rows.add(segments(new CharSequence[] {c.getString(R.string.you_files_from_phone), c.getString(R.string.you_files_from_tv)},
                () -> mFromPhone ? 0 : 1, index -> {
                    if (mFromPhone != (index == 0)) {
                        mFromPhone = index == 0;
                        showRows();
                    }
                }));

        if (mFromPhone) {
            addPhoneRows(rows);
        } else {
            stopServer();

            if (!PermissionHelpers.hasStoragePermissions(c) && !mAskedForStorage) {
                mAskedForStorage = true;
                PermissionHelpers.verifyStoragePermissions(getOwnerActivity());
            }

            addFileRows(rows);
        }

        setRows(rows, mFromPhone || rows.size() <= 3 ? SOURCE_ROW : 3);
    }

    private void addPhoneRows(List<Row> rows) {
        Context c = getContext();

        if (mServer == null) {
            mServer = new UploadServer(page(c), fonts(c), new File(c.getCacheDir(), "import"), this::received);
            mAddress = mServer.start();
        }

        if (mAddress == null) {
            stopServer();
            rows.add(new TextRow(R.layout.you_dialog_row_message, c.getString(R.string.you_files_no_network)));
            return;
        }

        rows.add(new Row() {
            @Override
            public int getLayout() {
                return R.layout.you_dialog_row_qr;
            }

            @Override
            public void bind(View view) {
                ((QrCodeView) view.findViewById(R.id.you_dialog_qr)).setText(mAddress);
                ((TextView) view.findViewById(R.id.you_dialog_title)).setText(R.string.you_files_scan);
                ((TextView) view.findViewById(R.id.you_dialog_desc)).setText(StyledText.format(c, R.string.you_files_or_open,
                        mAddress.replaceFirst("^http://", "").replaceFirst("/[^/]*/$", ""), YouFonts.MONO, R.color.you_text));
            }
        });
        rows.add(new TextRow(R.layout.you_dialog_row_lead, c.getString(R.string.you_files_same_wifi)));
        rows.add(new Row() {
            @Override
            public int getLayout() {
                return R.layout.you_dialog_row_waiting;
            }

            @Override
            public void bind(View view) {
                ((TextView) view.findViewById(R.id.you_dialog_title)).setText(R.string.you_files_waiting);
                pulse(view.findViewById(R.id.you_dialog_halo));
            }
        });
    }

    private void addFileRows(List<Row> rows) {
        Context c = getContext();
        String path = mFolder.getPath().equals(mRoot.getPath()) ? c.getString(R.string.you_files_storage) :
                c.getString(R.string.you_files_storage) + mFolder.getPath().substring(mRoot.getPath().length()).replace("/", " / ");
        rows.add(new TextRow(R.layout.you_dialog_row_path, path));

        File[] files = mFolder.listFiles(file -> !file.isHidden());

        if (files == null || files.length == 0) {
            rows.add(new TextRow(R.layout.you_dialog_row_message, c.getString(R.string.you_files_empty)));
            return;
        }

        // Folders first, then files, each by name.
        Arrays.sort(files, (a, b) -> a.isDirectory() != b.isDirectory() ? (a.isDirectory() ? -1 : 1) :
                a.getName().compareToIgnoreCase(b.getName()));

        for (File file : files) {
            rows.add(fileRow(file));
        }

        rows.add(new TextRow(R.layout.you_dialog_row_lead, c.getString(R.string.you_files_back_hint)));
    }

    private Row fileRow(File file) {
        Context c = getContext();
        boolean folder = file.isDirectory();

        return new Row() {
            @Override
            public int getLayout() {
                return R.layout.you_dialog_row_file;
            }

            @Override
            public void bind(View view) {
                ImageView icon = view.findViewById(R.id.you_dialog_icon);
                icon.setImageResource(folder ? R.drawable.you_ic_folder : R.drawable.you_ic_file);
                icon.setColorFilter(ContextCompat.getColor(c, folder ? R.color.you_text_secondary : R.color.you_text));
                ((TextView) view.findViewById(R.id.you_dialog_title)).setText(file.getName());

                TextView value = view.findViewById(R.id.you_dialog_value);
                value.setVisibility(folder ? View.GONE : View.VISIBLE);
                value.setText(folder ? null : Formatter.formatShortFileSize(c, file.length()) + " · " +
                        DateUtils.formatDateTime(c, file.lastModified(), DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH | DateUtils.FORMAT_NO_YEAR));

                ImageView end = view.findViewById(R.id.you_dialog_end);
                end.setVisibility(folder ? View.VISIBLE : View.GONE);
                end.setImageResource(R.drawable.you_ic_chevron_right);
                end.setColorFilter(ContextCompat.getColor(c, R.color.you_text_caption));
            }

            @Override
            public void onClick(View view) {
                if (folder) {
                    mFolder = file;
                    showRows();
                } else {
                    dismiss();
                    mListener.onFile(file);
                }
            }
        };
    }

    private void received(File file) {
        dismiss();
        mListener.onFile(file);
    }

    private void stopServer() {
        if (mServer != null) {
            mServer.stop();
            mServer = null;
        }

        if (mPulse != null) {
            mPulse.cancel();
            mPulse = null;
        }
    }

    /** The waiting dot breathes, as on the sign-in screen. */
    private void pulse(View halo) {
        if (mPulse != null) {
            mPulse.cancel();
        }

        mPulse = ObjectAnimator.ofPropertyValuesHolder(halo,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 0.55f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 0.55f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.3f));
        mPulse.setDuration(900);
        mPulse.setRepeatCount(ValueAnimator.INFINITE);
        mPulse.setRepeatMode(ValueAnimator.REVERSE);
        mPulse.setInterpolator(new AccelerateDecelerateInterpolator());
        mPulse.start();
    }

    /** The phone page in the language of the app. */
    private static String page(Context c) {
        String[][] words = {
                {"lang", c.getResources().getConfiguration().locale.getLanguage()},
                {"title", c.getString(R.string.you_files_title)},
                {"lead", c.getString(R.string.you_upload_lead)},
                {"choose", c.getString(R.string.you_upload_choose)},
                {"other", c.getString(R.string.you_upload_other)},
                {"hint", c.getString(R.string.you_files_lead)},
                {"send", c.getString(R.string.you_upload_send)},
                {"sent", c.getString(R.string.you_upload_sent)},
                {"failed", c.getString(R.string.you_upload_failed)},
                {"kb", c.getString(R.string.you_upload_kb)},
                {"mb", c.getString(R.string.you_upload_mb)}
        };
        String page = new String(read(c.getAssets(), "you_upload.html"));

        for (String[] word : words) {
            page = page.replace("{{" + word[0] + "}}", TextUtils.htmlEncode(word[1]));
        }

        return page;
    }

    private static Map<String, byte[]> fonts(Context c) {
        Map<String, byte[]> fonts = new HashMap<>();
        fonts.put("display.ttf", read(c.getResources().openRawResource(R.font.unbounded_medium)));
        fonts.put("body.ttf", read(c.getResources().openRawResource(R.font.manrope_semibold)));
        return fonts;
    }

    private static byte[] read(android.content.res.AssetManager assets, String name) {
        try {
            return read(assets.open(name));
        } catch (IOException e) {
            return new byte[0];
        }
    }

    private static byte[] read(InputStream in) {
        try (InputStream stream = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];

            for (int n = stream.read(buffer); n > 0; n = stream.read(buffer)) {
                out.write(buffer, 0, n);
            }

            return out.toByteArray();
        } catch (IOException e) {
            return new byte[0];
        }
    }
}
