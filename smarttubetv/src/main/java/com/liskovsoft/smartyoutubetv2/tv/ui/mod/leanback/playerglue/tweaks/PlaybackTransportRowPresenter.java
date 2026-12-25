/*
 * Copyright (C) 2017 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.ColorInt;
import androidx.core.content.ContextCompat;
import androidx.leanback.R;
import androidx.leanback.widget.AbstractDetailsDescriptionPresenter;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.OnActionClickedListener;
import androidx.leanback.widget.PlaybackControlsRow;
import androidx.leanback.widget.PlaybackRowPresenter;
import androidx.leanback.widget.PlaybackSeekDataProvider;
import androidx.leanback.widget.PlaybackSeekUi;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowPresenter;

import com.liskovsoft.sharedutils.helpers.DateHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.SeekBar;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips.ControlButtonPresenterSelector;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBarPresenter.OnControlClickedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBarPresenter.OnControlLongClickedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.ControlBarPresenter.OnControlSelectedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.seekpreview.ThumbsBar;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.widget.OnActionLongClickedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView;
import com.liskovsoft.smartyoutubetv2.tv.you.player.ShortsOverlay;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouFonts;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouText;
import com.liskovsoft.smartyoutubetv2.tv.you.widget.YouViews;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.List;

/**
 * A PlaybackTransportRowPresenter renders a {@link PlaybackControlsRow} to display a
 * series of playback control buttons. Typically this row will be the first row in a fragment
 * such as the {@link androidx.leanback.app.PlaybackSupportFragment}.
 *
 * <p>The detailed description is rendered using a {@link Presenter} passed in
 * {@link #setDescriptionPresenter(Presenter)}.  This can be an instance of
 * {@link AbstractDetailsDescriptionPresenter}.  The application can access the
 * detailed description ViewHolder from {@link ViewHolder#getDescriptionViewHolder()}.
 * </p>
 */
public class PlaybackTransportRowPresenter extends PlaybackRowPresenter {
    /** A live stream played closer to its edge than this is shown as live, not as behind. */
    public static final long LIVE_EDGE_MS = 20_000;
    /** ...and further than the edge plus this is shown as behind, see onSetCurrentPositionLabel(). */
    private static final long LIVE_EDGE_HYSTERESIS_MS = 10_000;
    private static final String MINUS = "\u2212";

    static class BoundData extends ControlBarPresenter.BoundData {
        ViewHolder mRowViewHolder;
    }

    public interface TopEdgeFocusListener {
        void onTopEdgeFocused();
    }

    /**
     * A ViewHolder for the PlaybackControlsRow supporting seek UI.
     */
    public class ViewHolder extends PlaybackRowPresenter.ViewHolder implements PlaybackSeekUi {
        private static final long SPEED_INCREASE_PERIOD_MS = 1000;
        private static final double SPEED_INCREASE_FACTOR = 1.5;
        private static final int CONTROLS_MODE_FULL = 0;
        private static final int CONTROLS_MODE_COMPACT = 1;
        final Presenter.ViewHolder mDescriptionViewHolder;
        final ViewGroup mDescriptionDock;
        final ViewGroup mControlsDock;
        final ViewGroup mSecondaryControlsDock;
        final TextView mTotalTime;
        final TextView mSeparateTime;
        final TextView mCurrentTime;
        final TextView mEndingTime;
        final DateTimeView mDateTime;
        final ViewGroup mTopEdge;
        final SeekBar mProgressBar;
        final ThumbsBar mThumbsBar;
        final TextView mThumbsBarTitle;
        final ViewGroup mThumbsBarWrapper;
        final View mPreview;
        final TextView mPreviewTime;
        final View mTopBlock;
        final View mBottomBlock;
        final ShortsOverlay mShorts;
        final String mEndingTimeFormat;
        final String mBehindLiveFormat;
        boolean mIsLive;
        /** Live stream noticeably behind its edge: the "behind by" label and "Go live" show. */
        boolean mIsBehindLive;
        boolean mIsShorts;
        boolean mHasSidePanel;
        long mTotalTimeInMs = Long.MIN_VALUE;
        long mCurrentTimeInMs = Long.MIN_VALUE;
        long mRemainingTimeInMs = Long.MIN_VALUE;
        long mSecondaryProgressInMs;
        final StringBuilder mTempBuilder = new StringBuilder();
        ControlBarPresenter.ViewHolder mControlsVh;
        ControlBarPresenter.ViewHolder mSecondaryControlsVh;
        ControlBarPresenter.ViewHolder mShortsSubscribeVh;
        ControlBarPresenter.ViewHolder mShortsColumnVh;
        BoundData mControlsBoundData = new BoundData();
        BoundData mSecondaryBoundData = new BoundData();
        BoundData mShortsSubscribeData = new BoundData();
        BoundData mShortsColumnData = new BoundData();
        Presenter.ViewHolder mSelectedViewHolder;
        Object mSelectedItem;
        PlaybackControlsRow.PlayPauseAction mPlayPauseAction;
        int mThumbHeroIndex = -1;

        Client mSeekClient;
        boolean mInSeek;
        boolean mIsPlaying = true;
        PlaybackSeekDataProvider mSeekDataProvider;
        long[] mPositions;
        int mPositionsLength;
        long mSeekIncrementMs = -1;
        long mSeekStartTimeMs;
        final PlayerData mPlayerData;

        // MOD: update quality info
        private WeakReference<TopEdgeFocusListener> mTopEdgeFocusListener = null;

        final PlaybackControlsRow.OnPlaybackProgressCallback mListener =
                new PlaybackControlsRow.OnPlaybackProgressCallback() {
            @Override
            public void onCurrentPositionChanged(PlaybackControlsRow row, long ms) {
                setCurrentPosition(ms);
                setEndingTime(ms);
                updateTotalTime();
            }

            @Override
            public void onDurationChanged(PlaybackControlsRow row, long ms) {
                setTotalTime(ms);
            }

            @Override
            public void onBufferedPositionChanged(PlaybackControlsRow row, long ms) {
                setBufferedPosition(ms);
            }
        };

