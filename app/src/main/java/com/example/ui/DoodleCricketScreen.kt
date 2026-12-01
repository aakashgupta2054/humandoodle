package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.CricketGameViewModel
import com.example.game.MatchUiState
import com.example.game.PlayPhase
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PaperCream

@Composable
fun DoodleCricketScreen(
    viewModel: CricketGameViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Pressing system back during an active match or innings summary returns cleanly to mode selection
    if (state.phase != PlayPhase.READY_TO_START) {
        BackHandler {
            viewModel.returnToModeSelect()
        }
    }

    DoodleCricketContent(
        state = state,
        onPitchTap = viewModel::swingBat,
        onSwingClick = viewModel::swingBat,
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
    onSelectMode: (com.example.game.GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onChangeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PaperCream)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val isWideLayout = maxWidth >= 680.dp

            if (isWideLayout) {
                // Adaptive Side-by-Side Layout for Tablets / Landscape / Foldables
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .border(2.5.dp, InkBlack, RoundedCornerShape(22.dp))
                    ) {
                        DoodlePitchCanvas(
                            state = state,
                            onPitchTap = onPitchTap
                        )
                        MatchOverlays(
                            state = state,
                            onSelectMode = onSelectMode,
                            onStartMatch = onStartMatch,
                            onChangeMode = onChangeMode,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 420.dp)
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
                // Mobile-First Vertical Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .align(Alignment.Center),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScoreboardHeader(
                        state = state,
                        onToggleSound = onToggleSound,
                        onRestartClick = onRestartClick
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .border(2.5.dp, InkBlack, RoundedCornerShape(22.dp))
                    ) {
                        DoodlePitchCanvas(
                            state = state,
                            onPitchTap = onPitchTap
                        )
                        MatchOverlays(
                            state = state,
                            onSelectMode = onSelectMode,
                            onStartMatch = onStartMatch,
                            onChangeMode = onChangeMode,
                            modifier = Modifier.align(Alignment.Center)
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

@Composable
private fun MatchOverlays(
    state: MatchUiState,
    onSelectMode: (com.example.game.GameMode) -> Unit,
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
