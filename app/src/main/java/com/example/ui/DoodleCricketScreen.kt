package com.example.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.CricketGameViewModel
import com.example.game.GameMode
import com.example.game.MatchUiState
import com.example.game.PlayPhase

@Composable
fun DoodleCricketScreen(
    viewModel: CricketGameViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Automatically pause the active match on screen lock or when backgrounded
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseMatch()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Tactile haptic feedback on boundary hits
    LaunchedEffect(state.phase, state.calloutBanner) {
        if (state.phase == PlayPhase.BALL_HIT_FLYING) {
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(code)
        }
    }

    // Pressing system back resumes if paused, or returns to mode selection
    if (state.phase != PlayPhase.READY_TO_START) {
        BackHandler {
            if (state.isPaused) {
                viewModel.resumeMatch()
            } else {
                viewModel.returnToModeSelect()
            }
        }
    }

    val performTapWithHaptic: () -> Unit = {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        viewModel.swingBat()
    }

    DoodleCricketContent(
        state = state,
        onPitchTap = performTapWithHaptic,
        onSwingClick = performTapWithHaptic,
        onSetSoundEnabled = viewModel::setSoundEnabled,
        onSetCommentaryEnabled = viewModel::setCommentaryEnabled,
        onSetAllAudioEnabled = viewModel::setAllAudioEnabled,
        onPauseToggle = {
            if (state.isPaused) viewModel.resumeMatch() else viewModel.pauseMatch()
        },
        onResumeClick = viewModel::resumeMatch,
        onRestartClick = { viewModel.startNewMatch(state.mode) },
        onSelectMode = viewModel::selectMode,
        onStartMatch = { viewModel.startNewMatch(state.mode) },
        onChangeMode = viewModel::returnToModeSelect
    )
}

@Composable
fun DoodleCricketContent(
    state: MatchUiState,
    onPitchTap: () -> Unit,
    onSwingClick: () -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetCommentaryEnabled: (Boolean) -> Unit,
    onSetAllAudioEnabled: (Boolean) -> Unit,
    onPauseToggle: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onChangeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var showFounderDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var headerBottomDp by remember { mutableStateOf(124.dp) }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val isShortLandscape = maxWidth > maxHeight && maxHeight < 520.dp
            val isCompactHeight = maxHeight < 680.dp
            val isUltraNarrow = maxWidth < 330.dp
            val isTabletOrWide = maxWidth >= 600.dp
            val bottomInsetDp = with(density) { WindowInsets.safeDrawing.getBottom(density).toDp() }
            val minDimDp = minOf(maxWidth, maxHeight)

            val batButtonSize = if (isShortLandscape) {
                (maxHeight * 0.145f).coerceIn(52.dp, 64.dp)
            } else {
                (minDimDp * 0.185f).coerceIn(58.dp, 84.dp)
            }
            val showSwingButton = state.phase != PlayPhase.READY_TO_START &&
                state.phase != PlayPhase.INNINGS_OVER &&
                !state.isPaused

            val bottomReservedDp = if (isShortLandscape) {
                bottomInsetDp + 14.dp
            } else {
                bottomInsetDp + 6.dp + batButtonSize + 14.dp
            }

            val bannerTopDp = headerBottomDp + if (isShortLandscape) 2.dp else 4.dp
            val floodlightBandDp = (maxHeight * 0.145f).coerceIn(56.dp, 108.dp)
            val minStadiumRoofDp = headerBottomDp + floodlightBandDp

            // Full-bleed Doodle Cricket Stadium background covering the entire screen edge-to-edge
            DoodlePitchCanvas(
                state = state,
                onPitchTap = if (state.isPaused) ({}) else onPitchTap,
                headerBottomDp = headerBottomDp,
                bannerTopPadding = bannerTopDp,
                minStadiumRoofDp = minStadiumRoofDp,
                bottomReservedDp = bottomReservedDp,
                modifier = Modifier.fillMaxSize()
            )

            // Safe-area HUD layer floating cleanly over the stadium backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        horizontal = when {
                            isTabletOrWide -> 20.dp
                            isUltraNarrow -> 6.dp
                            else -> 10.dp
                        },
                        vertical = if (isShortLandscape) 4.dp else 6.dp
                    )
            ) {
                if (isShortLandscape) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ScoreboardHeader(
                            state = state,
                            onToggleSound = { showAudioDialog = true },
                            onPauseToggle = onPauseToggle,
                            isCompactHeight = true,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .onGloballyPositioned { coords ->
                                    val bottomPx = coords.positionInRoot().y + coords.size.height
                                    val measuredDp = with(density) { bottomPx.toDp() }
                                    if (measuredDp > 40.dp) {
                                        headerBottomDp = measuredDp
                                    }
                                }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            MatchOverlays(
                                state = state,
                                onSelectMode = onSelectMode,
                                onStartMatch = onStartMatch,
                                onResumeClick = onResumeClick,
                                onRestartClick = onRestartClick,
                                onChangeMode = onChangeMode,
                                onAppTitleClick = { showFounderDialog = true }
                            )
                        }
                    }

                    if (showSwingButton) {
                        SwingControlBar(
                            state = state,
                            onSwingClick = onSwingClick,
                            buttonSize = batButtonSize,
                            wrapWidth = true,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 14.dp, bottom = 6.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .align(Alignment.Center),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        ScoreboardHeader(
                            state = state,
                            onToggleSound = { showAudioDialog = true },
                            onPauseToggle = onPauseToggle,
                            isCompactHeight = isCompactHeight,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val bottomPx = coords.positionInRoot().y + coords.size.height
                                val measuredDp = with(density) { bottomPx.toDp() }
                                if (measuredDp > 40.dp) {
                                    headerBottomDp = measuredDp
                                }
                            }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            MatchOverlays(
                                state = state,
                                onSelectMode = onSelectMode,
                                onStartMatch = onStartMatch,
                                onResumeClick = onResumeClick,
                                onRestartClick = onRestartClick,
                                onChangeMode = onChangeMode,
                                onAppTitleClick = { showFounderDialog = true }
                            )
                        }

                        if (showSwingButton) {
                            SwingControlBar(
                                state = state,
                                onSwingClick = onSwingClick,
                                buttonSize = batButtonSize,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showFounderDialog) {
            FounderInfoDialog(
                onDismiss = { showFounderDialog = false }
            )
        }

        if (showAudioDialog) {
            AudioSettingsDialog(
                soundEnabled = state.soundEnabled,
                commentaryEnabled = state.commentaryEnabled,
                onSoundChange = onSetSoundEnabled,
                onCommentaryChange = onSetCommentaryEnabled,
                onSetAllAudio = onSetAllAudioEnabled,
                onDismiss = { showAudioDialog = false }
            )
        }
    }
}

@Composable
private fun MatchOverlays(
    state: MatchUiState,
    onSelectMode: (GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onChangeMode: () -> Unit,
    onAppTitleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        state.phase == PlayPhase.READY_TO_START -> {
            StartMatchOverlay(
                state = state,
                onSelectMode = onSelectMode,
                onStartMatch = onStartMatch,
                onTitleClick = onAppTitleClick,
                modifier = modifier
            )
        }
        state.phase == PlayPhase.INNINGS_OVER -> {
            InningsOverOverlay(
                state = state,
                onPlayAgain = onStartMatch,
                onChangeMode = onChangeMode,
                modifier = modifier
            )
        }
        state.isPaused -> {
            GamePausedOverlay(
                state = state,
                onResume = onResumeClick,
                onRestart = onRestartClick,
                onChangeMode = onChangeMode,
                modifier = modifier
            )
        }
    }
}