        void updateProgressInSeek(boolean forward) {
            long newPos;
            long pos = mCurrentTimeInMs;
            if (mPositionsLength > 0) {
                int index = Arrays.binarySearch(mPositions, 0, mPositionsLength, pos);
                int thumbHeroIndex;
                if (forward) {
                    if (index >= 0) {
                        // found it, seek to neighbour key position at higher side
                        if (index < mPositionsLength - 1) {
                            newPos = mPositions[index + 1];
                            thumbHeroIndex = index + 1;
                        } else {
                            newPos = mTotalTimeInMs;
                            thumbHeroIndex = index;
                        }
                    } else {
                        // not found, seek to neighbour key position at higher side.
                        int insertIndex = -1 - index;
                        if (insertIndex <= mPositionsLength - 1) {
                            newPos = mPositions[insertIndex];
                            thumbHeroIndex = insertIndex;
                        } else {
                            newPos = mTotalTimeInMs;
                            thumbHeroIndex = insertIndex > 0 ? insertIndex - 1 : 0;
                        }
                    }
                } else {
                    if (index >= 0) {
                        // found it, seek to neighbour key position at lower side.
                        if (index > 0) {
                            newPos = mPositions[index - 1];
                            thumbHeroIndex = index - 1;
                        } else {
                            newPos = 0;
                            thumbHeroIndex = 0;
                        }
                    } else {
                        // not found, seek to neighbour key position at lower side.
                        int insertIndex = -1 - index;

                        // MOD: Fix no seek backwards bug: keyframe is close to current position
                        if (insertIndex > 0) {
                            newPos = mPositions[insertIndex - 1];
                            if (Math.abs(mCurrentTimeInMs - newPos) < 3_000) {
                                insertIndex--;
                            }
                        }

                        if (insertIndex > 0) {
                            newPos = mPositions[insertIndex - 1];
                            thumbHeroIndex = insertIndex - 1;
                        } else {
                            newPos = 0;
                            thumbHeroIndex = 0;
                        }
                    }
                }
                updateThumbsInSeek(thumbHeroIndex, forward);
            } else {
                long interval = calculateSeekIncrement();
                newPos = pos + (forward ? interval : -interval);
                if (newPos > mTotalTimeInMs) {
                    newPos = mTotalTimeInMs;
                } else if (newPos < 0) {
                    newPos = 0;
                }
            }
            double ratio = (double) newPos / mTotalTimeInMs;     // Range: [0, 1]
            mProgressBar.setProgress((int) (ratio * Integer.MAX_VALUE)); // Could safely cast to int
            updatePreview(newPos);
            mSeekClient.onSeekPositionChanged(newPos);
        }

        /**
         * MOD: implement fast seeking for videos with storyboard (indexed thumbnails)
         */
        void updateProgressInSeekMod(boolean forward) {
            long newPos;
            long pos = mCurrentTimeInMs;

            // Use common seeking calculations for all cases
            long interval = calculateSeekIncrement();
            newPos = pos + (forward ? interval : -interval);
            if (newPos > mTotalTimeInMs) {
                newPos = mTotalTimeInMs;
            } else if (newPos < 0) {
                newPos = 0;
            }

            if (mPositionsLength > 0) {
                int thumbHeroIndex;
                int newPosIndex = Arrays.binarySearch(mPositions, 0, mPositionsLength, newPos);

                if (forward) {
                    if (newPosIndex >= 0) {
                        // found it, seek to neighbour key position at higher side
                        thumbHeroIndex = newPosIndex;
                    } else {
                        // not found, seek to neighbour key position at higher side.
                        int insertIndex = -newPosIndex;
                        if (insertIndex <= mPositionsLength - 1) {
                            thumbHeroIndex = insertIndex;
                        } else {
                            thumbHeroIndex = insertIndex > 0 ? insertIndex - 1 : 0;
                        }
                    }
                } else {
                    if (newPosIndex >= 0) {
                        // found it, seek to neighbour key position at lower side.
                        if (newPosIndex > 0) {
                            thumbHeroIndex = newPosIndex;
                        } else {
                            thumbHeroIndex = 0;
                        }
                    } else {
                        // not found, seek to neighbour key position at lower side.
                        int insertIndex = -newPosIndex;
                        if (insertIndex > 0) {
                            thumbHeroIndex = insertIndex - 1;
                        } else {
                            thumbHeroIndex = 0;
                        }
                    }
                }
                updateThumbsInSeek(forward ? thumbHeroIndex - 1 : thumbHeroIndex, forward);
            }

            double ratio = (double) newPos / mTotalTimeInMs;     // Range: [0, 1]
            mProgressBar.setProgress((int) (ratio * Integer.MAX_VALUE)); // Could safely cast to int
            updatePreview(newPos);
            mSeekClient.onSeekPositionChanged(newPos);
        }

        void resetSeekIncrement() {
            mSeekIncrementMs = -1;
        }

        /**
         * Implement non-linear seek speed<br/>
         * By increasing seek speed by 1.5 every 1 second.
         */
        long calculateSeekIncrement() {
            if (mSeekIncrementMs == -1) {
                mSeekStartTimeMs = System.currentTimeMillis();
                mSeekIncrementMs = mPlayerData.getSeekIncrementMs();
            } else {
                // increase seek speed by 1.5 every 1 second
                long timePassed = System.currentTimeMillis() - mSeekStartTimeMs;
                long timeFactor = timePassed / SPEED_INCREASE_PERIOD_MS;
                if (timeFactor == 1) {
                    mSeekStartTimeMs = System.currentTimeMillis();
                    mSeekIncrementMs *= SPEED_INCREASE_FACTOR;
                }
            }

            return mSeekIncrementMs;
        }

