package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.MatchUiState
import com.example.game.PlayPhase
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PitchTurfDeep
import com.example.ui.theme.ScoreboardSlate

@Composable
fun ScoreboardHeader(
    state: MatchUiState,
    onToggleSound: () -> Unit,
    onPauseToggle: () -> Unit,
    modifier: Modifier = Modifier,
    isCompactHeight: Boolean = false
) {
    val nightFactor by animateFloatAsState(
        targetValue = if (state.isNightTime) 1f else 0f,
        animationSpec = tween(durationMillis = 900),
        label = "hud_night_factor"
    )
    val primaryTextColor = lerp(ScoreboardSlate, ChalkWhite, nightFactor)
    val secondaryTextColor = lerp(ScoreboardSlate.copy(alpha = 0.82f), ChalkWhite.copy(alpha = 0.85f), nightFactor)
    val accentGoldColor = lerp(PitchTurfDeep, BoundaryGold, nightFactor)
    val hudShadow = Shadow(
        color = lerp(ChalkWhite.copy(alpha = 0.90f), InkBlack.copy(alpha = 0.92f), nightFactor),
        offset = Offset(1.5f, 1.5f),
        blurRadius = 4.5f
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isUltraCompactPhone = maxWidth < 335.dp
        val isCompactPhone = maxWidth < 370.dp
        val padH = when {
            isUltraCompactPhone -> 4.dp
            isCompactPhone -> 6.dp
            else -> 10.dp
        }
        val scoreSize = when {
            isCompactHeight -> 24.sp
            isUltraCompactPhone -> 23.sp
            isCompactPhone -> 27.sp
            else -> 32.sp
        }

        // Borderless, box-free broadcast HUD floating directly over the sky
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = padH, vertical = if (isCompactHeight) 0.dp else 2.dp)
                .testTag("scoreboard_card"),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 0.dp else 2.dp)
        ) {
            // Top row: Borderless Mode text + Pause & Audio icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.mode.shortLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isCompactPhone) 10.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = hudShadow
                    ),
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 2.dp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.phase != PlayPhase.READY_TO_START &&
                        state.phase != PlayPhase.INNINGS_OVER
                    ) {
                        IconButton(
                            onClick = onPauseToggle,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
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
                                tint = if (state.isPaused) accentGoldColor else primaryTextColor,
                                modifier = Modifier.size(if (isUltraCompactPhone) 20.dp else 22.dp)
                            )
                        }
                    }
                    val anyAudioOn = state.soundEnabled || state.commentaryEnabled
                    val bothAudioOn = state.soundEnabled && state.commentaryEnabled
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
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
                                bothAudioOn -> primaryTextColor
                                anyAudioOn -> secondaryTextColor
                                else -> secondaryTextColor.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(if (isUltraCompactPhone) 20.dp else 22.dp)
                        )
                    }
                }
            }

            // Middle row: Clean, box-free Runs / Wickets + Overs + Run Rate + Best Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactPhone) 6.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                fontWeight = FontWeight.ExtraBold,
                                shadow = hudShadow
                            ),
                            color = primaryTextColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("scoreboard_score_text")
                        )
                    }
                    Text(
                        text = "(${state.mode.maxWickets}W)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isUltraCompactPhone) 9.sp else if (isCompactPhone) 10.sp else 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = hudShadow
                        ),
                        color = secondaryTextColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(
                        when {
                            isUltraCompactPhone -> 7.dp
                            isCompactPhone -> 10.dp
                            else -> 14.dp
                        }
                    ),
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
                        compact = isCompactPhone,
                        ultraCompact = isUltraCompactPhone,
                        labelColor = secondaryTextColor,
                        valueColor = primaryTextColor,
                        shadow = hudShadow
                    )
                    StatChip(
                        label = stringResource(R.string.scoreboard_rr_label),
                        value = state.runRateText,
                        tag = "scoreboard_rr_text",
                        compact = isCompactPhone,
                        ultraCompact = isUltraCompactPhone,
                        labelColor = secondaryTextColor,
                        valueColor = primaryTextColor,
                        shadow = hudShadow
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = stringResource(R.string.scoreboard_best_label),
                            tint = accentGoldColor,
                            modifier = Modifier.size(if (isUltraCompactPhone) 12.dp else 14.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.scoreboard_best_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (isCompactPhone) 8.sp else 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = hudShadow
                                ),
                                color = accentGoldColor,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "${state.bestScore}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isUltraCompactPhone) 12.sp else if (isCompactPhone) 13.sp else 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = hudShadow
                                ),
                                color = primaryTextColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("scoreboard_best_text")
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
    compact: Boolean,
    ultraCompact: Boolean,
    labelColor: Color,
    valueColor: Color,
    shadow: Shadow
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 8.sp else 9.sp,
                fontWeight = FontWeight.Bold,
                shadow = shadow
            ),
            color = labelColor,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (ultraCompact) 12.sp else if (compact) 13.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                shadow = shadow
            ),
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag(tag)
        )
    }
}
