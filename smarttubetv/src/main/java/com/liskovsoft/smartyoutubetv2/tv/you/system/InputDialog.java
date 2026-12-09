package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.app.Dialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.search.SearchKeyboardView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.TopBarView;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouMotion;

/**
 * TextInput.dc.html and Password.dc.html: a line of text on a panel over the screen it was asked
 * from, or a password on a screen of its own. The on-screen keyboard types into the field, and so
 * do a remote with letters and a USB keyboard; the system keyboard opens from the field itself.
 */
public final class InputDialog extends Dialog {
    private final boolean mIsPassword;
    private final boolean mAllowsEmpty;
    private final SimpleEditDialog.OnChange mOnChange;
    private final EditText mText;
    private final View mCaret;
    private boolean mIsShown;

    public static void show(Context context, String title, String note, String value, boolean isPassword,
                            SimpleEditDialog.OnChange onChange, Runnable onDismiss) {
        show(new InputDialog(context, title, note, value, isPassword, false, false, onChange), onDismiss);
    }

    /**
     * @param digits open the keyboard on digits
     * @param allowsEmpty an empty value clears the setting instead of being refused
     */
    static void show(Context context, String title, String note, String value, boolean isPassword, boolean digits,
                     boolean allowsEmpty, SimpleEditDialog.OnChange onChange) {
        show(new InputDialog(context, title, note, value, isPassword, digits, allowsEmpty, onChange), null);
    }

    private static void show(InputDialog dialog, Runnable onDismiss) {
        if (onDismiss != null) {
            dialog.setOnDismissListener(d -> onDismiss.run());
        }

        try {
            dialog.show();
        } catch (WindowManager.BadTokenException e) {
            // The screen it was asked from has closed meanwhile.
            e.printStackTrace();
        }
    }

    private InputDialog(Context context, String title, String note, String value, boolean isPassword, boolean digits,
                        boolean allowsEmpty, SimpleEditDialog.OnChange onChange) {
        super(context, R.style.you_overlay_dialog_theme);
        mIsPassword = isPassword;
        mAllowsEmpty = allowsEmpty;
        mOnChange = onChange;
        setContentView(isPassword ? R.layout.you_input_password : R.layout.you_input_panel);

        ((TextView) findViewById(R.id.you_input_title)).setText(title);
        mText = findViewById(R.id.you_input_text);
        mCaret = findViewById(R.id.you_input_caret);

        TextView noteView = findViewById(R.id.you_input_note);
        if (noteView != null && !TextUtils.isEmpty(note)) {
            noteView.setText(note);
            noteView.setVisibility(View.VISIBLE);
        }

        TextView wordmark = findViewById(R.id.you_input_wordmark);
        if (wordmark != null) {
            wordmark.setText(TopBarView.wordmark(context));
        }

        SearchKeyboardView keyboard = new SearchKeyboardView(context, true);
        ((ViewGroup) findViewById(R.id.you_input_keyboard)).addView(keyboard);
        keyboard.setActionLabel(context.getString(R.string.you_input_done));
        keyboard.setListener(new SearchKeyboardView.Listener() {
            @Override
            public void onText(String text) {
                mText.append(text);
                hideError();
            }

            @Override
            public void onBackspace() {
                backspace();
            }

            @Override
            public void onSearch() {
                submit();
            }
        });

        if (isPassword) {
            // Passwords are typed in English unless the person switches.
            keyboard.setRussian(false);
            mText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            mText.setTransformationMethod(PasswordTransformationMethod.getInstance());
            View show = findViewById(R.id.you_input_show);
            show.setVisibility(View.VISIBLE);
            show.setOnClickListener(v -> toggleShown());
        } else if (digits || value != null && value.matches("-?[\\d.,]+")) {
            keyboard.showDigits();
        } else if (TextUtils.isEmpty(value)) {
            keyboard.setShift(true);
        }

        if (value != null) {
            mText.setText(value);
        }

        mText.setOnEditorActionListener((v, actionId, event) -> {
            submit();
            return true;
        });
        // The field shows its own blinking caret while it has focus, the static accent one otherwise.
        mText.setOnFocusChangeListener((v, hasFocus) -> {
            mText.setCursorVisible(hasFocus);
            mCaret.setVisibility(hasFocus ? View.INVISIBLE : View.VISIBLE);
            if (hasFocus) {
                mText.setSelection(mText.length());
            }
        });

        View firstKey = keyboard.getFirstKey();
        firstKey.post(firstKey::requestFocus);
        YouMotion.fadeIn(findViewById(R.id.you_input_root));
    }

    /** Letters and Delete from a remote or a keyboard go to the field wherever the focus is. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && !mText.hasFocus()) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_DEL) {
                backspace();
                return true;
            }

            int codePoint = event.getUnicodeChar();

            if (codePoint > 0 && !Character.isISOControl(codePoint)) {
                mText.append(new String(Character.toChars(codePoint)));
                hideError();
                return true;
            }
        }

        return super.dispatchKeyEvent(event);
    }

    private void submit() {
        String value = mText.getText().toString();

        if (value.isEmpty() && !mAllowsEmpty) {
            showError(R.string.you_input_empty);
            return;
        }

        if (mOnChange.onChange(value)) {
            dismiss();
        } else if (mIsPassword) {
            mText.setText(null);
            showError(R.string.you_password_wrong);
        }
    }

    private void backspace() {
        Editable text = mText.getText();
        int end = text.length();

        if (end > 0) {
            text.delete(end - Character.charCount(Character.codePointBefore(text, end)), end);
        }

        hideError();
    }

    private void toggleShown() {
        mIsShown = !mIsShown;
        mText.setTransformationMethod(mIsShown ? null : PasswordTransformationMethod.getInstance());
        mText.setSelection(mText.length());
        ((TextView) findViewById(R.id.you_input_show_label)).setText(mIsShown ? R.string.you_password_hide : R.string.you_password_show);
    }

    private void showError(int message) {
        ((TextView) findViewById(R.id.you_input_error_text)).setText(message);
        findViewById(R.id.you_input_error).setVisibility(View.VISIBLE);
        findViewById(R.id.you_input_field).setBackgroundResource(R.drawable.you_input_field_error_bg);
    }

    private void hideError() {
        View error = findViewById(R.id.you_input_error);

        if (error.getVisibility() == View.VISIBLE) {
            error.setVisibility(View.GONE);
            findViewById(R.id.you_input_field).setBackgroundResource(R.drawable.you_input_field_bg);
        }
    }
}