        void updateThumbsInSeek(int thumbHeroIndex, boolean forward) {
            if (mThumbHeroIndex == thumbHeroIndex) {
                return;
            }

            final int totalNum = mThumbsBar.getChildCount();
            if (totalNum < 0 || (totalNum & 1) == 0) {
                throw new RuntimeException();
            }
            final int heroChildIndex = totalNum / 2;
            final int start = Math.max(thumbHeroIndex - (totalNum / 2), 0);
            final int end = Math.min(thumbHeroIndex + (totalNum / 2), mPositionsLength - 1);
            final int newRequestStart;
            final int newRequestEnd;

            if (mThumbHeroIndex < 0) {
                // first time
                newRequestStart = start;
                newRequestEnd = end;
            } else {
                forward = thumbHeroIndex > mThumbHeroIndex;
                final int oldStart = Math.max(mThumbHeroIndex - (totalNum / 2), 0);
                final int oldEnd = Math.min(mThumbHeroIndex + (totalNum / 2),
                        mPositionsLength - 1);
                if (forward) {
                    newRequestStart = Math.max(oldEnd + 1, start);
                    newRequestEnd = end;
                    // overlapping area directly assign bitmap from previous result
                    for (int i = start; i <= newRequestStart - 1; i++) {
                        mThumbsBar.setThumbBitmap(heroChildIndex + (i - thumbHeroIndex),
                                mThumbsBar.getThumbBitmap(heroChildIndex + (i - mThumbHeroIndex)));
                    }
                } else {
                    newRequestEnd = Math.min(oldStart - 1, end);
                    newRequestStart = start;
                    // overlapping area directly assign bitmap from previous result in backward
                    for (int i = end; i >= newRequestEnd + 1; i--) {
                        mThumbsBar.setThumbBitmap(heroChildIndex + (i - thumbHeroIndex),
                                mThumbsBar.getThumbBitmap(heroChildIndex + (i - mThumbHeroIndex)));
                    }
                }
            }
            // processing new requests with mThumbHeroIndex updated
            mThumbHeroIndex = thumbHeroIndex;
            if (forward) {
                for (int i = newRequestStart; i <= newRequestEnd; i++) {
                    mSeekDataProvider.getThumbnail(i, mThumbResult);
                }
            } else {
                for (int i = newRequestEnd; i >= newRequestStart; i--) {
                    mSeekDataProvider.getThumbnail(i, mThumbResult);
                }
            }
            // set thumb bitmaps outside (start , end) to null
            for (int childIndex = 0; childIndex < heroChildIndex - mThumbHeroIndex + start;
                    childIndex++) {
                mThumbsBar.setThumbBitmap(childIndex, null);
            }
            for (int childIndex = heroChildIndex + end - mThumbHeroIndex + 1;
                    childIndex < totalNum; childIndex++) {
                mThumbsBar.setThumbBitmap(childIndex, null);
            }
        }

        PlaybackSeekDataProvider.ResultCallback mThumbResult =
                new PlaybackSeekDataProvider.ResultCallback() {
                    @Override
                    public void onThumbnailLoaded(Bitmap bitmap, int index) {
                        int childIndex = mThumbsBar.getChildCount() == 1 ? // single frame carousel check
                                0 : index - (mThumbHeroIndex - mThumbsBar.getChildCount() / 2);
                        if (childIndex < 0 || childIndex >= mThumbsBar.getChildCount()) {
                            return;
                        }
                        mThumbsBar.setThumbBitmap(childIndex, bitmap);
                    }
        };

        boolean onForward() {
            return onForward(true);
        }

        boolean onBackward() {
            return onForward(false);
        }

        boolean onForward(boolean forward) {
            if (!startSeek()) {
                return false;
            }

            // The design has a single preview card; the carousel modes only keep their seek steps
            mThumbsBar.setNumberOfThumbs(1);
            if (mPlayerData.getSeekPreviewMode() == PlayerData.SEEK_PREVIEW_CAROUSEL_SLOW) {
                updateProgressInSeek(forward);
            } else {
                updateProgressInSeekMod(forward);
            }

            mThumbsBar.setThumbsRotation(mPlayerData.getRotationAngle());

            return true;
        }

