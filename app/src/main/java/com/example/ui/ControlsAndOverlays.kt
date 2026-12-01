package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.R
import com.example.game.GameMode
import com.example.game.MatchUiState
import com.example.game.PlayPhase
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.FourEmerald
import com.example.ui.theme.IndiaBlue
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PitchTurfDeep
import com.example.ui.theme.PitchTurfLight
import com.example.ui.theme.ScoreboardSlate
import com.example.ui.theme.SixerOrange
import com.example.ui.theme.WicketCrimson
import com.example.ui.theme.WillowWood
import com.example.ui.theme.WillowWoodDark

@Composable
fun SwingControlBar(
    state: MatchUiState,
    onSwingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inSweetSpot = state.ball.inHitZone && state.phase == PlayPhase.BALL_IN_FLIGHT
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "swing_btn_scale"
    )
    val batKickAngle by animateFloatAsState(
        targetValue = if (state.isSwinging || isPressed) 14f else 38f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 650f),
        label = "swing_btn_bat_angle"
    )
    val buttonColor by animateColorAsState(
        targetValue = when {
            inSweetSpot && state.ball.sweetSpotProximity > 0.65f -> SixerOrange
            inSweetSpot -> FourEmerald
            else -> BoundaryGold
        },
        label = "swing_btn_color"
    )
    val swingDescription = stringResource(R.string.cd_swing_button)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Button(
            onClick = onSwingClick,
            enabled = state.phase != PlayPhase.INNINGS_OVER && !state.isPaused,
            interactionSource = interactionSource,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor,
                contentColor = InkBlack,
                disabledContainerColor = PaperWarm,
                disabledContentColor = InkMuted
            ),
            border = BorderStroke(3.dp, InkBlack),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 6.dp,
                pressedElevation = 2.dp
            ),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .size(76.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = swingDescription }
                .testTag("swing_button")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val s = size.minDimension
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f

                    // Subtle inner circle highlight ring (stronger in sweet spot)
                    drawCircle(
                        color = ChalkWhite.copy(alpha = if (inSweetSpot) 0.52f else 0.30f),
                        radius = s * 0.41f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Cricket bat drawn cleanly inside the circle button
                    rotate(degrees = batKickAngle, pivot = Offset(cx, cy)) {
                        val outlineW = 2.dp.toPx()

                        // Handle top knob
                        drawCircle(
                            color = ScoreboardSlate,
                            radius = s * 0.055f,
                            center = Offset(cx, cy - s * 0.33f)
                        )
                        drawCircle(
                            color = InkBlack,
                            radius = s * 0.055f,
                            center = Offset(cx, cy - s * 0.33f),
                            style = Stroke(width = outlineW * 0.85f)
                        )

                        // Handle grip
                        val handleW = s * 0.088f
                        val handleH = s * 0.21f
                        val handleTop = cy - s * 0.32f
                        drawRoundRect(
                            color = IndiaBlue,
                            topLeft = Offset(cx - handleW / 2f, handleTop),
                            size = Size(handleW, handleH),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        drawRoundRect(
                            color = InkBlack,
                            topLeft = Offset(cx - handleW / 2f, handleTop),
                            size = Size(handleW, handleH),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                            style = Stroke(width = outlineW * 0.85f)
                        )
                        // Grip stripes
                        for (stripe in 0..1) {
                            val sy = handleTop + handleH * (0.35f + stripe * 0.32f)
                            drawLine(
                                color = ChalkWhite.copy(alpha = 0.85f),
                                start = Offset(cx - handleW * 0.36f, sy),
                                end = Offset(cx + handleW * 0.36f, sy),
                                strokeWidth = 1.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Wooden willow blade
                        val bladeTop = cy - s * 0.12f
                        val bladeBottom = cy + s * 0.33f
                        val halfShoulder = s * 0.055f
                        val halfBelly = s * 0.125f

                        val bladePath = Path().apply {
                            moveTo(cx - halfShoulder, bladeTop)
                            lineTo(cx + halfShoulder, bladeTop)
                            quadraticTo(cx + halfBelly, bladeTop + s * 0.06f, cx + halfBelly, bladeTop + s * 0.16f)
                            lineTo(cx + halfBelly * 0.94f, bladeBottom - s * 0.06f)
                            quadraticTo(cx + halfBelly * 0.85f, bladeBottom, cx, bladeBottom)
                            quadraticTo(cx - halfBelly * 0.85f, bladeBottom, cx - halfBelly * 0.94f, bladeBottom - s * 0.06f)
                            lineTo(cx - halfBelly, bladeTop + s * 0.16f)
                            quadraticTo(cx - halfBelly, bladeTop + s * 0.06f, cx - halfShoulder, bladeTop)
                            close()
                        }
                        drawPath(path = bladePath, color = WillowWood)

                        // Right-half bevel shading for 3D wooden bat depth
                        val bevelPath = Path().apply {
                            moveTo(cx, bladeTop)
                            lineTo(cx + halfShoulder, bladeTop)
                            quadraticTo(cx + halfBelly, bladeTop + s * 0.06f, cx + halfBelly, bladeTop + s * 0.16f)
                            lineTo(cx + halfBelly * 0.94f, bladeBottom - s * 0.06f)
                            quadraticTo(cx + halfBelly * 0.85f, bladeBottom, cx, bladeBottom)
                            close()
                        }
                        drawPath(path = bevelPath, color = WillowWoodDark.copy(alpha = 0.45f))

                        // Center spine ridge & splice V-mark
                        drawLine(
                            color = WillowWoodDark.copy(alpha = 0.7f),
                            start = Offset(cx, bladeTop + s * 0.05f),
                            end = Offset(cx, bladeBottom - s * 0.05f),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Crisp bat outline
                        drawPath(
                            path = bladePath,
                            color = InkBlack,
                            style = Stroke(
                                width = outlineW,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = ScoreboardSlate.copy(alpha = 0.42f)
        ) {
            Text(
                text = stringResource(R.string.action_swing_hint),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = ChalkWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartMatchOverlay(
    state: MatchUiState,
    onSelectMode: (GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onTitleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = PaperCream.copy(alpha = 0.96f),
            border = BorderStroke(3.dp, InkBlack),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onTitleClick,
                    shape = RoundedCornerShape(50),
                    color = PitchTurfLight,
                    border = BorderStroke(2.dp, InkBlack),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("start_title_info_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsCricket,
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.title_doodle_cricket),
                            style = MaterialTheme.typography.titleLarge,
                            color = InkBlack
                        )
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.cd_app_info),
                            tint = InkBlack,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.subtitle_pick_mode),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )

                // Match Mode Chips wrap smoothly on narrow or compact phones
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GameMode.entries.forEach { mode ->
                        val selected = state.mode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMode(mode) },
                            label = {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScoreboardSlate,
                                selectedLabelColor = ChalkWhite,
                                containerColor = PaperWarm,
                                labelColor = InkBlack
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = InkBlack,
                                selectedBorderColor = InkBlack
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mode_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                // Quick Rules & Scoring Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PaperWarm,
                    border = BorderStroke(1.5.dp, InkBlack.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ScoringLegendItem("6", "Sweet Spot", SixerOrange)
                        ScoringLegendItem("4", "Great", FourEmerald)
                        ScoringLegendItem("1-3", "Good", BoundaryGold)
                        ScoringLegendItem("W", "Miss/Edge", WicketCrimson)
                    }
                }

                Button(
                    onClick = onStartMatch,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchTurfDeep,
                        contentColor = ChalkWhite
                    ),
                    border = BorderStroke(2.5.dp, InkBlack),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("play_ball_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.action_play_ball),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }
    }
}

@Composable
fun FounderInfoDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val founderEmail = stringResource(R.string.founder_email_value)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("founder_info_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = PaperCream,
            border = BorderStroke(3.dp, InkBlack),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = IndiaBlue,
                    border = BorderStroke(2.dp, InkBlack)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsCricket,
                            contentDescription = null,
                            tint = ChalkWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.founder_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = PaperWarm,
                    border = BorderStroke(1.5.dp, InkBlack)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FounderDetailRow(
                            icon = Icons.Filled.Person,
                            label = stringResource(R.string.founder_name_label),
                            value = stringResource(R.string.founder_name_value)
                        )
                        FounderDetailRow(
                            icon = Icons.Filled.Code,
                            label = stringResource(R.string.founder_role_label),
                            value = stringResource(R.string.founder_role_value)
                        )
                        FounderDetailRow(
                            icon = Icons.Filled.CalendarMonth,
                            label = stringResource(R.string.founder_date_label),
                            value = stringResource(R.string.founder_date_value)
                        )
                        FounderDetailRow(
                            icon = Icons.Filled.Verified,
                            label = stringResource(R.string.app_version_label),
                            value = "v${BuildConfig.VERSION_NAME}"
                        )
                        FounderDetailRow(
                            icon = Icons.Filled.Email,
                            label = stringResource(R.string.founder_email_label),
                            value = founderEmail
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = BoundaryGold.copy(alpha = 0.25f),
                    border = BorderStroke(1.5.dp, InkBlack.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = stringResource(R.string.founder_contact_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkBlack,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("founder_close_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            style = MaterialTheme.typography.labelLarge,
                            color = InkBlack
                        )
                    }

                    Button(
                        onClick = {
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$founderEmail")
                                putExtra(Intent.EXTRA_SUBJECT, "App / Website Inquiry - Doodle Cricket")
                            }
                            runCatching {
                                context.startActivity(mailIntent)
                            }.onFailure {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Founder Email", founderEmail))
                                Toast.makeText(
                                    context,
                                    "Email copied: $founderEmail",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchTurfDeep,
                            contentColor = ChalkWhite
                        ),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1.5f)
                            .minimumInteractiveComponentSize()
                            .testTag("founder_email_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.action_contact_email),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AudioSettingsDialog(
    soundEnabled: Boolean,
    commentaryEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onCommentaryChange: (Boolean) -> Unit,
    onSetAllAudio: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val allMuted = !soundEnabled && !commentaryEnabled

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .testTag("audio_settings_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = PaperCream,
            border = BorderStroke(3.dp, InkBlack),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ScoreboardSlate,
                    border = BorderStroke(2.dp, InkBlack)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (allMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = BoundaryGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.audio_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite
                        )
                    }
                }

                // Toggle 1: Game Sound Effects (bat hit, crowd cheer, stumps)
                AudioToggleCard(
                    icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    title = stringResource(R.string.audio_sound_effects_title),
                    subtitle = stringResource(R.string.audio_sound_effects_subtitle),
                    checked = soundEnabled,
                    onCheckedChange = onSoundChange,
                    testTag = "sound_effects_switch"
                )

                // Toggle 2: Comedy Commentary (4, 6 & milestone voice)
                AudioToggleCard(
                    icon = if (commentaryEnabled) Icons.Filled.RecordVoiceOver else Icons.Filled.VoiceOverOff,
                    title = stringResource(R.string.audio_commentary_title),
                    subtitle = stringResource(R.string.audio_commentary_subtitle),
                    checked = commentaryEnabled,
                    onCheckedChange = onCommentaryChange,
                    testTag = "commentary_switch"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSetAllAudio(allMuted) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1.25f)
                            .minimumInteractiveComponentSize()
                            .testTag("audio_toggle_all_button")
                    ) {
                        Text(
                            text = stringResource(if (allMuted) R.string.audio_enable_all else R.string.audio_mute_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (allMuted) PitchTurfDeep else WicketCrimson
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchTurfDeep,
                            contentColor = ChalkWhite
                        ),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("audio_close_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(16.dp),
        color = PaperWarm,
        border = BorderStroke(1.8.dp, InkBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (checked) BoundaryGold else ChalkWhite,
                border = BorderStroke(1.2.dp, InkBlack)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) InkBlack else InkMuted,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = InkBlack
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = InkMuted
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ChalkWhite,
                    checkedTrackColor = PitchTurfDeep,
                    uncheckedThumbColor = InkBlack,
                    uncheckedTrackColor = PaperCream
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun FounderDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = BoundaryGold,
            border = BorderStroke(1.2.dp, InkBlack)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkBlack,
                modifier = Modifier
                    .padding(6.dp)
                    .size(16.dp)
            )
        }
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = InkMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = InkBlack
            )
        }
    }
}

@Composable
private fun ScoringLegendItem(
    badge: String,
    label: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = color,
            border = BorderStroke(1.5.dp, InkBlack)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (color == BoundaryGold) InkBlack else ChalkWhite,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = InkBlack
        )
    }
}

@Composable
fun InningsOverOverlay(
    state: MatchUiState,
    onPlayAgain: () -> Unit,
    onChangeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("innings_over_card"),
            shape = RoundedCornerShape(24.dp),
            color = PaperCream.copy(alpha = 0.97f),
            border = BorderStroke(3.dp, InkBlack),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.innings_over_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = WicketCrimson
                )

                if (state.isNewBest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BoundaryGold,
                        border = BorderStroke(1.5.dp, InkBlack)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = InkBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.new_high_score_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkBlack
                            )
                        }
                    }
                }

                Text(
                    text = "${state.runs} / ${state.wickets}",
                    style = MaterialTheme.typography.displayLarge,
                    color = ScoreboardSlate
                )
                Text(
                    text = "in ${state.oversText} overs (${state.mode.label})",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkMuted
                )

                // Match Breakdown Grid
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PaperWarm,
                    border = BorderStroke(1.5.dp, InkBlack)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SummaryStat("6s", "${state.sixes}")
                        SummaryStat("4s", "${state.fours}")
                        SummaryStat("Dots", "${state.dots}")
                        SummaryStat("S/R", state.strikeRateText)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onChangeMode,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("change_mode_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_change_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = InkBlack
                        )
                    }

                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchTurfDeep,
                            contentColor = ChalkWhite
                        ),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1.4f)
                            .minimumInteractiveComponentSize()
                            .testTag("play_again_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.action_play_again),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GamePausedOverlay(
    state: MatchUiState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onChangeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .testTag("paused_overlay"),
            shape = RoundedCornerShape(24.dp),
            color = PaperCream.copy(alpha = 0.97f),
            border = BorderStroke(3.dp, InkBlack),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BoundaryGold,
                    border = BorderStroke(2.dp, InkBlack)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.game_paused_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkBlack
                        )
                    }
                }

                Text(
                    text = "${state.runs} / ${state.wickets}",
                    style = MaterialTheme.typography.displayLarge,
                    color = ScoreboardSlate
                )
                Text(
                    text = "Overs: ${state.oversText} (${state.mode.label})",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkMuted
                )

                Text(
                    text = stringResource(R.string.pause_match_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchTurfDeep,
                        contentColor = ChalkWhite
                    ),
                    border = BorderStroke(2.5.dp, InkBlack),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("resume_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.action_resume),
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onChangeMode,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pause_change_mode_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_change_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = InkBlack
                        )
                    }

                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pause_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.cd_restart_match),
                            style = MaterialTheme.typography.labelLarge,
                            color = InkBlack
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = InkBlack
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted
        )
    }
}
