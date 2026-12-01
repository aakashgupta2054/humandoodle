package com.example.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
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

    // Tactile haptic buzz on boundary hits or wicket shatter
    LaunchedEffect(state.phase, state.calloutBanner) {
        if (state.phase == PlayPhase.BALL_HIT_FLYING) {
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(code)
        } else if (state.phase == PlayPhase.WICKET_SHATTER) {
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(code)
        }
    }

    // Pressing system back during an active match or innings summary returns cleanly to mode selection
    if (state.phase != PlayPhase.READY_TO_START) {
        BackHandler {
            viewModel.returnToModeSelect()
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
        onToggleSound = viewModel::toggleSound,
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
    onToggleSound: () -> Unit,
    onRestartClick: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onChangeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val shakeIntensity = (state.wicketShakeTimer / 0.68f).coerceIn(0f, 1f)
    val shakePxX = if (state.wicketShakeTimer > 0f) {
        with(density) { (sin(state.wicketShakeTimer * 82f) * 14f * shakeIntensity).dp.toPx() }
    } else 0f
    val shakePxY = if (state.wicketShakeTimer > 0f) {
        with(density) { (cos(state.wicketShakeTimer * 68f) * 11f * shakeIntensity).dp.toPx() }
    } else 0f
    val shakeRotation = if (state.wicketShakeTimer > 0f) {
        sin(state.wicketShakeTimer * 56f) * 1.15f * shakeIntensity
    } else 0f

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = shakePxX
                    translationY = shakePxY
                    rotationZ = shakeRotation
                }
        ) {
            val isWideLayout = maxWidth >= 680.dp

            // Full-bleed Doodle Cricket Stadium background covering the entire screen edge-to-edge
            DoodlePitchCanvas(
                state = state,
                onPitchTap = onPitchTap,
                bannerTopPadding = if (isWideLayout) 24.dp else 156.dp,
                modifier = Modifier.fillMaxSize()
            )

            // Safe-area HUD layer floating cleanly over the stadium backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            MatchOverlays(
                                state = state,
                                onSelectMode = onSelectMode,
                                onStartMatch = onStartMatch,
                                onChangeMode = onChangeMode
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .widthIn(max = 400.dp)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            ScoreboardHeader(
                                state = state,
                                onToggleSound = onToggleSound,
                                onRestartClick = onRestartClick
                            )
                            SwingControlBar(
                                state = state,
                                onSwingClick = onSwingClick
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .align(Alignment.Center),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        ScoreboardHeader(
                            state = state,
                            onToggleSound = onToggleSound,
                            onRestartClick = onRestartClick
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
                                onChangeMode = onChangeMode
                            )
                        }

                        SwingControlBar(
                            state = state,
                            onSwingClick = onSwingClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchOverlays(
    state: MatchUiState,
    onSelectMode: (GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onChangeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state.phase) {
        PlayPhase.READY_TO_START -> {
            StartMatchOverlay(
                state = state,
                onSelectMode = onSelectMode,
                onStartMatch = onStartMatch,
                modifier = modifier
            )
        }
        PlayPhase.INNINGS_OVER -> {
            InningsOverOverlay(
                state = state,
                onPlayAgain = onStartMatch,
                onChangeMode = onChangeMode,
                modifier = modifier
            )
        }
        else -> Unit
    }
}
