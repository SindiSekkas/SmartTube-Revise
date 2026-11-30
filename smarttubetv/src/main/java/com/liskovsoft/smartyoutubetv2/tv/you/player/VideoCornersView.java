package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Rounds the corners of the Shorts video, Shorts.dc.html, by painting the screen background over
 * them: the video may play on a SurfaceView, which outline clipping can't round.
 */
public class VideoCornersView extends View {
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mCorners = new Path();
    private final float mRadius;

    public VideoCornersView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mPaint.setColor(ContextCompat.getColor(context, R.color.you_bg));
        mRadius = 16 * context.getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mCorners.reset();
        mCorners.setFillType(Path.FillType.EVEN_ODD);
        mCorners.addRect(0, 0, w, h, Path.Direction.CW);
        mCorners.addRoundRect(new RectF(0, 0, w, h), mRadius, mRadius, Path.Direction.CW);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawPath(mCorners, mPaint);
    }
}
