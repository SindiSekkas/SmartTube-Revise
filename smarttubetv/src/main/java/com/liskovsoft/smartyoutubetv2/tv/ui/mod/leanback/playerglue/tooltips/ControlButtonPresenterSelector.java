/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.you.player.PlayerButtonView;

/**
 * Displays the controls of a {@link PlaybackControlsRow} as the round and pill buttons of
 * Player.dc.html ({@link #getPrimaryPresenter()}, {@link #getSecondaryPresenter()}) or as the
 * labelled action column of Shorts.dc.html ({@link #getColumnPresenter()}).
 *
 * Binds to items of type {@link Action}.
 */
public class ControlButtonPresenterSelector extends PresenterSelector {
    private final ControlButtonPresenter mRowPresenter =
            new ControlButtonPresenter(R.layout.you_player_button);
    private final ControlButtonPresenter mColumnPresenter =
            new ControlButtonPresenter(R.layout.you_player_button_column);
    private final Presenter[] mPresenters = new Presenter[]{mRowPresenter};

    public ControlButtonPresenterSelector(boolean tooltipsEnabled) {
        // The Shorts column has its captions under the buttons already
        mRowPresenter.tooltipsEnabled = tooltipsEnabled;
    }

    /**
     * Returns the presenter for primary controls.
     */
    public Presenter getPrimaryPresenter() {
        return mRowPresenter;
    }

    /**
     * Returns the presenter for secondary controls.
     */
    public Presenter getSecondaryPresenter() {
        return mRowPresenter;
    }

    /**
     * Returns the presenter for the action column of Shorts.
     */
    public Presenter getColumnPresenter() {
        return mColumnPresenter;
    }

    /**
     * Always returns the presenter for primary controls.
     */
    @Override
    public Presenter getPresenter(Object item) {
        return mRowPresenter;
    }

    @Override
    public Presenter[] getPresenters() {
        return mPresenters;
    }

    public static class ControlButtonPresenter extends Presenter {
        private final int mLayoutResourceId;
        private boolean tooltipsEnabled;

        ControlButtonPresenter(int layoutResourceId) {
            mLayoutResourceId = layoutResourceId;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(mLayoutResourceId, parent, false);
            return new ViewHolder(v);
        }

        // Used inside: com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBarPresenter.ViewHolder.bindControlToAction()
        // Restore focus: com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBar.onRequestFocusInDescendants()
        @Override
        public void onBindViewHolder(ViewHolder viewHolder, Object item) {
            Action action = (Action) item;
            PlayerButtonView button = (PlayerButtonView) viewHolder.view;
            button.bind(action);

            // MOD: enable control tooltips
            if (tooltipsEnabled && !TextUtils.isEmpty(action.getLabel1())) {
                TooltipCompatHandler.setTooltipText(button.getFocusableView(), action.getLabel1());
            }
        }

        @Override
        public void onUnbindViewHolder(ViewHolder viewHolder) {
            ((PlayerButtonView) viewHolder.view).unbind();
        }

        @Override
        public void setOnClickListener(ViewHolder viewHolder,
                                       View.OnClickListener listener) {
            ((PlayerButtonView) viewHolder.view).getFocusableView().setOnClickListener(listener);
        }

        public void setOnLongClickListener(ViewHolder viewHolder,
                                       View.OnLongClickListener listener) {
            ((PlayerButtonView) viewHolder.view).getFocusableView().setOnLongClickListener(listener);
        }
    }
}
