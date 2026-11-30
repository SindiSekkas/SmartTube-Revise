package com.liskovsoft.smartyoutubetv2.tv.you.search;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;

import androidx.fragment.app.Fragment;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.helpers.PermissionHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import net.gotev.speech.GoogleVoiceTypingDisabledException;
import net.gotev.speech.Speech;
import net.gotev.speech.SpeechDelegate;
import net.gotev.speech.SpeechRecognitionNotAvailable;

import java.util.List;

/**
 * Voice search through the recognizer picked in the search settings
 * ({@link SearchData#getSpeechRecognizerType()}): the system SpeechRecognizer, the recognizer
 * activity, or the Gotev library.
 */
public class VoiceInput {
    private static final String TAG = VoiceInput.class.getSimpleName();
    private static final int REQUEST_SPEECH = 0x10;

    public interface Callback {
        void onPartialResult(String text);

        void onResult(String text);

        void onListening(boolean listening);
    }

    private final Fragment mFragment;
    private final Callback mCallback;
    private SpeechRecognizer mRecognizer;

    public VoiceInput(Fragment fragment, Callback callback) {
        mFragment = fragment;
        mCallback = callback;
    }

    public void start() {
        Context context = mFragment.getContext();
        int type = SearchData.instance(context).getSpeechRecognizerType();

        if (type == SearchData.SPEECH_RECOGNIZER_INTENT) {
            startActivity();
            return;
        }

        if (!PermissionHelpers.hasMicPermissions(context)) {
            // The system asks; the next press of the button starts listening.
            PermissionHelpers.verifyMicPermissions(context);
            return;
        }

        if (type == SearchData.SPEECH_RECOGNIZER_GOTEV) {
            startGotev(context);
        } else {
            startSystem(context);
        }
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_SPEECH && resultCode == Activity.RESULT_OK && data != null) {
            deliver(data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS), true);
        }
    }

    public void release() {
        if (mRecognizer != null) {
            mRecognizer.destroy();
            mRecognizer = null;
            mCallback.onListening(false);
        }

        if (SearchData.instance(mFragment.getContext()).getSpeechRecognizerType() == SearchData.SPEECH_RECOGNIZER_GOTEV) {
            try {
                Speech.getInstance().stopListening();
            } catch (IllegalArgumentException | NoSuchMethodError e) { // Speech service not registered/Android 4 (no such method)
                Log.e(TAG, "Can't stop Gotev: %s", e.getMessage());
            }
        }
    }

    private void startActivity() {
        try {
            mFragment.startActivityForResult(createIntent(), REQUEST_SPEECH);
        } catch (ActivityNotFoundException e) {
            MessageHelpers.showMessage(mFragment.getContext(), R.string.not_supported_by_device);
        }
    }

    private void startSystem(Context context) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            MessageHelpers.showMessage(context, R.string.not_supported_by_device);
            return;
        }

        release();
        mRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
        mRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                mCallback.onListening(true);
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onError(int error) {
                Log.e(TAG, "Recognizer error: %s", error);
                mCallback.onListening(false);
            }

            @Override
            public void onResults(Bundle results) {
                deliver(results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION), true);
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
                deliver(partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION), false);
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }
        });
        mRecognizer.startListening(createIntent());
    }

    private void startGotev(Context context) {
        try {
            Speech.init(context).startListening(new SpeechDelegate() {
                @Override
                public void onStartOfSpeech() {
                    mCallback.onListening(true);
                }

                @Override
                public void onSpeechRmsChanged(float value) {
                }

                @Override
                public void onSpeechPartialResults(List<String> results) {
                    // Gotev hands the partial result over word by word.
                    mCallback.onPartialResult(TextUtils.join(" ", results).trim());
                }

                @Override
                public void onSpeechResult(String result) {
                    mCallback.onListening(false);
                    mCallback.onResult(result);
                }
            });
        } catch (SpeechRecognitionNotAvailable | GoogleVoiceTypingDisabledException e) {
            MessageHelpers.showMessage(context, R.string.not_supported_by_device);
        }
    }

    private void deliver(List<String> results, boolean isFinal) {
        if (isFinal) {
            mCallback.onListening(false);
        }

        if (results == null || results.isEmpty()) {
            return;
        }

        if (isFinal) {
            mCallback.onResult(results.get(0));
        } else {
            mCallback.onPartialResult(results.get(0));
        }
    }

    private static Intent createIntent() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        return intent;
    }
}
