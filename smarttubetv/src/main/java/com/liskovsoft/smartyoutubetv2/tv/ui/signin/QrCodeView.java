package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.Collections;

/**
 * QR code drawn on the device, so signing in doesn't depend on an image service.
 * Modules are whole pixels and the code is centred in the view; the view's background is the quiet zone.
 */
public class QrCodeView extends View {
    private final Paint mPaint = new Paint();
    private BitMatrix mMatrix;

    public QrCodeView(Context context) {
        this(context, null);
    }

    public QrCodeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mPaint.setColor(ContextCompat.getColor(context, R.color.you_bg));
    }

    public void setText(String text) {
        try {
            mMatrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0,
                    Collections.singletonMap(EncodeHintType.MARGIN, 0));
        } catch (WriterException | IllegalArgumentException e) {
            mMatrix = null;
        }

        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mMatrix == null) {
            return;
        }

        int modules = mMatrix.getWidth();
        int size = Math.min(getWidth(), getHeight()) / modules;
        int left = (getWidth() - size * modules) / 2;
        int top = (getHeight() - size * modules) / 2;

        for (int y = 0; y < modules; y++) {
            for (int x = 0; x < modules; x++) {
                if (mMatrix.get(x, y)) {
                    int l = left + x * size;
                    int t = top + y * size;
                    canvas.drawRect(l, t, l + size, t + size, mPaint);
                }
            }
        }
    }
}
