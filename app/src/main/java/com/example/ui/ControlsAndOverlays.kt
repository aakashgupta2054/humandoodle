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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.ui.theme.InstagramAmber
import com.example.ui.theme.InstagramRose
import com.example.ui.theme.InstagramViolet
import com.example.ui.theme.NightSkyMid
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PitchTurfDeep
import com.example.ui.theme.PitchTurfLight
import com.example.ui.theme.ScoreboardSlate
import com.example.ui.theme.ScoreboardSlateElevated
import com.example.ui.theme.SixerOrange
import com.example.ui.theme.WicketCrimson

@Composable
fun SwingControlBar(
    state: MatchUiState,
    onSwingClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: androidx.compose.ui.unit.Dp = 74.dp,
    wrapWidth: Boolean = false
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

    Box(
        modifier = if (wrapWidth) modifier else modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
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
                defaultElevation = 8.dp,
                pressedElevation = 2.dp
            ),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .size(buttonSize)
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

                    // Same English Willow bat design held by the batsman, centered cleanly inside the circle
                    val batUnit = s / 72f
                    rotate(degrees = batKickAngle, pivot = Offset(cx, cy)) {
                        drawRealCricketBat(
                            pivotHand = Offset(cx, cy - 23.25f * batUnit),
                            batAngleDeg = 0f,
                            u = batUnit,
                            compact = false,
                            widthBoost = 1.45f
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StartMatchOverlay(
    state: MatchUiState,
    onSelectMode: (GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onTitleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val isUltraCompactWidth = maxWidth < 305.dp
        val isCompactWidth = maxWidth < 345.dp
        val isCompactHeight = maxHeight < 460.dp
        val isWide = maxWidth >= 520.dp
        val cardPadH = when {
            isUltraCompactWidth -> 12.dp
            isCompactWidth -> 16.dp
            else -> 22.dp
        }
        val cardPadV = if (isCompactHeight) 14.dp else 22.dp
        val cardGap = if (isCompactHeight) 10.dp else 15.dp

        Surface(
            modifier = Modifier
                .widthIn(max = if (isWide) 430.dp else 385.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = ScoreboardSlate.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.16f)),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = cardPadH, vertical = cardPadV),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardGap)
            ) {
                // Clean Stadium Header Row with Top-Right Version Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 8.dp else 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BoundaryGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BoundaryGold.copy(alpha = 0.45f)),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsCricket,
                            contentDescription = null,
                            tint = BoundaryGold,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.title_doodle_cricket).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (isCompactWidth) 13.5.sp else 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (isCompactWidth) 0.4.sp else 0.8.sp
                            ),
                            color = ChalkWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.subtitle_pick_mode),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp
                            ),
                            color = ChalkWhite.copy(alpha = 0.68f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ChalkWhite.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.14f)),
                        modifier = Modifier.testTag("start_version_badge")
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PitchTurfLight,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                // Sleek Segmented Mode Selector
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ChalkWhite.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.10f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            val selected = state.mode == mode
                            Surface(
                                onClick = { onSelectMode(mode) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BoundaryGold else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("mode_chip_${mode.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(
                                        vertical = 10.dp,
                                        horizontal = if (isCompactWidth) 2.dp else 4.dp
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = if (isCompactWidth) 11.sp else 12.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) InkBlack else ChalkWhite.copy(alpha = 0.80f),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle Best Score Line for Selected Mode
                if (state.bestScore > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = BoundaryGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Best Score: ${state.bestScore}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BoundaryGold
                        )
                    }
                }

                // Primary Emerald Turf CTA Button
                Button(
                    onClick = onStartMatch,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchTurfLight,
                        contentColor = InkBlack
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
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
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.action_play_ball),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isCompactWidth) 15.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Centered Developer Info CTA
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedButton(
                        onClick = onTitleClick,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ChalkWhite.copy(alpha = 0.08f),
                            contentColor = ChalkWhite
                        ),
                        border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.22f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("start_title_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.cd_app_info),
                            tint = BoundaryGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.action_about),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = if (isCompactWidth) 11.5.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp
                            ),
                            color = ChalkWhite.copy(alpha = 0.92f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
    val instagramUrl = stringResource(R.string.founder_instagram_url)
    val followInstagramCd = stringResource(R.string.cd_follow_instagram)

    val launchEmailAction: () -> Unit = {
        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$founderEmail")
            putExtra(Intent.EXTRA_SUBJECT, "App / Website Inquiry - Doodle Cricket 2")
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
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val isUltraCompactWidth = maxWidth < 310.dp
            val isCompactWidth = maxWidth < 350.dp
            val isCompactHeight = maxHeight < 500.dp
            val isWideDialog = maxWidth >= 520.dp
            val contentPadH = if (isCompactWidth) 15.dp else 22.dp
            val sectionGap = if (isCompactHeight) 11.dp else 14.dp

            Surface(
                modifier = Modifier
                    .widthIn(max = if (isWideDialog) 440.dp else 395.dp)
                    .fillMaxWidth()
                    .testTag("founder_info_dialog"),
                shape = RoundedCornerShape(28.dp),
                color = ScoreboardSlate.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.16f)),
                shadowElevation = 18.dp
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                NightSkyMid.copy(alpha = 0.88f),
                                ScoreboardSlate.copy(alpha = 0.98f)
                            )
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = if (isCompactHeight) 16.dp else 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(sectionGap)
                    ) {
                        // Stadium Flagship Accent Bar matching India Blue -> Turf Green -> Gold
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(IndiaBlue, PitchTurfLight, BoundaryGold)
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier.padding(horizontal = contentPadH),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                        ) {
                            // Stadium Developer Header Row with Dismiss Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = BoundaryGold.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, BoundaryGold.copy(alpha = 0.45f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsCricket,
                                        contentDescription = null,
                                        tint = BoundaryGold,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.founder_dialog_title).uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = if (isCompactWidth) 14.sp else 15.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = ChalkWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.founder_creator_tag),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = PitchTurfLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(ChalkWhite.copy(alpha = 0.08f))
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.action_close),
                                        tint = ChalkWhite.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Creator Profile Scorecard
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = ScoreboardSlateElevated.copy(alpha = 0.58f),
                                border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.12f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(if (isCompactWidth) 13.dp else 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (isCompactWidth) 42.dp else 48.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = listOf(BoundaryGold, SixerOrange)
                                                    )
                                                )
                                                .border(1.5.dp, ChalkWhite.copy(alpha = 0.65f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "AG",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = if (isCompactWidth) 14.sp else 16.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = InkBlack
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.founder_name_value),
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontSize = if (isCompactWidth) 15.sp else 16.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    ),
                                                    color = ChalkWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.Verified,
                                                    contentDescription = null,
                                                    tint = PitchTurfLight,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = "${stringResource(R.string.founder_name_label)} • ${stringResource(R.string.founder_role_value)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = if (isCompactWidth) 10.5.sp else 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = BoundaryGold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(ChalkWhite.copy(alpha = 0.10f))
                                    )

                                    FounderDetailRow(
                                        icon = Icons.Filled.CalendarMonth,
                                        iconTint = BoundaryGold,
                                        label = stringResource(R.string.founder_date_label),
                                        value = stringResource(R.string.founder_date_value),
                                        isCompactWidth = isCompactWidth
                                    )
                                    FounderDetailRow(
                                        icon = Icons.Filled.Email,
                                        iconTint = PitchTurfLight,
                                        label = stringResource(R.string.founder_email_label),
                                        value = founderEmail,
                                        isCompactWidth = isCompactWidth
                                    )
                                }
                            }

                            // Connect & Collaborate Section Header
                            Text(
                                text = stringResource(R.string.founder_connect_section).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = ChalkWhite.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                            )

                            // Clean Instagram Follow Card (no handle ID displayed)
                            Surface(
                                onClick = {
                                    val igIntent = Intent(Intent.ACTION_VIEW, Uri.parse(instagramUrl))
                                    runCatching {
                                        context.startActivity(igIntent)
                                    }.onFailure {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Instagram Profile", instagramUrl))
                                        Toast.makeText(
                                            context,
                                            "Instagram link copied",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = ScoreboardSlateElevated.copy(alpha = 0.70f),
                                border = BorderStroke(1.dp, InstagramRose.copy(alpha = 0.36f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .semantics { contentDescription = followInstagramCd }
                                    .testTag("founder_instagram_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (isCompactWidth) 12.dp else 14.dp,
                                            vertical = 11.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 10.dp else 12.dp)
                                ) {
                                    InstagramGlyphBadge(
                                        modifier = Modifier.size(if (isCompactWidth) 32.dp else 36.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.founder_instagram_label),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = if (isCompactWidth) 13.sp else 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = ChalkWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.founder_instagram_subtitle),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (isCompactWidth) 10.sp else 11.sp
                                            ),
                                            color = ChalkWhite.copy(alpha = 0.68f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(InstagramAmber, InstagramRose, InstagramViolet)
                                                )
                                            )
                                            .padding(
                                                horizontal = if (isCompactWidth) 12.dp else 15.dp,
                                                vertical = 7.dp
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_follow_instagram),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = if (isCompactWidth) 11.5.sp else 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.3.sp
                                            ),
                                            color = ChalkWhite,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Project Collaboration Callout Surface
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = IndiaBlue.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, IndiaBlue.copy(alpha = 0.34f))
                            ) {
                                Text(
                                    text = stringResource(R.string.founder_contact_note),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = if (isCompactWidth) 11.5.sp else 12.sp,
                                        lineHeight = 17.sp
                                    ),
                                    color = ChalkWhite.copy(alpha = 0.84f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                )
                            }

                            // Responsive Action Footer
                            if (isUltraCompactWidth) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = launchEmailAction,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PitchTurfLight,
                                            contentColor = InkBlack
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("founder_email_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = stringResource(R.string.action_contact_email),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onDismiss,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("founder_close_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_close),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = ChalkWhite,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDismiss,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("founder_close_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_close),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = ChalkWhite,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Button(
                                        onClick = launchEmailAction,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PitchTurfLight,
                                            contentColor = InkBlack
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1.65f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("founder_email_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.size(5.dp))
                                        Text(
                                            text = stringResource(R.string.action_contact_email),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val isUltraCompactWidth = maxWidth < 305.dp
            val isCompactWidth = maxWidth < 345.dp
            val isWideDialog = maxWidth >= 520.dp
            Surface(
                modifier = Modifier
                    .widthIn(max = if (isWideDialog) 440.dp else 400.dp)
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
                        .padding(if (isCompactWidth) 14.dp else 20.dp),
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
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isCompactWidth) 14.sp else 16.sp
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

                    if (isUltraCompactWidth) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PitchTurfDeep,
                                    contentColor = ChalkWhite
                                ),
                                border = BorderStroke(2.dp, InkBlack),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("audio_close_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_close),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            OutlinedButton(
                                onClick = { onSetAllAudio(allMuted) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(2.dp, InkBlack),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("audio_toggle_all_button")
                            ) {
                                Text(
                                    text = stringResource(if (allMuted) R.string.audio_enable_all else R.string.audio_mute_all),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                    color = if (allMuted) PitchTurfDeep else WicketCrimson,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSetAllAudio(allMuted) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(2.dp, InkBlack),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("audio_toggle_all_button")
                            ) {
                                Text(
                                    text = stringResource(if (allMuted) R.string.audio_enable_all else R.string.audio_mute_all),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = if (isCompactWidth) 12.sp else 13.sp
                                    ),
                                    color = if (allMuted) PitchTurfDeep else WicketCrimson,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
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
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("audio_close_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_close),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = if (isCompactWidth) 12.sp else 13.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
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
    iconTint: Color,
    label: String,
    value: String,
    isCompactWidth: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = iconTint.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, iconTint.copy(alpha = 0.28f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .padding(6.dp)
                    .size(16.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = ChalkWhite.copy(alpha = 0.60f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (isCompactWidth) 12.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InstagramGlyphBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val corner = CornerRadius(s * 0.28f, s * 0.28f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(InstagramAmber, InstagramRose, InstagramViolet),
                start = Offset(0f, s),
                end = Offset(s, 0f)
            ),
            cornerRadius = corner
        )
        val inset = s * 0.20f
        val innerSize = s - inset * 2f
        val strokeWidth = s * 0.085f
        drawRoundRect(
            color = ChalkWhite,
            topLeft = Offset(inset, inset),
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(s * 0.18f, s * 0.18f),
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = ChalkWhite,
            radius = s * 0.145f,
            center = Offset(s * 0.5f, s * 0.5f),
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = ChalkWhite,
            radius = s * 0.052f,
            center = Offset(s * 0.675f, s * 0.325f)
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
    BoxWithConstraints(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val isUltraCompactWidth = maxWidth < 305.dp
        val isCompactWidth = maxWidth < 345.dp
        val isCompactHeight = maxHeight < 460.dp
        val isWide = maxWidth >= 520.dp
        val cardPadH = when {
            isUltraCompactWidth -> 12.dp
            isCompactWidth -> 16.dp
            else -> 22.dp
        }
        val cardPadV = if (isCompactHeight) 14.dp else 22.dp

        Surface(
            modifier = Modifier
                .widthIn(max = if (isWide) 430.dp else 385.dp)
                .fillMaxWidth()
                .testTag("innings_over_card"),
            shape = RoundedCornerShape(28.dp),
            color = ScoreboardSlate.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.16f)),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = cardPadH, vertical = cardPadV),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
            ) {
                // Header: Title + Mode Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.innings_over_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isCompactWidth) 14.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = BoundaryGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ChalkWhite.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = state.mode.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ChalkWhite.copy(alpha = 0.85f),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (state.isNewBest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BoundaryGold
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = InkBlack,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.new_high_score_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = InkBlack
                            )
                        }
                    }
                }

                // Clean Unboxed Hero Score
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${state.runs} / ${state.wickets}",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (isCompactHeight || isCompactWidth) 36.sp else 46.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = ChalkWhite,
                        maxLines = 1
                    )
                    Text(
                        text = "${state.oversText} Overs  •  RR ${state.runRateText}  •  Best ${state.bestScore}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (isCompactWidth) 11.sp else 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = ChalkWhite.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Sleek Single-Row Glass Stat Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ChalkWhite.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.10f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (isCompactHeight) 9.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CleanInningsStat("6s", "${state.sixes}", SixerOrange, Modifier.weight(1f), isCompactWidth)
                        StatDivider()
                        CleanInningsStat("4s", "${state.fours}", FourEmerald, Modifier.weight(1f), isCompactWidth)
                        StatDivider()
                        CleanInningsStat("Dots", "${state.dots}", ChalkWhite.copy(alpha = 0.85f), Modifier.weight(1f), isCompactWidth)
                        StatDivider()
                        CleanInningsStat("S/R", state.strikeRateText, BoundaryGold, Modifier.weight(1f), isCompactWidth)
                    }
                }

                // Clean Responsive Action Row
                if (isUltraCompactWidth) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onPlayAgain,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PitchTurfLight,
                                contentColor = InkBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("play_again_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_play_again),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = onChangeMode,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("change_mode_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_change_mode),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onChangeMode,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 13.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("change_mode_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_change_mode),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Button(
                            onClick = onPlayAgain,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PitchTurfLight,
                                contentColor = InkBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 13.dp),
                            modifier = Modifier
                                .weight(1.55f)
                                .minimumInteractiveComponentSize()
                                .testTag("play_again_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_play_again),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanInningsStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    isCompactWidth: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isCompactWidth) 16.sp else 19.sp
            ),
            color = ChalkWhite,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = accent
        )
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(ChalkWhite.copy(alpha = 0.14f))
    )
}