        /**
         * Constructor of ViewHolder of PlaybackTransportRowPresenter
         * @param rootView Root view of the ViewHolder.
         * @param descriptionPresenter The presenter that will be used to create description
         *                             ViewHolder. The description view will be added into tree.
         */
        public ViewHolder(View rootView, Presenter descriptionPresenter) {
            super(rootView);
            mPlayerData = PlayerData.instance(rootView.getContext());
            Context context = rootView.getContext();
            mDescriptionDock = (ViewGroup) rootView.findViewById(R.id.description_dock);
            mCurrentTime = (TextView) rootView.findViewById(R.id.current_time);
            mSeparateTime = (TextView) rootView.findViewById(R.id.separate_time);
            mTotalTime = (TextView) rootView.findViewById(R.id.total_time);
            mDateTime = (DateTimeView) rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.date_time);
            mDateTime.showDate(false);
            mDateTime.onTickle(); // replaces the date and time it has shown since it was created
            mDateTime.setTypeface(YouFonts.get(context, YouFonts.DISPLAY));
            mEndingTime = (TextView) rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.ending_time);
            mEndingTimeFormat = context.getString(com.liskovsoft.smartyoutubetv2.tv.R.string.player_ending_time);
            mBehindLiveFormat = context.getString(com.liskovsoft.smartyoutubetv2.tv.R.string.you_player_behind_live);
            mTopBlock = rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.you_player_top);
            mBottomBlock = rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.you_player_bottom);
            mShorts = new ShortsOverlay(rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.you_player_shorts));
            mTopEdge = (ViewGroup) rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.top_edge);
            mTopEdge.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    mTopEdge.clearFocus();
                    hideControls();
                }
            });
            mProgressBar = (SeekBar) rootView.findViewById(R.id.playback_progress);
            mProgressBar.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    onProgressBarClicked(ViewHolder.this);
                }
            });
            mProgressBar.setOnKeyListener(new View.OnKeyListener() {

                @Override
                public boolean onKey(View view, int keyCode, KeyEvent keyEvent) {
                    // when in seek only allow this keys
                    switch (keyCode) {
                        case KeyEvent.KEYCODE_DPAD_UP:
                        case KeyEvent.KEYCODE_DPAD_DOWN:
                            if (!mInSeek) {
                                setControlsMode(CONTROLS_MODE_FULL);
                            }

                            // eat DPAD UP/DOWN in seek mode
                            return mInSeek;
                        case KeyEvent.KEYCODE_DPAD_LEFT:
                        case KeyEvent.KEYCODE_MINUS:
                        case KeyEvent.KEYCODE_MEDIA_REWIND:
                            if (keyEvent.getAction() == KeyEvent.ACTION_DOWN) {
                                setControlsMode(CONTROLS_MODE_COMPACT);
                                onBackward();
                            } else {
                                // MOD: resume immediately after seeking

                                if ((mPlayerData.isSeekConfirmPauseEnabled() || mPlayerData.isSeekConfirmPlayEnabled()) && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                                    return true;
                                }

                                stopSeek(false);
                            }
                            return true;
                        case KeyEvent.KEYCODE_DPAD_RIGHT:
                        case KeyEvent.KEYCODE_PLUS:
                        case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                            if (keyEvent.getAction() == KeyEvent.ACTION_DOWN) {
                                setControlsMode(CONTROLS_MODE_COMPACT);
                                onForward();
                            } else {
                                // MOD: resume immediately after seeking

                                if ((mPlayerData.isSeekConfirmPauseEnabled() || mPlayerData.isSeekConfirmPlayEnabled()) && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                                    return true;
                                }

                                stopSeek(false);
                            }
                            return true;
                        //case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE: // MOD: act as OK? (handled somewhere else, inside player glue)
                        case KeyEvent.KEYCODE_DPAD_CENTER:
                        case KeyEvent.KEYCODE_ENTER:
                            if (!mInSeek) {
                                return false; // use pause toggle handler
                            }
                            if (keyEvent.getAction() == KeyEvent.ACTION_DOWN) {
                                stopSeek(false);
                                hideControls(); // MOD: the position is confirmed, back to the video
                            }
                            // Fix: is video is paused previously then you should click OK twice to play
                            return mIsPlaying; // use pause toggle handler only if playback is paused
                        case KeyEvent.KEYCODE_BACK:
                        case KeyEvent.KEYCODE_ESCAPE:
                            if (!mInSeek) {
                                return false;
                            }
                            if (keyEvent.getAction() == KeyEvent.ACTION_UP) {
                                // SeekBar does not support cancel in accessibility mode, so always
                                // "confirm" if accessibility is on.
                                stopSeek(Build.VERSION.SDK_INT >= 21
                                        ? !mProgressBar.isAccessibilityFocused() : true);
                            }
                            return true;
                    }
                    return false;
                }
            });
            mProgressBar.setAccessibilitySeekListener(new SeekBar.AccessibilitySeekListener() {
                @Override
                public boolean onAccessibilitySeekForward() {
                    return onForward();
                }

                @Override
                public boolean onAccessibilitySeekBackward() {
                    return onBackward();
                }

                @Override
                public boolean onAccessibilitySeekProgress(int progress) {
                    mSeekClient.onSeekPositionChanged((long)((double) (progress) / Integer.MAX_VALUE * mTotalTimeInMs));
                    mSeekClient.onSeekFinished(false);
                    return true;
                }
            });
            mProgressBar.setMax(Integer.MAX_VALUE); //current progress will be a fraction of this
            mControlsDock = (ViewGroup) rootView.findViewById(R.id.controls_dock);
            mSecondaryControlsDock =
                    (ViewGroup) rootView.findViewById(R.id.secondary_controls_dock);
            mDescriptionViewHolder = descriptionPresenter == null ? null :
                    descriptionPresenter.onCreateViewHolder(mDescriptionDock);
            if (mDescriptionViewHolder != null) {
                mDescriptionDock.addView(mDescriptionViewHolder.view);
            }
            mThumbsBar = (ThumbsBar) rootView.findViewById(R.id.thumbs_row);
            mThumbsBar.setHeroThumbSize(YouViews.dp(context, 176), YouViews.dp(context, 99));
            YouViews.clipRound(mThumbsBar, YouViews.dp(context, 7));
            mThumbsBarTitle = (TextView) rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.thumbs_row_title);
            mThumbsBarWrapper = (ViewGroup) rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.thumbs_row_wrapper);
            mPreview = rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.you_player_preview);
            mPreviewTime = (TextView) rootView.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.you_player_preview_time);
        }

        /**
         * @return The ViewHolder for description.
         */
        public final Presenter.ViewHolder getDescriptionViewHolder() {
            return mDescriptionViewHolder;
        }

        @Override
        public void setPlaybackSeekUiClient(Client client) {
            mSeekClient = client;
        }

        boolean startSeek() {
            if (mInSeek) {
                return true;
            }
            if (mSeekClient == null || !mSeekClient.isSeekEnabled()
                    || mTotalTimeInMs <= 0) {
                return false;
            }
            mInSeek = true;
            mSeekClient.onSeekStarted();
            mSeekDataProvider = mSeekClient.getPlaybackSeekDataProvider();
            mPositions = mSeekDataProvider != null ? mSeekDataProvider.getSeekPositions() : null;
            if (mPositions != null) {
                int pos = Arrays.binarySearch(mPositions, mTotalTimeInMs);
                if (pos >= 0) {
                    mPositionsLength = pos + 1;
                } else {
                    mPositionsLength = -1 - pos;
                }
            } else {
                mPositionsLength = 0;

                // MOD: Clear thumb bar if there's no seek previews
                mThumbsBar.clearThumbBitmaps();
            }
            // Without a storyboard the preview card shows only the chapter and the time
            mThumbsBar.setVisibility(mPositions != null ? View.VISIBLE : View.GONE);

            return true;
        }

        void stopSeek(boolean cancelled) {
            if (!mInSeek) {
                return;
            }
            mInSeek = false;
            mSeekClient.onSeekFinished(cancelled);
            if (mSeekDataProvider != null) {
                mSeekDataProvider.reset();
            }
            mThumbHeroIndex = -1;
            // MOD: always show storyboard
            //mThumbsBar.clearThumbBitmaps();
            mSeekDataProvider = null;
            mPositions = null;
            mPositionsLength = 0;
            resetSeekIncrement();
        }

        // MOD: seek ui tweaks. The controls stay on screen while seeking, only the preview card appears.
        void setControlsMode(int mode) {
            switch (mode) {
                case CONTROLS_MODE_FULL:
                    // Don't set to GONE or carousel will crash (can't properly calculate length)
                    mThumbsBarWrapper.setVisibility(View.INVISIBLE);
                    // MOD: fix old preview image on seek start
                    mThumbsBar.clearThumbBitmaps();
                    break;
                case CONTROLS_MODE_COMPACT:
                    mThumbsBarWrapper.setVisibility(View.VISIBLE);
                    break;
            }
        }

        /** Moves the preview card over the thumb and shows the time the thumb points at. */
        void updatePreview(long positionMs) {
            formatTime(positionMs, mTempBuilder);
            mPreviewTime.setText(mTempBuilder.toString());

            int maxX = mThumbsBarWrapper.getWidth() - mPreview.getWidth();
            float x = mProgressBar.getThumbX() - mPreview.getWidth() / 2f;
            mPreview.setTranslationX(Math.max(0, Math.min(x, maxX)));
        }

        void dispatchItemSelection() {
            if (!isSelected()) {
                return;
            }
            if (mSelectedViewHolder == null) {
                if (getOnItemViewSelectedListener() != null) {
                    getOnItemViewSelectedListener().onItemSelected(null, null,
                            ViewHolder.this, getRow());
                }
            } else {
                if (getOnItemViewSelectedListener() != null) {
                    getOnItemViewSelectedListener().onItemSelected(mSelectedViewHolder,
                            mSelectedItem, ViewHolder.this, getRow());
                }
            }
        };

        Presenter getColumnPresenter() {
            ObjectAdapter adapter = ((PlaybackControlsRow) getRow()).getSecondaryActionsAdapter();
            return ((ControlButtonPresenterSelector) adapter.getPresenterSelector()).getColumnPresenter();
        }

        Presenter getPresenter(boolean primary) {
            ObjectAdapter adapter = primary
                    ? ((PlaybackControlsRow) getRow()).getPrimaryActionsAdapter()
                    : ((PlaybackControlsRow) getRow()).getSecondaryActionsAdapter();
            if (adapter == null) {
                return null;
            }
            if (adapter.getPresenterSelector() instanceof ControlButtonPresenterSelector) {
                ControlButtonPresenterSelector selector =
                        (ControlButtonPresenterSelector) adapter.getPresenterSelector();
                return selector.getSecondaryPresenter();
            }
            return adapter.getPresenter(adapter.size() > 0 ? adapter.get(0) : null);
        }

        /**
         * Returns the TextView that showing total time label. This method might be used in
         * {@link #onSetDurationLabel}.
         * @return The TextView that showing total time label.
         */
        public final TextView getDurationView() {
            return mTotalTime;
        }

        /**
         * Called to update total time label. Default implementation updates the TextView
         * {@link #getDurationView()}. Subclass might override.
         * @param totalTimeMs Total duration of the media in milliseconds.
         */
        protected void onSetDurationLabel(long totalTimeMs) {
            formatTime(totalTimeMs, mTempBuilder);
            if (mIsLive) {
                // Live.dc.html: the stream length is on the right
                setText(mEndingTime, mTempBuilder);
            } else {
                setText(mTotalTime, mTempBuilder);
            }
        }

        void setTotalTime(long totalTimeMs) {
            if (mTotalTimeInMs != totalTimeMs) {
                mTotalTimeInMs = totalTimeMs;
                onSetDurationLabel(totalTimeMs);
            }
        }

        /**
         * Returns the TextView that showing current position label. This method might be used in
         * {@link #onSetCurrentPositionLabel}.
         * @return The TextView that showing current position label.
         */
        public final TextView getCurrentPositionView() {
            return mCurrentTime;
        }

        /**
         * Called to update current time label. Default implementation updates the TextView
         * {@link #getCurrentPositionView}. Subclass might override.
         * @param currentTimeMs Current playback position in milliseconds.
         */
        protected void onSetCurrentPositionLabel(long currentTimeMs) {
            if (mIsLive) {
                // Live.dc.html: "behind by 2:14" while not at the live edge. The lag jitters by a
                // segment ("Go live" leaves the stream 15 s behind), so it takes 10 s more to turn
                // "behind" on than to turn it off, or the label and "Go live" blink.
                long behindMs = mTotalTimeInMs - currentTimeMs;
                mIsBehindLive = behindMs > (mIsBehindLive ? LIVE_EDGE_MS : LIVE_EDGE_MS + LIVE_EDGE_HYSTERESIS_MS);
                formatTime(behindMs, mTempBuilder);
                setText(mCurrentTime, mIsBehindLive ? String.format(mBehindLiveFormat, mTempBuilder) : "");
            } else {
                formatTime(currentTimeMs, mTempBuilder);
                setText(mCurrentTime, mTempBuilder);
            }

            if (mIsShorts && mTotalTimeInMs > 0) {
                mShorts.setProgress((float) currentTimeMs / mTotalTimeInMs);
            }
        }

        void setCurrentPosition(long currentTimeMs) {
            if (currentTimeMs != mCurrentTimeInMs) {
                mCurrentTimeInMs = currentTimeMs;
                onSetCurrentPositionLabel(currentTimeMs);
            }
            if (!mInSeek) {
                int progressRatio = 0;
                if (mTotalTimeInMs > 0) {
                    // Use ratio to represent current progress
                    double ratio = (double) mCurrentTimeInMs / mTotalTimeInMs;     // Range: [0, 1]
                    progressRatio = (int) (ratio * Integer.MAX_VALUE);  // Could safely cast to int
                }
                mProgressBar.setProgress((int) progressRatio);
            }
        }

        void setBufferedPosition(long progressMs) {
            mSecondaryProgressInMs = progressMs;
            // Solve the progress bar by using ratio
            double ratio = (double) progressMs / mTotalTimeInMs;           // Range: [0, 1]
            double progressRatio = ratio * Integer.MAX_VALUE;   // Could safely cast to int
            mProgressBar.setSecondaryProgress((int) progressRatio);
        }

        void setEndingTime(long currentTimeMs) {
            long remainingTimeMs = mTotalTimeInMs - currentTimeMs;

            if (mRemainingTimeInMs != remainingTimeMs) {
                mRemainingTimeInMs = remainingTimeMs;
                onSetEndingTimeLabel(remainingTimeMs);
            }
        }

        protected void onSetEndingTimeLabel(long remainingTimeMs) {
            if (mIsLive) {
                return;
            }

            remainingTimeMs = applySpeedCorrection(remainingTimeMs);

            if (mPlayerData.isRemainingTimeEnabled()) {
                formatTime(remainingTimeMs, mTempBuilder);
                setText(mEndingTime, MINUS + mTempBuilder);
                mEndingTime.setVisibility(View.VISIBLE);
            } else if (mPlayerData.isEndingTimeEnabled()) {
                setText(mEndingTime, String.format(mEndingTimeFormat,
                        DateHelper.toShortTime(System.currentTimeMillis() + remainingTimeMs)));
                mEndingTime.setVisibility(View.VISIBLE);
            } else {
                mEndingTime.setVisibility(View.GONE);
            }
        }

        /** Live.dc.html: no "current / total", the lag behind the live edge on the left instead. */
        void setLive(boolean live) {
            if (mIsLive == live) {
                return;
            }
            mIsLive = live;
            Context context = view.getContext();
            mCurrentTime.setTextColor(ContextCompat.getColor(context,
                    live ? com.liskovsoft.smartyoutubetv2.tv.R.color.you_text_secondary : com.liskovsoft.smartyoutubetv2.tv.R.color.you_text));
            ((YouText) mCurrentTime).setFace(live ? YouFonts.MONO : YouFonts.MONO_MEDIUM);
            mSeparateTime.setVisibility(live ? View.GONE : View.VISIBLE);
            mTotalTime.setVisibility(live ? View.GONE : View.VISIBLE);
            mEndingTime.setVisibility(View.VISIBLE);
            // Live.dc.html has no "Up next" hint and sits 24 dp above the bottom edge instead of 20
            view.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.you_player_down_hint).setVisibility(live ? View.GONE : View.VISIBLE);
            mBottomBlock.setPadding(mBottomBlock.getPaddingLeft(), 0, mBottomBlock.getPaddingRight(), YouViews.dp(context, live ? 24 : 20));
            onSetDurationLabel(mTotalTimeInMs);
            onSetCurrentPositionLabel(mCurrentTimeInMs);
            setEndingTime(mCurrentTimeInMs);
        }

        /** Switches between the regular overlay and the Shorts layout. */
        void setShorts(boolean shorts, boolean controlsShown) {
            // Focus in the block that hides would fall to the first focusable left (the progress bar,
            // or the top edge that hides the overlay): it moves to the block that shows, before the old one hides
            boolean moveFocus = shorts != mIsShorts && view.hasFocus();
            mIsShorts = shorts;
            mDescriptionDock.setVisibility(shorts ? View.INVISIBLE : View.VISIBLE);
            if (shorts) {
                mShorts.setVisible(true);
                if (moveFocus) {
                    mShortsColumnVh.view.requestFocus();
                }
                mBottomBlock.setVisibility(View.GONE);
            } else {
                mBottomBlock.setVisibility(View.VISIBLE);
                if (moveFocus) {
                    // Hidden controls keep the focus on the progress bar, where OK pauses
                    (controlsShown ? mControlsVh.view : mProgressBar).requestFocus();
                }
                mShorts.setVisible(false);
            }
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) mTopBlock.getLayoutParams();
            lp.topMargin = YouViews.dp(view.getContext(), shorts ? 32 : 28);
            mTopBlock.setLayoutParams(lp);
        }

        ShortsOverlay getShorts() {
            return mShorts;
        }

        /** Keeps the overlay clear of the live chat panel: insets in px on the left and right. */
        void setSideInsets(int left, int right) {
            mHasSidePanel = left > 0 || right > 0;
            setDateVisibility(true);
            int padding = YouViews.dp(view.getContext(), 56);
            mTopBlock.setPadding(padding + left, 0, padding + right, 0);
            mBottomBlock.setPadding(padding + left, 0, padding + right, mBottomBlock.getPaddingBottom());
        }

        void setDateVisibility(boolean isVisible) {
            // Live.dc.html: no clock while the chat panel takes the right side
            if (mPlayerData.isClockEnabled() && !mHasSidePanel) {
                mDateTime.setVisibility(View.VISIBLE);
            } else {
                mDateTime.setVisibility(View.GONE);
            }
        }

        /** The chapter under the thumb, shown on the preview card next to the time. */
        void setSeekPreviewTitle(String title) {
            mThumbsBarTitle.setText(title);
        }

        void setSeekBarSegments(List<SeekBarSegment> segments) {
            mProgressBar.setSegments(segments);
        }

        void setPlay(boolean play) {
            mIsPlaying = play;
        }

        /** The listener hides the controls, whether the focus went past the top edge or a seek was confirmed. */
        private void hideControls() {
            if (mTopEdgeFocusListener != null && mTopEdgeFocusListener.get() != null) {
                mTopEdgeFocusListener.get().onTopEdgeFocused();
            }
        }

        void setTopEdgeFocusListener(TopEdgeFocusListener listener) {
            mTopEdgeFocusListener = new WeakReference<>(listener);
        }

        void updateTotalTime() {
            onSetDurationLabel(mTotalTimeInMs);
        }

        /**
         * Correct time with respect of speed
         */
        long applySpeedCorrection(long timeMs) {
            timeMs = (long) (timeMs / mPlayerData.getSpeed());

            return timeMs >= 0 ? timeMs : 0;
        }
    }

    /**
     * The time labels get a value ten times a second. setText lays out a wrap_content label again
     * even for the same text, so only a new text is set (Profile HWUI showed ~10 layouts a second).
     */
    static void setText(TextView view, CharSequence text) {
        if (!TextUtils.equals(view.getText(), text)) {
            view.setText(text);
        }
    }

    static void formatTime(long ms, StringBuilder sb) {
        sb.setLength(0);
        if (ms < 0) {
            sb.append("--");
            return;
        }
        long seconds = ms / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        seconds -= minutes * 60;
        minutes -= hours * 60;

        if (hours > 0) {
            sb.append(hours).append(':');
            if (minutes < 10) {
                sb.append('0');
            }
        }
        sb.append(minutes).append(':');
        if (seconds < 10) {
            sb.append('0');
        }
        sb.append(seconds);
    }

    float mDefaultSeekIncrement = 0.01f;
    int mProgressColor = Color.TRANSPARENT;
    int mSecondaryProgressColor = Color.TRANSPARENT;
    boolean mProgressColorSet;
    boolean mSecondaryProgressColorSet;
    Presenter mDescriptionPresenter;
    final ControlBarPresenter mPlaybackControlsPresenter;
    final ControlBarPresenter mSecondaryControlsPresenter;
    final ControlBarPresenter mShortsSubscribePresenter;
    final ControlBarPresenter mShortsColumnPresenter;
    OnActionClickedListener mOnActionClickedListener;
    OnActionLongClickedListener mOnActionLongClickedListener;

    private final OnControlSelectedListener mOnControlSelectedListener =
            new OnControlSelectedListener() {
        @Override
        public void onControlSelected(Presenter.ViewHolder itemViewHolder, Object item,
                ControlBarPresenter.BoundData data) {
            ViewHolder vh = ((BoundData) data).mRowViewHolder;
            if (vh.mSelectedViewHolder != itemViewHolder || vh.mSelectedItem != item) {
                vh.mSelectedViewHolder = itemViewHolder;
                vh.mSelectedItem = item;
                vh.dispatchItemSelection();
            }
        }
    };

    private final OnControlClickedListener mOnControlClickedListener =
            new OnControlClickedListener() {
        @Override
        public void onControlClicked(Presenter.ViewHolder itemViewHolder, Object item,
                ControlBarPresenter.BoundData data) {
            ViewHolder vh = ((BoundData) data).mRowViewHolder;
            if (vh.getOnItemViewClickedListener() != null) {
                vh.getOnItemViewClickedListener().onItemClicked(itemViewHolder, item,
                        vh, vh.getRow());
            }
            if (mOnActionClickedListener != null && item instanceof Action) {
                mOnActionClickedListener.onActionClicked((Action) item);
            }
        }
    };

    private final OnControlLongClickedListener mOnControlLongClickedListener =
            new OnControlLongClickedListener() {
        @Override
        public boolean onControlLongClicked(Presenter.ViewHolder itemViewHolder, Object item,
                                     ControlBarPresenter.BoundData data) {
            if (mOnActionLongClickedListener != null && item instanceof Action) {
                return mOnActionLongClickedListener.onActionLongClicked((Action) item);
            }

            return false;
        }
    };

    public PlaybackTransportRowPresenter() {
        setHeaderPresenter(null);
        setSelectEffectEnabled(false);

        mPlaybackControlsPresenter = createControlBarPresenter(com.liskovsoft.smartyoutubetv2.tv.R.layout.lb_control_bar);
        mSecondaryControlsPresenter = createControlBarPresenter(com.liskovsoft.smartyoutubetv2.tv.R.layout.lb_control_bar);
        mShortsSubscribePresenter = createControlBarPresenter(com.liskovsoft.smartyoutubetv2.tv.R.layout.lb_control_bar);
        mShortsColumnPresenter = createControlBarPresenter(com.liskovsoft.smartyoutubetv2.tv.R.layout.you_player_control_column);
    }

    private ControlBarPresenter createControlBarPresenter(int layoutResId) {
        ControlBarPresenter presenter = new ControlBarPresenter(layoutResId);
        presenter.setDefaultFocusToMiddle(false);
        presenter.setFocusRecovery(true);
        // Both groups share one line: left and right move between them, so no index syncing
        presenter.setSharedFocusEnabled(false);
        presenter.setOnControlSelectedListener(mOnControlSelectedListener);
        presenter.setOnControlClickedListener(mOnControlClickedListener);
        presenter.setOnControlLongClickedListener(mOnControlLongClickedListener);
        return presenter;
    }

    /**
     * @param descriptionPresenter Presenter for displaying item details.
     */
    public void setDescriptionPresenter(Presenter descriptionPresenter) {
        mDescriptionPresenter = descriptionPresenter;
    }

    /**
     * Sets the listener for {@link Action} click events.
     */
    public void setOnActionClickedListener(OnActionClickedListener listener) {
        mOnActionClickedListener = listener;
    }

    /**
     * MOD: Sets the listener for {@link Action} long click events.
     */
    public void setOnActionLongClickedListener(OnActionLongClickedListener listener) {
        mOnActionLongClickedListener = listener;
    }

    /**
     * Returns the listener for {@link Action} click events.
     */
    public OnActionClickedListener getOnActionClickedListener() {
        return mOnActionClickedListener;
    }

    /**
     * Sets the primary color for the progress bar.  If not set, a default from
     * the theme will be used.
     */
    public void setProgressColor(@ColorInt int color) {
        mProgressColor = color;
        mProgressColorSet = true;
    }

    /**
     * Returns the primary color for the progress bar.  If no color was set, transparent
     * is returned.
     */
    @ColorInt
    public int getProgressColor() {
        return mProgressColor;
    }

    /**
     * Sets the secondary color for the progress bar.  If not set, a default from
     * the theme {@link R.attr#playbackProgressSecondaryColor} will be used.
     * @param color Color used to draw secondary progress.
     */
    public void setSecondaryProgressColor(@ColorInt int color) {
        mSecondaryProgressColor = color;
        mSecondaryProgressColorSet = true;
    }

    /**
     * Returns the secondary color for the progress bar.  If no color was set, transparent
     * is returned.
     */
    @ColorInt
    public int getSecondaryProgressColor() {
        return mSecondaryProgressColor;
    }
    
    @Override
    public void onReappear(RowPresenter.ViewHolder rowViewHolder) {
        ViewHolder vh = (ViewHolder) rowViewHolder;
        if (vh.view.hasFocus()) {
            // Reset position in mode 'Seek with confirmation (play while seeking)'
            vh.stopSeek(Build.VERSION.SDK_INT >= 21
                    ? !vh.mProgressBar.isAccessibilityFocused() : true);

            // player controls hidden
            vh.setControlsMode(ViewHolder.CONTROLS_MODE_FULL);
            vh.mProgressBar.requestFocus();
        }

        // MOD: reset player focus
        //vh.mControlsVh.mControlBar.resetFocus();
        //vh.mSecondaryControlsVh.mControlBar.resetFocus();
    }

    private static int getDefaultProgressColor(Context context) {
        TypedValue outValue = new TypedValue();
        if (context.getTheme()
                .resolveAttribute(R.attr.playbackProgressPrimaryColor, outValue, true)) {
            return context.getResources().getColor(outValue.resourceId);
        }
        return context.getResources().getColor(R.color.lb_playback_progress_color_no_theme);
    }

    private static int getDefaultSecondaryProgressColor(Context context) {
        TypedValue outValue = new TypedValue();
        if (context.getTheme()
                .resolveAttribute(R.attr.playbackProgressSecondaryColor, outValue, true)) {
            return context.getResources().getColor(outValue.resourceId);
        }
        return context.getResources().getColor(
                R.color.lb_playback_progress_secondary_color_no_theme);
    }

    @Override
    protected RowPresenter.ViewHolder createRowViewHolder(ViewGroup parent) {
        View v = LayoutInflater.from(parent.getContext()).inflate(
                com.liskovsoft.smartyoutubetv2.tv.R.layout.lb_playback_transport_controls_row, parent, false);
        // The overlay covers the whole screen: title on top, controls at the bottom
        v.getLayoutParams().height = parent.getResources().getDisplayMetrics().heightPixels;
        ViewHolder vh = new ViewHolder(v, mDescriptionPresenter);
        initRow(vh);
        return vh;
    }

    private void initRow(final ViewHolder vh) {
        // Player.dc.html: the right group has its buttons 6 dp apart; buttons carry 5 dp of ring space each
        mSecondaryControlsPresenter.setChildSpacing(YouViews.dp(vh.view.getContext(), -4));

        vh.mControlsVh = (ControlBarPresenter.ViewHolder) mPlaybackControlsPresenter
                .onCreateViewHolder(vh.mControlsDock);
        vh.mProgressBar.setProgressColor(mProgressColorSet ? mProgressColor
                : getDefaultProgressColor(vh.mControlsDock.getContext()));
        vh.mProgressBar.setSecondaryProgressColor(mSecondaryProgressColorSet
                ? mSecondaryProgressColor
                : getDefaultSecondaryProgressColor(vh.mControlsDock.getContext()));
        vh.mControlsDock.addView(vh.mControlsVh.view);

        vh.mSecondaryControlsVh = (ControlBarPresenter.ViewHolder) mSecondaryControlsPresenter
                .onCreateViewHolder(vh.mSecondaryControlsDock);
        vh.mSecondaryControlsDock.addView(vh.mSecondaryControlsVh.view);

        ViewGroup subscribeDock = vh.mShorts.getSubscribeDock();
        vh.mShortsSubscribeVh = (ControlBarPresenter.ViewHolder) mShortsSubscribePresenter.onCreateViewHolder(subscribeDock);
        subscribeDock.addView(vh.mShortsSubscribeVh.view);
        ViewGroup actionsDock = vh.mShorts.getActionsDock();
        vh.mShortsColumnVh = (ControlBarPresenter.ViewHolder) mShortsColumnPresenter.onCreateViewHolder(actionsDock);
        actionsDock.addView(vh.mShortsColumnVh.view);
        ((PlaybackTransportRowView) vh.view.findViewById(R.id.transport_row))
                .setOnUnhandledKeyListener(new PlaybackTransportRowView.OnUnhandledKeyListener() {
                @Override
                public boolean onUnhandledKey(KeyEvent event) {
                    if (vh.getOnKeyListener() != null) {
                        if (vh.getOnKeyListener().onKey(vh.view, event.getKeyCode(), event)) {
                            return true;
                        }
                    }
                    return false;
                }
            });
    }

    @Override
    protected void onBindRowViewHolder(RowPresenter.ViewHolder holder, Object item) {
        super.onBindRowViewHolder(holder, item);

        ViewHolder vh = (ViewHolder) holder;
        PlaybackControlsRow row = (PlaybackControlsRow) vh.getRow();

        if (row.getItem() == null) {
            vh.mDescriptionDock.setVisibility(View.GONE);
        } else {
            vh.mDescriptionDock.setVisibility(View.VISIBLE);
            if (vh.mDescriptionViewHolder != null) {
                mDescriptionPresenter.onBindViewHolder(vh.mDescriptionViewHolder, row.getItem());
            }
        }

        vh.mControlsBoundData.adapter = row.getPrimaryActionsAdapter();
        vh.mControlsBoundData.presenter = vh.getPresenter(true);
        vh.mControlsBoundData.mRowViewHolder = vh;
        mPlaybackControlsPresenter.onBindViewHolder(vh.mControlsVh, vh.mControlsBoundData);

        vh.mSecondaryBoundData.adapter = row.getSecondaryActionsAdapter();
        vh.mSecondaryBoundData.presenter = vh.getPresenter(false);
        vh.mSecondaryBoundData.mRowViewHolder = vh;
        mSecondaryControlsPresenter.onBindViewHolder(vh.mSecondaryControlsVh,
                vh.mSecondaryBoundData);

        vh.mShortsSubscribeData.adapter = row.getPrimaryActionsAdapter();
        vh.mShortsSubscribeData.presenter = vh.getPresenter(true);
        vh.mShortsSubscribeData.mRowViewHolder = vh;
        mShortsSubscribePresenter.onBindViewHolder(vh.mShortsSubscribeVh, vh.mShortsSubscribeData);

        vh.mShortsColumnData.adapter = row.getSecondaryActionsAdapter();
        vh.mShortsColumnData.presenter = vh.getColumnPresenter();
        vh.mShortsColumnData.mRowViewHolder = vh;
        mShortsColumnPresenter.onBindViewHolder(vh.mShortsColumnVh, vh.mShortsColumnData);

        vh.setTotalTime(row.getDuration());
        vh.setCurrentPosition(row.getCurrentPosition());
        vh.setBufferedPosition(row.getBufferedPosition());
        row.setOnPlaybackProgressChangedListener(vh.mListener);
    }

    @Override
    protected void onUnbindRowViewHolder(RowPresenter.ViewHolder holder) {
        ViewHolder vh = (ViewHolder) holder;
        PlaybackControlsRow row = (PlaybackControlsRow) vh.getRow();

        if (vh.mDescriptionViewHolder != null) {
            mDescriptionPresenter.onUnbindViewHolder(vh.mDescriptionViewHolder);
        }
        mPlaybackControlsPresenter.onUnbindViewHolder(vh.mControlsVh);
        mSecondaryControlsPresenter.onUnbindViewHolder(vh.mSecondaryControlsVh);
        mShortsSubscribePresenter.onUnbindViewHolder(vh.mShortsSubscribeVh);
        mShortsColumnPresenter.onUnbindViewHolder(vh.mShortsColumnVh);
        if (row != null) {
            row.setOnPlaybackProgressChangedListener(null);
        }

        super.onUnbindRowViewHolder(holder);
    }

    /**
     * Client of progress bar is clicked, default implementation delegate click to
     * PlayPauseAction.
     *
     * @param vh ViewHolder of PlaybackTransportRowPresenter
     */
    protected void onProgressBarClicked(ViewHolder vh) {
        if (vh != null) {
            if (vh.mPlayPauseAction == null) {
                vh.mPlayPauseAction = new PlaybackControlsRow.PlayPauseAction(vh.view.getContext());
            }
            if (vh.getOnItemViewClickedListener() != null) {
                vh.getOnItemViewClickedListener().onItemClicked(vh, vh.mPlayPauseAction,
                        vh, vh.getRow());
            }
            if (mOnActionClickedListener != null) {
                mOnActionClickedListener.onActionClicked(vh.mPlayPauseAction);
            }
        }
    }

    /**
     * Set default seek increment if {@link PlaybackSeekDataProvider} is null.
     * @param ratio float value between 0(inclusive) and 1(inclusive).
     */
    public void setDefaultSeekIncrement(float ratio) {
        mDefaultSeekIncrement = ratio;
    }

    /**
     * Get default seek increment if {@link PlaybackSeekDataProvider} is null.
     * @return float value between 0(inclusive) and 1(inclusive).
     */
    public float getDefaultSeekIncrement() {
        return mDefaultSeekIncrement;
    }

    @Override
    protected void onRowViewSelected(RowPresenter.ViewHolder vh, boolean selected) {
        super.onRowViewSelected(vh, selected);
        if (selected) {
            ((ViewHolder) vh).dispatchItemSelection();
        }
    }

    @Override
    protected void onRowViewAttachedToWindow(RowPresenter.ViewHolder vh) {
        super.onRowViewAttachedToWindow(vh);
        if (mDescriptionPresenter != null) {
            mDescriptionPresenter.onViewAttachedToWindow(
                    ((ViewHolder) vh).mDescriptionViewHolder);
        }
    }

    @Override
    protected void onRowViewDetachedFromWindow(RowPresenter.ViewHolder vh) {
        super.onRowViewDetachedFromWindow(vh);
        if (mDescriptionPresenter != null) {
            mDescriptionPresenter.onViewDetachedFromWindow(
                    ((ViewHolder) vh).mDescriptionViewHolder);
        }
    }

}
