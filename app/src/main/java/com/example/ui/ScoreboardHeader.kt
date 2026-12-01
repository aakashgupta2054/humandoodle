package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.MatchUiState
import com.example.game.OverBallPip
import com.example.game.PlayPhase
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.FourEmerald
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PitchTurfLight
import com.example.ui.theme.ScoreboardSlate
import com.example.ui.theme.SixerOrange
import com.example.ui.theme.WicketCrimson

private val ScoreShadow = Shadow(
    color = InkBlack.copy(alpha = 0.85f),
    offset = Offset(1.5f, 1.5f),
    blurRadius = 4f
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreboardHeader(
    state: MatchUiState,
    onToggleSound: () -> Unit,
    onPauseToggle: () -> Unit,
    onRestartClick: () -> Unit,
    onAppTitleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isCompactPhone = maxWidth < 360.dp
        val cardPadH = if (isCompactPhone) 10.dp else 13.dp
        val scoreSize = if (isCompactPhone) 27.sp else 32.sp
        val pipSize = if (isCompactPhone) 19.dp else 22.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Transparent glass scoreboard floating cleanly over the sky above the stadium
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scoreboard_card"),
                shape = RoundedCornerShape(16.dp),
                color = ScoreboardSlate.copy(alpha = 0.24f),
                border = BorderStroke(1.5.dp, ChalkWhite.copy(alpha = 0.38f)),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = cardPadH, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Top row: Clickable "Doodle Cricket" badge + Mode pill + Sound & Restart buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = onAppTitleClick,
                                shape = RoundedCornerShape(8.dp),
                                color = BoundaryGold.copy(alpha = 0.90f),
                                border = BorderStroke(1.2.dp, InkBlack),
                                modifier = Modifier.testTag("header_app_title_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.title_doodle_cricket),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (isCompactPhone) 10.sp else 11.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = InkBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = stringResource(R.string.cd_app_info),
                                        tint = InkBlack,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PitchTurfLight.copy(alpha = 0.88f),
                                border = BorderStroke(1.2.dp, InkBlack)
                            ) {
                                Text(
                                    text = state.mode.shortLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (isCompactPhone) 9.sp else 10.sp
                                    ),
                                    color = InkBlack,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.phase != PlayPhase.READY_TO_START &&
                                state.phase != PlayPhase.INNINGS_OVER
                            ) {
                                IconButton(
                                    onClick = onPauseToggle,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .testTag("pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.isPaused) {
                                            Icons.Filled.PlayArrow
                                        } else {
                                            Icons.Filled.Pause
                                        },
                                        contentDescription = stringResource(
                                            if (state.isPaused) {
                                                R.string.cd_resume_match
                                            } else {
                                                R.string.cd_pause_match
                                            }
                                        ),
                                        tint = if (state.isPaused) BoundaryGold else ChalkWhite
                                    )
                                }
                            }
                            if (state.phase != PlayPhase.READY_TO_START) {
                                IconButton(
                                    onClick = onRestartClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .testTag("restart_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = stringResource(R.string.cd_restart_match),
                                        tint = ChalkWhite
                                    )
                                }
                            }
                            val anyAudioOn = state.soundEnabled || state.commentaryEnabled
                            val bothAudioOn = state.soundEnabled && state.commentaryEnabled
                            IconButton(
                                onClick = onToggleSound,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .testTag("sound_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (anyAudioOn) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = stringResource(R.string.cd_audio_settings),
                                    tint = when {
                                        bothAudioOn -> BoundaryGold
                                        anyAudioOn -> ChalkWhite
                                        else -> ChalkWhite.copy(alpha = 0.55f)
                                    }
                                )
                            }
                        }
                    }

                    // Middle row: Bold transparent-overlay Runs/Wickets score + Overs + Run Rate + Best Score
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            AnimatedContent(
                                targetState = "${state.runs} / ${state.wickets}",
                                transitionSpec = {
                                    (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut()
                                },
                                label = "score_anim"
                            ) { scoreStr ->
                                Text(
                                    text = scoreStr,
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontSize = scoreSize,
                                        fontWeight = FontWeight.Bold,
                                        shadow = ScoreShadow
                                    ),
                                    color = ChalkWhite,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("scoreboard_score_text")
                                )
                            }
                            Text(
                                text = "(${state.mode.maxWickets}W)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (isCompactPhone) 10.sp else 11.sp,
                                    shadow = ScoreShadow
                                ),
                                color = ChalkWhite.copy(alpha = 0.88f),
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactPhone) 6.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatChip(
                                label = stringResource(R.string.scoreboard_overs_label),
                                value = if (state.mode.maxBalls != null) {
                                    "${state.oversText}/${state.mode.maxBalls / 6}"
                                } else {
                                    state.oversText
                                },
                                tag = "scoreboard_overs_text",
                                compact = isCompactPhone
                            )
                            StatChip(
                                label = stringResource(R.string.scoreboard_rr_label),
                                value = state.runRateText,
                                tag = "scoreboard_rr_text",
                                compact = isCompactPhone
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ScoreboardSlate.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, BoundaryGold.copy(alpha = 0.75f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = if (isCompactPhone) 6.dp else 8.dp,
                                        vertical = 3.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = stringResource(R.string.scoreboard_best_label),
                                        tint = BoundaryGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = stringResource(R.string.scoreboard_best_label),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.sp,
                                                shadow = ScoreShadow
                                            ),
                                            color = BoundaryGold
                                        )
                                        Text(
                                            text = "${state.bestScore}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = if (isCompactPhone) 12.sp else 14.sp,
                                                shadow = ScoreShadow
                                            ),
                                            color = ChalkWhite,
                                            modifier = Modifier.testTag("scoreboard_best_text")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Transparent Current Over Strip + Automated Bowler Delivery Indicator (wraps cleanly on narrow phones)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = ScoreboardSlate.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.30f)),
                shadowElevation = 0.dp
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = cardPadH, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactPhone) 4.dp else 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.scoreboard_this_over),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (isCompactPhone) 10.sp else 11.sp,
                                shadow = ScoreShadow
                            ),
                            color = ChalkWhite
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        for (slot in 0 until 6) {
                            val pip = state.currentOverPips.getOrNull(slot)
                            OverPipBubble(pip = pip, size = pipSize)
                        }
                    }

                    val deliveryLabel = state.currentDelivery?.type?.displayName
                    if (deliveryLabel != null && state.phase != PlayPhase.READY_TO_START) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoundaryGold.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, InkBlack)
                        ) {
                            Text(
                                text = deliveryLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (isCompactPhone) 10.sp else 11.sp
                                ),
                                color = InkBlack,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    tag: String,
    compact: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 8.sp else 9.sp,
                shadow = ScoreShadow
            ),
            color = ChalkWhite.copy(alpha = 0.85f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (compact) 13.sp else 15.sp,
                shadow = ScoreShadow
            ),
            color = ChalkWhite,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun OverPipBubble(pip: OverBallPip?, size: Dp = 22.dp) {
    val bgColor = when {
        pip == null -> ChalkWhite.copy(alpha = 0.16f)
        pip.isWicket -> WicketCrimson
        pip.runs == 6 -> SixerOrange
        pip.runs == 4 -> FourEmerald
        pip.runs > 0 -> BoundaryGold
        else -> ChalkWhite.copy(alpha = 0.90f)
    }
    val textColor = when {
        pip == null -> ChalkWhite.copy(alpha = 0.5f)
        pip.isWicket || pip.runs == 6 || pip.runs == 4 -> ChalkWhite
        else -> InkBlack
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = 1.2.dp,
                color = if (pip == null) ChalkWhite.copy(alpha = 0.45f) else InkBlack,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = pip?.symbol ?: "",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (size < 20.dp) 9.sp else 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = textColor
        )
    }
}
