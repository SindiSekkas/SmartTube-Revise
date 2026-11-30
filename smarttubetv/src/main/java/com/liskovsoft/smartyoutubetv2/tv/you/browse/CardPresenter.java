package com.liskovsoft.smartyoutubetv2.tv.you.browse;

import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.leanback.widget.Presenter;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Base of the Browse cards. OK opens the item, a long OK or the menu key opens the video menu,
 * and gaining focus is reported to the pane, which tells the presenter and loads the next page.
 */
abstract class CardPresenter extends Presenter {
    interface OnCardFocused {
        void onCardFocused(Video video);
    }

    private final VideoGroupPresenter mPresenter;
    private final OnCardFocused mOnFocused;

    CardPresenter(VideoGroupPresenter presenter, OnCardFocused onFocused) {
        mPresenter = presenter;
        mOnFocused = onFocused;
    }

    protected abstract View createView(ViewGroup parent);

    protected abstract void bind(View view, Video video);

    protected abstract void unbind(View view);

    @Override
    public final ViewHolder onCreateViewHolder(ViewGroup parent) {
        CardHolder holder = new CardHolder(createView(parent));
        View view = holder.view;

        // Keep the focus scale the card view installs for itself.
        View.OnFocusChangeListener scale = view.getOnFocusChangeListener();
        view.setOnFocusChangeListener((v, hasFocus) -> {
            if (scale != null) {
                scale.onFocusChange(v, hasFocus);
            }
            if (hasFocus && holder.video != null) {
                mOnFocused.onCardFocused(holder.video);
            }
        });
        view.setOnClickListener(v -> {
            if (holder.video != null) {
                mPresenter.onVideoItemClicked(holder.video);
            }
        });
        view.setOnLongClickListener(v -> {
            if (holder.video == null || GeneralData.instance(v.getContext()).isOkButtonLongPressDisabled()) {
                return false; // a plain click then
            }
            mPresenter.onVideoItemLongClicked(holder.video);
            return true;
        });
        view.setOnKeyListener((v, keyCode, event) -> {
            if (holder.video != null && KeyHelpers.isMenuKey(keyCode) && event.getAction() == KeyEvent.ACTION_DOWN) {
                mPresenter.onVideoItemLongClicked(holder.video);
            }
            return false;
        });

        return holder;
    }

    @Override
    public final void onBindViewHolder(ViewHolder viewHolder, Object item) {
        CardHolder holder = (CardHolder) viewHolder;
        holder.video = (Video) item;
        bind(holder.view, holder.video);
    }

    @Override
    public final void onUnbindViewHolder(ViewHolder viewHolder) {
        ((CardHolder) viewHolder).video = null;
        unbind(viewHolder.view);
    }

    /** Loads a card picture the way {@link com.liskovsoft.smartyoutubetv2.tv.you.widget.VideoCardView} does. */
    static void loadImage(ImageView view, String url, boolean circle) {
        if (TextUtils.isEmpty(url)) {
            clearImage(view);
            return;
        }

        RequestBuilder<Drawable> request = Glide.with(view.getContext().getApplicationContext())
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .transition(DrawableTransitionOptions.withCrossFade(view.getResources().getInteger(R.integer.you_anim_focus)));

        (circle ? request.apply(RequestOptions.circleCropTransform()) : request).into(view);
    }

    /** Releases the picture so a recycled card never shows the previous item. */
    static void clearImage(ImageView view) {
        Glide.with(view.getContext().getApplicationContext()).clear(view);
        view.setImageDrawable(null);
    }

    private static final class CardHolder extends ViewHolder {
        Video video;

        CardHolder(View view) {
            super(view);
        }
    }
}
