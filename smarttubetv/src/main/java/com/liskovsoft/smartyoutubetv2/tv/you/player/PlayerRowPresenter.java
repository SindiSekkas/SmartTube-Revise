package com.liskovsoft.smartyoutubetv2.tv.you.player;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.FocusHighlight;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowHeaderPresenter;
import androidx.leanback.widget.RowPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

/**
 * A row of suggestions under the player, PlayerUpNext.dc.html: a grey title and cards 16 dp apart,
 * aligned with the 56 dp screen margin. Cards draw their own focus, so the row adds no zoom or dimming.
 */
public class PlayerRowPresenter extends ListRowPresenter {
    public PlayerRowPresenter() {
        super(FocusHighlight.ZOOM_FACTOR_NONE, false);
        setShadowEnabled(false);
        setSelectEffectEnabled(false);
        setHeaderPresenter(new RowHeaderPresenter(R.layout.you_player_row_header, false) {
            @Override
            public void onBindViewHolder(Presenter.ViewHolder holder, Object item) {
                super.onBindViewHolder(holder, item);
                // The playing playlist has its position as description and a bigger, white title
                HeaderItem header = item != null ? ((Row) item).getHeaderItem() : null;
                boolean playlist = header != null && !TextUtils.isEmpty(header.getDescription());
                Context context = holder.view.getContext();
                TextView title = holder.view.findViewById(R.id.row_header);
                title.setTypeface(YouFonts.get(context, playlist ? YouFonts.BODY_BOLD : YouFonts.BODY_SEMIBOLD));
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, playlist ? 14 : 12);
                title.setTextColor(ContextCompat.getColor(context, playlist ? R.color.you_text : R.color.you_text_caption));
            }
        });
    }

    @Override
    protected void initializeRowViewHolder(RowPresenter.ViewHolder holder) {
        super.initializeRowViewHolder(holder);

        Context context = holder.view.getContext();
        // The title carries the 56 dp screen margin itself
        ((View) holder.view.getParent()).findViewById(R.id.lb_row_container_header_dock).setPadding(0, 0, 0, 0);
        HorizontalGridView grid = ((ViewHolder) holder).getGridView();
        // Cards are 5 dp wider than their thumbnails on each side to fit the focus ring
        int ring = YouViews.dp(context, 5);
        grid.setPadding(YouViews.dp(context, 56) - ring, 0, YouViews.dp(context, 56) - ring, 0);
        grid.setHorizontalSpacing(YouViews.dp(context, 16) - 2 * ring);
        grid.setClipToPadding(false);
        grid.setClipChildren(false);
    }
}
