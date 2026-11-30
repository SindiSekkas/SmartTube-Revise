package com.liskovsoft.smartyoutubetv2.tv.you.channel;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouDrawables;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;

/**
 * Round channel avatar (Channel.dc.html, Search.dc.html): the channel picture when there is one,
 * otherwise the initials on the channel's tint. The initials are a third of the circle high.
 */
public class AvatarView extends FrameLayout {
    private final YouText mInitials;
    private final ImageView mImage;

    public AvatarView(Context context) {
        this(context, null);
    }

    public AvatarView(Context context, AttributeSet attrs) {
        super(context, attrs);

        mInitials = new YouText(context);
        mInitials.setFace(YouFonts.DISPLAY_MEDIUM);
        mInitials.setGravity(Gravity.CENTER);
        addView(mInitials, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        mImage = new ImageView(context);
        mImage.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(mImage, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    public void bind(CharSequence name, String imageUrl) {
        int[] tint = YouDrawables.tintFor(getContext(), name);
        mInitials.setBackground(YouDrawables.oval(tint[0]));
        mInitials.setTextColor(tint[1]);
        mInitials.setText(initials(name));

        Glide.with(getContext().getApplicationContext()).clear(mImage);

        if (TextUtils.isEmpty(imageUrl)) {
            mImage.setImageDrawable(null);
            return;
        }

        Glide.with(getContext().getApplicationContext())
                .load(imageUrl)
                .apply(RequestOptions.circleCropTransform())
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .transition(DrawableTransitionOptions.withCrossFade(150))
                .into(mImage);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mInitials.setTextSize(TypedValue.COMPLEX_UNIT_PX, h / 3f);
    }

    /** "Техно Гараж" → "ТГ", "Veritasium" → "V". */
    private static String initials(CharSequence name) {
        if (TextUtils.isEmpty(name)) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        for (String word : name.toString().trim().split("\\s+")) {
            if (!word.isEmpty() && Character.isLetterOrDigit(word.codePointAt(0))) {
                result.appendCodePoint(word.codePointAt(0));
            }
            if (result.length() >= 2) {
                break;
            }
        }

        return result.toString().toUpperCase();
    }
}
