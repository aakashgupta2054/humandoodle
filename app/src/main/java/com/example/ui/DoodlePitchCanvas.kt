package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BallOutcome
import com.example.game.MatchUiState
import com.example.game.PlayPhase
import com.example.game.TimingFeedback
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CreaseChalk
import com.example.ui.theme.CricketBallHighlight
import com.example.ui.theme.CricketBallRed
import com.example.ui.theme.FielderBlue
import com.example.ui.theme.FourEmerald
import com.example.ui.theme.InkBlack
import com.example.ui.theme.NotebookGridBlue
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PitchClay
import com.example.ui.theme.PitchClayShadow
import com.example.ui.theme.PitchTurfDark
import com.example.ui.theme.PitchTurfDeep
import com.example.ui.theme.PitchTurfLight
import com.example.ui.theme.SixerOrange
import com.example.ui.theme.SkyBlueDoodle
import com.example.ui.theme.WicketCrimson
import com.example.ui.theme.WillowWood
import com.example.ui.theme.WillowWoodDark
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun DoodlePitchCanvas(
    state: MatchUiState,
    onPitchTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("pitch_canvas")
            .pointerInput(Unit) {
                detectTapGestures {
                    onPitchTap()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val horizonY = h * 0.23f
            val farCreaseY = h * 0.30f
            val nearCreaseY = h * 0.84f
            val stumpsY = h * 0.90f

            val farHalfW = w * 0.095f
            val nearHalfW = w * 0.28f

            // Helper: maps normalized pitch (x: -1..1, z: 0..1.05) to screen Offset
            fun projectPitch(lateralX: Float, z: Float): Offset {
                val clampedZ = z.coerceIn(-0.4f, 1.25f)
                val py = farCreaseY + (nearCreaseY - farCreaseY) * clampedZ
                val halfWidthAtZ = farHalfW + (nearHalfW - farHalfW) * clampedZ.coerceAtLeast(0.05f)
                val px = (w * 0.5f) + lateralX * halfWidthAtZ
                return Offset(px, py)
            }

            // 1. Sky + Notebook Sketchbook Background
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(SkyBlueDoodle, PaperCream),
                    startY = 0f,
                    endY = horizonY + 12f
                ),
                size = Size(w, horizonY + 12f)
            )

            // Faint sketchbook grid in sky
            val gridStep = 28.dp.toPx()
            var gx = 0f
            while (gx < w) {
                drawLine(
                    color = NotebookGridBlue.copy(alpha = 0.45f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, horizonY),
                    strokeWidth = 1.dp.toPx()
                )
                gx += gridStep
            }
            var gy = 0f
            while (gy < horizonY) {
                drawLine(
                    color = NotebookGridBlue.copy(alpha = 0.45f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1.dp.toPx()
                )
                gy += gridStep
            }

            // Doodle Clouds
            drawDoodleCloud(Offset(w * 0.18f, horizonY * 0.38f), w * 0.11f)
            drawDoodleCloud(Offset(w * 0.80f, horizonY * 0.32f), w * 0.13f)

            // 2. Outfield Grass with alternating mowed stripes
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(PitchTurfDark, PitchTurfLight, PitchTurfDeep),
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            // Subtle horizontal turf mowing bands
            val bandCount = 7
            val bandH = (h - horizonY) / bandCount
            for (i in 0 until bandCount) {
                if (i % 2 == 0) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.05f),
                        topLeft = Offset(0f, horizonY + i * bandH),
                        size = Size(w, bandH)
                    )
                }
            }

            // Horizon boundary fence & cheering doodle crowd silhouettes
            drawLine(
                color = InkBlack,
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 2.5.dp.toPx()
            )
            drawDoodleCrowd(
                width = w,
                horizonY = horizonY,
                cheering = state.crowdCheerTimer > 0f,
                cheerTimer = state.crowdCheerTimer
            )

            // Dashed white boundary rope curve across outfield
            val ropePath = Path().apply {
                moveTo(0f, h * 0.46f)
                quadraticTo(w * 0.5f, h * 0.25f, w, h * 0.46f)
            }
            drawPath(
                path = ropePath,
                color = CreaseChalk.copy(alpha = 0.85f),
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            )

            // 3. Perspective Clay Cricket Pitch
            val pitchPath = Path().apply {
                moveTo(w * 0.5f - farHalfW, farCreaseY)
                lineTo(w * 0.5f + farHalfW, farCreaseY)
                lineTo(w * 0.5f + nearHalfW, stumpsY + 26.dp.toPx())
                lineTo(w * 0.5f - nearHalfW, stumpsY + 26.dp.toPx())
                close()
            }
            drawPath(
                path = pitchPath,
                brush = Brush.verticalGradient(
                    colors = listOf(PitchClayShadow, PitchClay),
                    startY = farCreaseY,
                    endY = stumpsY
                )
            )
            drawPath(
                path = pitchPath,
                color = InkBlack,
                style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round)
            )

            // Crease lines (far bowling crease + near popping & bowling creases)
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - farHalfW * 1.12f, farCreaseY + 6.dp.toPx()),
                end = Offset(w * 0.5f + farHalfW * 1.12f, farCreaseY + 6.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - nearHalfW * 1.05f, nearCreaseY),
                end = Offset(w * 0.5f + nearHalfW * 1.05f, nearCreaseY),
                strokeWidth = 3.dp.toPx()
            )
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - nearHalfW * 1.08f, stumpsY),
                end = Offset(w * 0.5f + nearHalfW * 1.08f, stumpsY),
                strokeWidth = 2.5.dp.toPx()
            )

            // 4. Sweet-Spot Timing Ring at Batting Crease (z = 0.90f)
            val sweetSpotCenter = projectPitch(0f, 0.90f)
            val ringColor = when {
                state.ball.inHitZone && state.ball.sweetSpotProximity > 0.65f -> BoundaryGold
                state.ball.inHitZone -> FourEmerald
                else -> CreaseChalk.copy(alpha = 0.55f)
            }
            val ringRadiusX = nearHalfW * (0.44f + state.ball.sweetSpotProximity * 0.06f)
            val ringRadiusY = 18.dp.toPx()
            drawOval(
                color = ringColor.copy(alpha = if (state.ball.inHitZone) 0.25f else 0.08f),
                topLeft = Offset(sweetSpotCenter.x - ringRadiusX, sweetSpotCenter.y - ringRadiusY),
                size = Size(ringRadiusX * 2f, ringRadiusY * 2f)
            )
            drawOval(
                color = ringColor,
                topLeft = Offset(sweetSpotCenter.x - ringRadiusX, sweetSpotCenter.y - ringRadiusY),
                size = Size(ringRadiusX * 2f, ringRadiusY * 2f),
                style = Stroke(
                    width = if (state.ball.inHitZone) 3.dp.toPx() else 1.8.dp.toPx(),
                    pathEffect = if (state.ball.inHitZone) null else PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )

            // 5. Fielders Set Around the Outfield
            state.fielders.forEach { fielder ->
                val fPos = Offset(fielder.currentX * w, fielder.currentY * h)
                val fScale = (0.62f + 0.32f * ((fielder.currentY - 0.30f) / 0.55f)).coerceIn(0.60f, 0.95f)
                drawDoodleFielder(
                    baseCenter = fPos,
                    scale = fScale,
                    isChasing = fielder.isChasing,
                    isCelebrating = fielder.isCelebrating,
                    animSeed = state.hitTrajectory.progress + fielder.id * 0.37f
                )
            }

            // 6. Far-End Stumps, Non-Striker & Animated Doodle Bowler
            drawStumps(
                center = Offset(w * 0.5f, farCreaseY),
                scale = 0.42f,
                shatterProgress = 0f
            )
            drawDoodleBowler(
                baseCenter = Offset(w * 0.5f - farHalfW * 0.55f, farCreaseY - 4.dp.toPx()),
                runUpProgress = state.bowlerRunUpProgress,
                isBallInFlight = state.phase == PlayPhase.BALL_IN_FLIGHT
            )
            if (!state.runningState.active) {
                // Non-striker standing ready at the far crease
                val nonStrikerPos = projectPitch(0.56f, 0.06f)
                drawRunningBatsman(
                    baseCenter = nonStrikerPos,
                    scale = 0.50f,
                    stridePhase = 0f,
                    isRunning = false
                )
            }

            // 6. Ball Bounce Marker & Incoming Ball in Flight
            if (state.ball.isVisible) {
                val p = state.ball.progress
                val groundPos = projectPitch(state.ball.lateralX, p)
                val perspectiveScale = (0.48f + 0.85f * p.coerceIn(0f, 1.1f))
                val ballRadius = 8.5.dp.toPx() * perspectiveScale
                val liftPx = state.ball.heightY * 115.dp.toPx() * perspectiveScale

                // Ground shadow
                drawOval(
                    color = InkBlack.copy(alpha = (0.28f - state.ball.heightY * 0.2f).coerceIn(0.08f, 0.28f)),
                    topLeft = Offset(groundPos.x - ballRadius * 0.9f, groundPos.y - ballRadius * 0.35f),
                    size = Size(ballRadius * 1.8f, ballRadius * 0.7f)
                )

                // Ball body
                val ballCenter = Offset(groundPos.x, groundPos.y - liftPx)
                drawCricketBall(
                    center = ballCenter,
                    radius = ballRadius,
                    rotationDeg = state.ball.spinRotationDeg
                )
            }

            // 7. Hit Ball Flight Arc (when batsman strikes it!)
            if (state.hitTrajectory.active) {
                val ht = state.hitTrajectory
                val t = ht.progress
                val curX = ht.startX + (ht.endX - ht.startX) * t
                val curZ = ht.startZ + (ht.endZ - ht.startZ) * t
                val curPos = projectPitch(curX, curZ)
                val arcHeight = 4f * ht.peakHeight * t * (1f - t) * 260.dp.toPx()
                val scale = (1.15f - 0.65f * t).coerceIn(0.35f, 1.15f)
                val ballRadius = 9.dp.toPx() * scale

                // Trail behind hit ball
                val startScreen = projectPitch(ht.startX, ht.startZ)
                drawLine(
                    color = if (ht.isSix) SixerOrange.copy(alpha = 0.7f) else BoundaryGold.copy(alpha = 0.7f),
                    start = startScreen,
                    end = Offset(curPos.x, curPos.y - arcHeight),
                    strokeWidth = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

                // Shadow on grass
                drawOval(
                    color = InkBlack.copy(alpha = 0.18f),
                    topLeft = Offset(curPos.x - ballRadius * 0.8f, curPos.y - ballRadius * 0.3f),
                    size = Size(ballRadius * 1.6f, ballRadius * 0.6f)
                )

                drawCricketBall(
                    center = Offset(curPos.x, curPos.y - arcHeight),
                    radius = ballRadius,
                    rotationDeg = t * 1080f
                )
            }

            // 8. Near-End Stumps (with Bowled shatter physics)
            drawStumps(
                center = Offset(w * 0.5f, stumpsY),
                scale = 1.0f,
                shatterProgress = state.stumpShatterProgress
            )

            // 9. Animated Doodle Batsman (or Both Batsmen Running Between Wickets!)
            if (state.runningState.active) {
                val r = state.runningState
                val strikerPos = projectPitch(-0.56f, r.strikerZ)
                val strikerScale = (0.50f + 0.50f * r.strikerZ).coerceIn(0.48f, 1.0f)
                drawRunningBatsman(
                    baseCenter = strikerPos,
                    scale = strikerScale,
                    stridePhase = r.progress * r.totalRuns * 4f,
                    isRunning = true
                )

                val nonStrikerPos = projectPitch(0.56f, r.nonStrikerZ)
                val nonStrikerScale = (0.50f + 0.50f * r.nonStrikerZ).coerceIn(0.48f, 1.0f)
                drawRunningBatsman(
                    baseCenter = nonStrikerPos,
                    scale = nonStrikerScale,
                    stridePhase = r.progress * r.totalRuns * 4f + 0.5f,
                    isRunning = true
                )
            } else {
                drawDoodleBatsman(
                    creaseCenter = Offset(w * 0.5f - nearHalfW * 0.58f, nearCreaseY + 6.dp.toPx()),
                    swingProgress = state.batSwingProgress,
                    isSwinging = state.isSwinging,
                    isOut = state.phase == PlayPhase.WICKET_SHATTER
                )
            }

            // 10. Celebration Confetti Particles
            val particleColors = listOf(
                BoundaryGold,
                SixerOrange,
                FourEmerald,
                CricketBallRed,
                SkyBlueDoodle
            )
            state.particles.forEach { particle ->
                drawCircle(
                    color = particleColors[particle.colorIndex % particleColors.size],
                    radius = particle.sizeDp.dp.toPx() * 0.5f,
                    center = Offset(particle.x * w, particle.y * h)
                )
                drawCircle(
                    color = InkBlack,
                    radius = particle.sizeDp.dp.toPx() * 0.5f,
                    center = Offset(particle.x * w, particle.y * h),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Audience Loud Shout Bubble in the Stands on 4s & 6s
        AnimatedVisibility(
            visible = state.crowdCheerTimer > 0f && state.crowdShoutText.isNotEmpty(),
            enter = fadeIn() + scaleIn(spring(dampingRatio = 0.55f)),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BoundaryGold,
                border = BorderStroke(2.dp, InkBlack),
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("crowd_shout_badge")
            ) {
                Text(
                    text = state.crowdShoutText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = InkBlack,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Expressive Comic Outcome / Timing Callout Banner
        AnimatedVisibility(
            visible = state.calloutBanner.isNotEmpty() &&
                state.phase != PlayPhase.READY_TO_START &&
                state.phase != PlayPhase.INNINGS_OVER,
            enter = fadeIn() + scaleIn(spring(dampingRatio = 0.6f)),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
        ) {
            val badgeBg = when (state.lastOutcome) {
                BallOutcome.SIX -> SixerOrange
                BallOutcome.FOUR -> FourEmerald
                BallOutcome.BOWLED, BallOutcome.CAUGHT -> WicketCrimson
                else -> when (state.timingFeedback) {
                    TimingFeedback.TOO_EARLY, TimingFeedback.TOO_LATE -> WicketCrimson
                    TimingFeedback.MISSED -> WicketCrimson
                    else -> BoundaryGold
                }
            }
            val textColor = when (badgeBg) {
                BoundaryGold -> InkBlack
                else -> ChalkWhite
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = badgeBg,
                border = BorderStroke(2.5.dp, InkBlack),
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("callout_banner")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.calloutBanner,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                        color = textColor
                    )
                    if (state.timingFeedback != TimingFeedback.NONE &&
                        state.timingFeedback.label != state.calloutBanner
                    ) {
                        Text(
                            text = state.timingFeedback.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDoodleCloud(center: Offset, radius: Float) {
    val strokeW = 1.8.dp.toPx()
    drawCircle(ChalkWhite, radius * 0.55f, Offset(center.x - radius * 0.45f, center.y + radius * 0.1f))
    drawCircle(ChalkWhite, radius * 0.72f, Offset(center.x, center.y - radius * 0.08f))
    drawCircle(ChalkWhite, radius * 0.52f, Offset(center.x + radius * 0.48f, center.y + radius * 0.12f))
    drawOval(
        color = ChalkWhite,
        topLeft = Offset(center.x - radius * 0.85f, center.y),
        size = Size(radius * 1.7f, radius * 0.6f)
    )
    drawArc(
        color = InkBlack.copy(alpha = 0.35f),
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.8f),
        size = Size(radius * 1.44f, radius * 1.2f),
        style = Stroke(width = strokeW, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawDoodleCrowd(
    width: Float,
    horizonY: Float,
    cheering: Boolean,
    cheerTimer: Float
) {
    val step = 20.dp.toPx()
    val colors = listOf(SixerOrange, BoundaryGold, FourEmerald, CricketBallRed, PaperCream)
    var x = 10.dp.toPx()
    var i = 0
    while (x < width - 10.dp.toPx()) {
        val jumpOffset = if (cheering) {
            -abs(sin(cheerTimer * 18f + i * 0.9f)) * 10.dp.toPx()
        } else {
            0f
        }
        val headY = horizonY - 12.dp.toPx() + jumpOffset
        val shirtColor = colors[i % colors.size]

        // Little doodle spectator body + head
        drawLine(
            color = shirtColor,
            start = Offset(x, horizonY),
            end = Offset(x, headY + 4.dp.toPx()),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = InkBlack,
            radius = 3.5.dp.toPx(),
            center = Offset(x, headY)
        )
        if (cheering) {
            val wave = sin(cheerTimer * 24f + i) * 3.dp.toPx()
            drawLine(
                color = InkBlack,
                start = Offset(x, headY + 5.dp.toPx()),
                end = Offset(x - 6.dp.toPx(), headY - 4.dp.toPx() + wave),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = InkBlack,
                start = Offset(x, headY + 5.dp.toPx()),
                end = Offset(x + 6.dp.toPx(), headY - 4.dp.toPx() - wave),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        x += step
        i++
    }
}

private fun DrawScope.drawDoodleFielder(
    baseCenter: Offset,
    scale: Float,
    isChasing: Boolean,
    isCelebrating: Boolean,
    animSeed: Float
) {
    val cx = baseCenter.x
    val hop = if (isChasing || isCelebrating) abs(sin(animSeed * PI.toFloat() * 5f)) * 5.dp.toPx() * scale else 0f
    val cy = baseCenter.y - hop
    val strokeW = 2.4.dp.toPx() * scale

    // Ground shadow
    drawOval(
        color = InkBlack.copy(alpha = 0.20f),
        topLeft = Offset(cx - 8.dp.toPx() * scale, baseCenter.y - 2.dp.toPx() * scale),
        size = Size(16.dp.toPx() * scale, 5.dp.toPx() * scale)
    )

    // Legs (sprinting stride when chasing!)
    val stride = if (isChasing) sin(animSeed * PI.toFloat() * 6f) * 7.dp.toPx() * scale else 3.5.dp.toPx() * scale
    drawLine(InkBlack, Offset(cx, cy - 11.dp.toPx() * scale), Offset(cx - stride, cy), strokeW, StrokeCap.Round)
    drawLine(InkBlack, Offset(cx, cy - 11.dp.toPx() * scale), Offset(cx + stride, cy), strokeW, StrokeCap.Round)

    // Jersey (blue-slate opponent team color)
    drawLine(
        color = FielderBlue,
        start = Offset(cx, cy - 11.dp.toPx() * scale),
        end = Offset(cx, cy - 24.dp.toPx() * scale),
        strokeWidth = 7.5.dp.toPx() * scale,
        cap = StrokeCap.Round
    )

    // Arms (raised in triumph if catching, or running swing if chasing, else ready stance)
    val armRaise = if (isCelebrating) -11.dp.toPx() * scale else if (isChasing) -4.dp.toPx() * scale else 4.dp.toPx() * scale
    drawLine(
        color = InkBlack,
        start = Offset(cx - 3.dp.toPx() * scale, cy - 22.dp.toPx() * scale),
        end = Offset(cx - 9.dp.toPx() * scale, cy - 22.dp.toPx() * scale + armRaise),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = InkBlack,
        start = Offset(cx + 3.dp.toPx() * scale, cy - 22.dp.toPx() * scale),
        end = Offset(cx + 9.dp.toPx() * scale, cy - 22.dp.toPx() * scale + armRaise),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )

    // Head + Fielding Cap
    val headCenter = Offset(cx, cy - 30.dp.toPx() * scale)
    drawCircle(ChalkWhite, 5.2.dp.toPx() * scale, headCenter)
    drawCircle(InkBlack, 5.2.dp.toPx() * scale, headCenter, style = Stroke(width = 1.6.dp.toPx() * scale))
    drawArc(
        color = FielderBlue,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 5.6.dp.toPx() * scale, headCenter.y - 5.6.dp.toPx() * scale),
        size = Size(11.2.dp.toPx() * scale, 6.dp.toPx() * scale)
    )
}

private fun DrawScope.drawRunningBatsman(
    baseCenter: Offset,
    scale: Float,
    stridePhase: Float,
    isRunning: Boolean
) {
    val bx = baseCenter.x
    val hop = if (isRunning) abs(sin(stridePhase * PI.toFloat())) * 6.dp.toPx() * scale else 0f
    val by = baseCenter.y - hop
    val strokeW = 2.8.dp.toPx() * scale

    // Shadow
    drawOval(
        color = InkBlack.copy(alpha = 0.22f),
        topLeft = Offset(bx - 10.dp.toPx() * scale, baseCenter.y - 2.dp.toPx() * scale),
        size = Size(20.dp.toPx() * scale, 6.dp.toPx() * scale)
    )

    // Sprinting padded legs
    val stride = if (isRunning) sin(stridePhase * PI.toFloat()) * 10.dp.toPx() * scale else 4.dp.toPx() * scale
    drawLine(ChalkWhite, Offset(bx - 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx - stride, by), strokeW * 1.4f, StrokeCap.Round)
    drawLine(InkBlack, Offset(bx - 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx - stride, by), strokeW * 0.7f, StrokeCap.Round)
    drawLine(ChalkWhite, Offset(bx + 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx + stride, by), strokeW * 1.4f, StrokeCap.Round)
    drawLine(InkBlack, Offset(bx + 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx + stride, by), strokeW * 0.7f, StrokeCap.Round)

    // Jersey
    drawRoundRect(
        color = FourEmerald,
        topLeft = Offset(bx - 9.dp.toPx() * scale, by - 40.dp.toPx() * scale),
        size = Size(18.dp.toPx() * scale, 24.dp.toPx() * scale),
        cornerRadius = CornerRadius(6.dp.toPx() * scale)
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(bx - 9.dp.toPx() * scale, by - 40.dp.toPx() * scale),
        size = Size(18.dp.toPx() * scale, 24.dp.toPx() * scale),
        cornerRadius = CornerRadius(6.dp.toPx() * scale),
        style = Stroke(width = 2.dp.toPx() * scale)
    )

    // Helmet
    val headCenter = Offset(bx, by - 49.dp.toPx() * scale)
    drawCircle(ChalkWhite, 8.dp.toPx() * scale, headCenter)
    drawCircle(InkBlack, 8.dp.toPx() * scale, headCenter, style = Stroke(width = 1.8.dp.toPx() * scale))
    drawArc(
        color = PitchTurfDeep,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 8.5.dp.toPx() * scale, headCenter.y - 8.5.dp.toPx() * scale),
        size = Size(17.dp.toPx() * scale, 13.dp.toPx() * scale)
    )

    // Bat held forward while running!
    val batAngle = if (isRunning) -35f else 15f
    val pivot = Offset(bx + 6.dp.toPx() * scale, by - 28.dp.toPx() * scale)
    rotate(degrees = batAngle, pivot = pivot) {
        drawRoundRect(
            color = WillowWood,
            topLeft = Offset(pivot.x, pivot.y),
            size = Size(7.dp.toPx() * scale, 26.dp.toPx() * scale),
            cornerRadius = CornerRadius(3.dp.toPx() * scale)
        )
        drawRoundRect(
            color = InkBlack,
            topLeft = Offset(pivot.x, pivot.y),
            size = Size(7.dp.toPx() * scale, 26.dp.toPx() * scale),
            cornerRadius = CornerRadius(3.dp.toPx() * scale),
            style = Stroke(width = 1.5.dp.toPx() * scale)
        )
    }
}

private fun DrawScope.drawCricketBall(center: Offset, radius: Float, rotationDeg: Float) {
    drawCircle(
        color = CricketBallRed,
        radius = radius,
        center = center
    )
    // Specular shine highlight
    drawCircle(
        color = CricketBallHighlight,
        radius = radius * 0.34f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
    )
    // Rotating stitched seam
    rotate(degrees = rotationDeg, pivot = center) {
        drawLine(
            color = ChalkWhite,
            start = Offset(center.x - radius * 0.72f, center.y),
            end = Offset(center.x + radius * 0.72f, center.y),
            strokeWidth = (radius * 0.18f).coerceAtLeast(1.5f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f),
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = InkBlack,
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.16f).coerceAtLeast(1.5f))
    )
}

private fun DrawScope.drawStumps(
    center: Offset,
    scale: Float,
    shatterProgress: Float
) {
    val stumpSpacing = 12.dp.toPx() * scale
    val stumpHeight = 46.dp.toPx() * scale
    val stumpWidth = 4.5.dp.toPx() * scale

    val offsets = listOf(-stumpSpacing, 0f, stumpSpacing)
    val shatterAngles = listOf(-48f, 18f, 56f)
    val shatterPushX = listOf(-26.dp.toPx(), 6.dp.toPx(), 32.dp.toPx())
    val shatterPushY = listOf(-12.dp.toPx(), -22.dp.toPx(), -8.dp.toPx())

    offsets.forEachIndexed { idx, dx ->
        val progress = shatterProgress.coerceIn(0f, 1f)
        val cx = center.x + dx + shatterPushX[idx] * progress
        val cy = center.y + shatterPushY[idx] * progress + (progress * progress * 16.dp.toPx())
        val angle = shatterAngles[idx] * progress

        rotate(degrees = angle, pivot = Offset(cx, cy)) {
            drawRoundRect(
                color = WillowWood,
                topLeft = Offset(cx - stumpWidth / 2f, cy - stumpHeight),
                size = Size(stumpWidth, stumpHeight),
                cornerRadius = CornerRadius(2.dp.toPx() * scale)
            )
            drawRoundRect(
                color = InkBlack,
                topLeft = Offset(cx - stumpWidth / 2f, cy - stumpHeight),
                size = Size(stumpWidth, stumpHeight),
                cornerRadius = CornerRadius(2.dp.toPx() * scale),
                style = Stroke(width = 1.6.dp.toPx() * scale)
            )
        }
    }

    // Bails on top (fly off during shatter!)
    val bailLift = -38.dp.toPx() * sin(shatterProgress * PI.toFloat())
    val bailSpread = 24.dp.toPx() * shatterProgress
    val bailY = center.y - stumpHeight - 2.dp.toPx() * scale + bailLift
    drawLine(
        color = WillowWoodDark,
        start = Offset(center.x - stumpSpacing - bailSpread, bailY),
        end = Offset(center.x - 1.dp.toPx() * scale - bailSpread, bailY),
        strokeWidth = 3.dp.toPx() * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = WillowWoodDark,
        start = Offset(center.x + 1.dp.toPx() * scale + bailSpread, bailY),
        end = Offset(center.x + stumpSpacing + bailSpread, bailY),
        strokeWidth = 3.dp.toPx() * scale,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawDoodleBowler(
    baseCenter: Offset,
    runUpProgress: Float,
    isBallInFlight: Boolean
) {
    val hop = if (!isBallInFlight) abs(sin(runUpProgress * PI.toFloat() * 4f)) * 7.dp.toPx() else 0f
    val approachY = baseCenter.y - (1f - runUpProgress) * 18.dp.toPx() - hop
    val cx = baseCenter.x
    val strokeW = 2.6.dp.toPx()

    // Legs
    val stride = if (!isBallInFlight) sin(runUpProgress * PI.toFloat() * 4f) * 8.dp.toPx() else 5.dp.toPx()
    drawLine(InkBlack, Offset(cx, approachY - 12.dp.toPx()), Offset(cx - 5.dp.toPx() + stride, approachY), strokeW, StrokeCap.Round)
    drawLine(InkBlack, Offset(cx, approachY - 12.dp.toPx()), Offset(cx + 5.dp.toPx() - stride, approachY), strokeW, StrokeCap.Round)

    // Jersey torso
    drawLine(
        color = WicketCrimson,
        start = Offset(cx, approachY - 12.dp.toPx()),
        end = Offset(cx, approachY - 26.dp.toPx()),
        strokeWidth = 7.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Bowling arm windmill
    val armAngle = if (!isBallInFlight) runUpProgress * 320f else 330f
    rotate(degrees = armAngle, pivot = Offset(cx + 3.dp.toPx(), approachY - 24.dp.toPx())) {
        drawLine(
            color = InkBlack,
            start = Offset(cx + 3.dp.toPx(), approachY - 24.dp.toPx()),
            end = Offset(cx + 3.dp.toPx(), approachY - 38.dp.toPx()),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }

    // Head + Cap
    drawCircle(ChalkWhite, 5.5.dp.toPx(), Offset(cx, approachY - 32.dp.toPx()))
    drawCircle(InkBlack, 5.5.dp.toPx(), Offset(cx, approachY - 32.dp.toPx()), style = Stroke(width = 1.8.dp.toPx()))
    drawArc(
        color = WicketCrimson,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - 6.dp.toPx(), approachY - 38.dp.toPx()),
        size = Size(12.dp.toPx(), 7.dp.toPx())
    )
}

private fun DrawScope.drawDoodleBatsman(
    creaseCenter: Offset,
    swingProgress: Float,
    isSwinging: Boolean,
    isOut: Boolean
) {
    val bx = creaseCenter.x
    val by = creaseCenter.y
    val inkW = 3.5.dp.toPx()

    // Batting Pads (White with ink outline)
    drawRoundRect(
        color = ChalkWhite,
        topLeft = Offset(bx - 12.dp.toPx(), by - 36.dp.toPx()),
        size = Size(9.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(bx - 12.dp.toPx(), by - 36.dp.toPx()),
        size = Size(9.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )
    drawRoundRect(
        color = ChalkWhite,
        topLeft = Offset(bx + 1.dp.toPx(), by - 36.dp.toPx()),
        size = Size(9.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(bx + 1.dp.toPx(), by - 36.dp.toPx()),
        size = Size(9.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )

    // Jersey Torso (vibrant PitchTurfDeep / BoundaryGold)
    drawRoundRect(
        color = FourEmerald,
        topLeft = Offset(bx - 14.dp.toPx(), by - 68.dp.toPx()),
        size = Size(26.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx())
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(bx - 14.dp.toPx(), by - 68.dp.toPx()),
        size = Size(26.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx()),
        style = Stroke(width = 2.4.dp.toPx())
    )

    // Helmet + Grille
    val headCenter = Offset(bx - 1.dp.toPx(), by - 82.dp.toPx())
    drawCircle(ChalkWhite, 12.dp.toPx(), headCenter)
    drawCircle(InkBlack, 12.dp.toPx(), headCenter, style = Stroke(width = 2.2.dp.toPx()))
    drawArc(
        color = PitchTurfDeep,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 13.dp.toPx(), headCenter.y - 13.dp.toPx()),
        size = Size(26.dp.toPx(), 20.dp.toPx())
    )
    // Helmet peak
    drawLine(
        color = InkBlack,
        start = Offset(headCenter.x + 2.dp.toPx(), headCenter.y - 2.dp.toPx()),
        end = Offset(headCenter.x + 15.dp.toPx(), headCenter.y),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Bat Swing Motion Arc!
    val batPivot = Offset(bx + 8.dp.toPx(), by - 48.dp.toPx())
    val batAngle = when {
        isOut -> 55f
        isSwinging -> {
            // Sweeps dynamically from back-lift (-50 deg) through drive (+110 deg)
            val ease = sin(swingProgress * PI.toFloat())
            -45f + ease * 145f
        }
        else -> 22f // Ready batting stance tapping near crease
    }

    if (isSwinging && swingProgress in 0.15f..0.85f) {
        drawArc(
            color = BoundaryGold.copy(alpha = 0.55f),
            startAngle = -55f,
            sweepAngle = 135f,
            useCenter = false,
            topLeft = Offset(batPivot.x - 42.dp.toPx(), batPivot.y - 22.dp.toPx()),
            size = Size(88.dp.toPx(), 78.dp.toPx()),
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Cricket Bat + Batting Gloves
    rotate(degrees = batAngle, pivot = batPivot) {
        // Bat handle
        drawLine(
            color = InkBlack,
            start = batPivot,
            end = Offset(batPivot.x + 4.dp.toPx(), batPivot.y + 16.dp.toPx()),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Willow blade
        drawRoundRect(
            color = WillowWood,
            topLeft = Offset(batPivot.x - 2.dp.toPx(), batPivot.y + 14.dp.toPx()),
            size = Size(13.dp.toPx(), 42.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = InkBlack,
            topLeft = Offset(batPivot.x - 2.dp.toPx(), batPivot.y + 14.dp.toPx()),
            size = Size(13.dp.toPx(), 42.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
    }

    // Batting hands / gloves
    drawCircle(BoundaryGold, 5.dp.toPx(), batPivot)
    drawCircle(InkBlack, 5.dp.toPx(), batPivot, style = Stroke(width = 1.8.dp.toPx()))
    // Front arm
    drawLine(
        color = InkBlack,
        start = Offset(bx + 8.dp.toPx(), by - 60.dp.toPx()),
        end = batPivot,
        strokeWidth = inkW,
        cap = StrokeCap.Round
    )
}
