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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PitchTurfLight
import com.example.ui.theme.ScoreboardSlate
import com.example.ui.theme.ScoreboardSlateElevated
import com.example.ui.theme.SixerOrange
import com.example.ui.theme.WicketCrimson

@Composable
fun ScoreboardHeader(
    state: MatchUiState,
    onToggleSound: () -> Unit,
    onRestartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Main chalkboard-slate scoreboard card with crisp ink border
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scoreboard_card"),
            shape = RoundedCornerShape(18.dp),
            color = ScoreboardSlate,
            border = BorderStroke(2.5.dp, InkBlack),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top row: Match identity + Mode badge + Sound & Restart buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PitchTurfLight,
                            border = BorderStroke(1.5.dp, InkBlack)
                        ) {
                            Text(
                                text = state.mode.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkBlack,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${stringResource(R.string.scoreboard_you_label)} vs ${stringResource(R.string.scoreboard_bot_label)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChalkWhite.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.phase != PlayPhase.READY_TO_START) {
                            IconButton(
                                onClick = onRestartClick,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .testTag("restart_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.cd_restart_match),
                                    tint = ChalkWhite
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (state.soundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = stringResource(
                                    if (state.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                                ),
                                tint = if (state.soundEnabled) BoundaryGold else ChalkWhite.copy(alpha = 0.5f)
                            )
                        }
                    }
                }

                // Middle row: Huge Runs/Wickets score + Overs + Run Rate + Best Score
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ChalkWhite,
                                modifier = Modifier.testTag("scoreboard_score_text")
                            )
                        }
                        Text(
                            text = "(${state.mode.maxWickets}W)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChalkWhite.copy(alpha = 0.65f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatChip(
                            label = stringResource(R.string.scoreboard_overs_label),
                            value = if (state.mode.maxBalls != null) {
                                "${state.oversText}/${state.mode.maxBalls / 6}"
                            } else {
                                state.oversText
                            },
                            tag = "scoreboard_overs_text"
                        )
                        StatChip(
                            label = stringResource(R.string.scoreboard_rr_label),
                            value = state.runRateText,
                            tag = "scoreboard_rr_text"
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ScoreboardSlateElevated,
                            border = BorderStroke(1.dp, BoundaryGold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = stringResource(R.string.scoreboard_best_label),
                                    tint = BoundaryGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(R.string.scoreboard_best_label),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = BoundaryGold
                                    )
                                    Text(
                                        text = "${state.bestScore}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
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

        // Current Over Ball-by-Ball Strip + Automated Bowler Delivery Indicator
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = PaperWarm,
            border = BorderStroke(1.5.dp, InkBlack)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.scoreboard_this_over),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkBlack
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    for (slot in 0 until 6) {
                        val pip = state.currentOverPips.getOrNull(slot)
                        OverPipBubble(pip = pip)
                    }
                }

                val deliveryLabel = state.currentDelivery?.type?.displayName
                if (deliveryLabel != null && state.phase != PlayPhase.READY_TO_START) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PaperCream,
                        border = BorderStroke(1.dp, InkBlack)
                    ) {
                        Text(
                            text = deliveryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkBlack,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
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
    tag: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = ChalkWhite.copy(alpha = 0.65f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
            color = ChalkWhite,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun OverPipBubble(pip: OverBallPip?) {
    val bgColor = when {
        pip == null -> PaperCream
        pip.isWicket -> WicketCrimson
        pip.runs == 6 -> SixerOrange
        pip.runs == 4 -> FourEmerald
        pip.runs > 0 -> BoundaryGold
        else -> ChalkWhite
    }
    val textColor = when {
        pip == null -> InkBlack.copy(alpha = 0.25f)
        pip.isWicket || pip.runs == 6 || pip.runs == 4 -> ChalkWhite
        else -> InkBlack
    }

    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = 1.5.dp,
                color = if (pip == null) InkBlack.copy(alpha = 0.25f) else InkBlack,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = pip?.symbol ?: "",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = textColor
        )
    }
}