@Composable
fun GamePausedOverlay(
    state: MatchUiState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onChangeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val isUltraCompactWidth = maxWidth < 305.dp
        val isCompactWidth = maxWidth < 345.dp
        val isCompactHeight = maxHeight < 460.dp
        val isWide = maxWidth >= 520.dp
        val cardPadH = when {
            isUltraCompactWidth -> 12.dp
            isCompactWidth -> 16.dp
            else -> 22.dp
        }
        val cardPadV = if (isCompactHeight) 14.dp else 22.dp

        Surface(
            modifier = Modifier
                .widthIn(max = if (isWide) 430.dp else 385.dp)
                .fillMaxWidth()
                .testTag("paused_overlay"),
            shape = RoundedCornerShape(28.dp),
            color = ScoreboardSlate.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, ChalkWhite.copy(alpha = 0.16f)),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = cardPadH, vertical = cardPadV),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = null,
                        tint = BoundaryGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.game_paused_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isCompactWidth) 14.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = BoundaryGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${state.runs} / ${state.wickets}",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (isCompactHeight || isCompactWidth) 34.sp else 42.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = ChalkWhite,
                        maxLines = 1
                    )
                    Text(
                        text = "${state.oversText} Overs  •  ${state.mode.label}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (isCompactWidth) 11.sp else 12.sp
                        ),
                        color = ChalkWhite.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchTurfLight,
                        contentColor = InkBlack
                    ),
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
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.action_resume),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isCompactWidth) 15.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (isUltraCompactWidth) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRestart,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("pause_restart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = ChalkWhite,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = stringResource(R.string.action_restart),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = onChangeMode,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("pause_change_mode_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_change_mode),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onChangeMode,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("pause_change_mode_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_change_mode),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = onRestart,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ChalkWhite.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("pause_restart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = ChalkWhite,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = stringResource(R.string.action_restart),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
