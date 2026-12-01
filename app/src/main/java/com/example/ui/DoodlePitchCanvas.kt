package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BallOutcome
import com.example.game.MatchUiState
import com.example.game.PlayPhase
import com.example.game.TimingFeedback
import com.example.ui.theme.AustraliaGold
import com.example.ui.theme.AustraliaGreen
import com.example.ui.theme.AustraliaGreenDark
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CreaseChalk
import com.example.ui.theme.CricketBallHighlight
import com.example.ui.theme.CricketBallRed
import com.example.ui.theme.FloodlightGlow
import com.example.ui.theme.FourEmerald
import com.example.ui.theme.IndiaBlue
import com.example.ui.theme.IndiaBlueDark
import com.example.ui.theme.IndiaGreen
import com.example.ui.theme.IndiaSaffron
import com.example.ui.theme.InkBlack
import com.example.ui.theme.NightSkyHorizon
import com.example.ui.theme.NightSkyMid
import com.example.ui.theme.NightSkyTop
import com.example.ui.theme.NotebookGridBlue
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PitchClay
import com.example.ui.theme.PitchClayShadow
import com.example.ui.theme.PitchTurfDark
import com.example.ui.theme.PitchTurfDeep
import com.example.ui.theme.PitchTurfLight
import com.example.ui.theme.ScoreboardSlate
import com.example.ui.theme.SixerOrange
import com.example.ui.theme.SkinCream
import com.example.ui.theme.SkyBlueDoodle
import com.example.ui.theme.StadiumBenchPlank
import com.example.ui.theme.StadiumBenchSeat
import com.example.ui.theme.StadiumSkyTop
import com.example.ui.theme.StadiumStandsBottom
import com.example.ui.theme.StadiumStandsTop
import com.example.ui.theme.StadiumTierStep
import com.example.ui.theme.WicketCrimson
import com.example.ui.theme.WillowWood
import com.example.ui.theme.WillowWoodDark
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class TapRipple(
    val center: Offset,
    val startNanos: Long
)

@Composable
fun DoodlePitchCanvas(
    state: MatchUiState,
    onPitchTap: () -> Unit,
    modifier: Modifier = Modifier,
    bannerTopPadding: Dp = 170.dp,
    minStadiumRoofDp: Dp = 224.dp
) {
    val tapRipples = remember { mutableStateListOf<TapRipple>() }
    var frameNanos by remember { mutableLongStateOf(0L) }
    val nightFactor by animateFloatAsState(
        targetValue = if (state.isNightTime) 1f else 0f,
        animationSpec = tween(durationMillis = 1100),
        label = "day_night_transition"
    )

    LaunchedEffect(tapRipples.size) {
        while (tapRipples.isNotEmpty()) {
            withFrameNanos { now ->
                frameNanos = now
                tapRipples.removeAll { (now - it.startNanos) > 380_000_000L }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("pitch_canvas")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    tapRipples.add(TapRipple(down.position, System.nanoTime()))
                    onPitchTap()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val stadiumRoofY = maxOf(h * 0.28f, minStadiumRoofDp.toPx()).coerceAtMost(h * 0.37f)
            val horizonY = (stadiumRoofY + h * 0.11f).coerceAtMost(h * 0.47f)
            val farCreaseY = horizonY + h * 0.045f
            val nearCreaseY = h * 0.78f
            val stumpsY = h * 0.83f

            val farHalfW = w * 0.09f
            val nearHalfW = w * 0.27f

            fun projectPitch(lateralX: Float, z: Float): Offset {
                val clampedZ = z.coerceIn(-0.4f, 1.25f)
                val py = farCreaseY + (nearCreaseY - farCreaseY) * clampedZ
                val halfWidthAtZ = farHalfW + (nearHalfW - farHalfW) * clampedZ.coerceAtLeast(0.05f)
                val px = (w * 0.5f) + lateralX * halfWidthAtZ
                return Offset(px, py)
            }

            // 1. Stadium Sky (Day <-> Night every 50 runs) & Subtle Sketchbook Grid
            val skyTopColor = lerp(StadiumSkyTop, NightSkyTop, nightFactor)
            val skyMidColor = lerp(SkyBlueDoodle, NightSkyMid, nightFactor)
            val skyBottomColor = lerp(PaperCream, NightSkyHorizon, nightFactor)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(skyTopColor, skyMidColor, skyBottomColor),
                    startY = 0f,
                    endY = horizonY
                ),
                size = Size(w, horizonY)
            )

            val gridStep = 28.dp.toPx()
            val gridAlpha = 0.28f * (1f - nightFactor * 0.68f)
            var gx = 0f
            while (gx < w) {
                drawLine(
                    color = NotebookGridBlue.copy(alpha = gridAlpha),
                    start = Offset(gx, 0f),
                    end = Offset(gx, stadiumRoofY),
                    strokeWidth = 1.dp.toPx()
                )
                gx += gridStep
            }

            if (nightFactor > 0.05f) {
                drawNightStars(
                    w = w,
                    maxSkyY = stadiumRoofY,
                    alpha = nightFactor
                )
            }

            // Visible open sky band between scoreboard header and stadium roof
            val skySafeTopY = (bannerTopPadding.toPx() - 24.dp.toPx()).coerceAtLeast(h * 0.08f)
            val cloudY = ((skySafeTopY + stadiumRoofY) * 0.48f)
                .coerceIn(h * 0.12f, (stadiumRoofY - 16.dp.toPx()).coerceAtLeast(h * 0.12f))

            // Doodle Clouds & Stadium Floodlight Towers (lights turn ON at night!)
            val leftTowerBase = Offset(w * 0.08f, stadiumRoofY + 6.dp.toPx())
            val rightTowerBase = Offset(w * 0.92f, stadiumRoofY + 6.dp.toPx())
            drawDoodleCloud(
                center = Offset(w * 0.22f, cloudY),
                radius = w * 0.085f,
                nightFactor = nightFactor
            )
            drawDoodleCloud(
                center = Offset(w * 0.77f, (cloudY + 4.dp.toPx()).coerceAtMost(stadiumRoofY - 12.dp.toPx())),
                radius = w * 0.095f,
                nightFactor = nightFactor
            )
            drawStadiumFloodlight(base = leftTowerBase, w = w, h = h, lightOnFactor = nightFactor)
            drawStadiumFloodlight(base = rightTowerBase, w = w, h = h, lightOnFactor = nightFactor)

            // Sky Celebration Fireworks & Sparkles (both sides on 4, 6, 50 & 100!) drawn cleanly in the sky above the stadium
            if (state.particles.isNotEmpty()) {
                drawSkyFireworkSparkles(
                    particles = state.particles,
                    w = w,
                    h = h,
                    minSkyY = skySafeTopY,
                    maxSkyY = stadiumRoofY + 6.dp.toPx()
                )
            }

            // 2. Curved Stadium Canopy & Tiered Grandstand
            drawStadiumStands(
                w = w,
                roofY = stadiumRoofY,
                horizonY = horizonY,
                cheering = state.crowdCheerTimer > 0f,
                cheerTimer = state.crowdCheerTimer
            )

            // 3. Outfield Grass with mowed turf stripes
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(PitchTurfDark, PitchTurfLight, PitchTurfDeep),
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            val bandCount = 8
            val bandH = (h - horizonY) / bandCount
            for (i in 0 until bandCount) {
                if (i % 2 == 0) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.055f),
                        topLeft = Offset(0f, horizonY + i * bandH),
                        size = Size(w, bandH)
                    )
                }
            }

            // Night stadium ambience + warm floodlight spotlight cones sweeping across stands & turf
            if (nightFactor > 0.02f) {
                drawRect(
                    color = NightSkyTop.copy(alpha = 0.26f * nightFactor),
                    topLeft = Offset(0f, stadiumRoofY),
                    size = Size(w, h - stadiumRoofY)
                )
                drawFloodlightBeam(
                    towerTop = Offset(leftTowerBase.x, leftTowerBase.y - h * 0.13f),
                    targetCenter = Offset(w * 0.44f, h * 0.72f),
                    beamSpread = w * 0.48f,
                    intensity = nightFactor
                )
                drawFloodlightBeam(
                    towerTop = Offset(rightTowerBase.x, rightTowerBase.y - h * 0.13f),
                    targetCenter = Offset(w * 0.56f, h * 0.72f),
                    beamSpread = w * 0.48f,
                    intensity = nightFactor
                )
            }

            // Stadium Boundary Fence & Cheering Crowd Front Row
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
                moveTo(0f, horizonY + h * 0.13f)
                quadraticTo(w * 0.5f, horizonY + h * 0.01f, w, horizonY + h * 0.13f)
            }
            drawPath(
                path = ropePath,
                color = CreaseChalk.copy(alpha = 0.85f),
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            )

            // 4. Perspective Clay Cricket Pitch
            val pitchPath = Path().apply {
                moveTo(w * 0.5f - farHalfW, farCreaseY)
                lineTo(w * 0.5f + farHalfW, farCreaseY)
                lineTo(w * 0.5f + nearHalfW, stumpsY + 22.dp.toPx())
                lineTo(w * 0.5f - nearHalfW, stumpsY + 22.dp.toPx())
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

            // Crease lines
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - farHalfW * 1.12f, farCreaseY + 5.dp.toPx()),
                end = Offset(w * 0.5f + farHalfW * 1.12f, farCreaseY + 5.dp.toPx()),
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

            // 5. Sweet-Spot Timing Ring at Batting Crease (z = 0.90f)
            val sweetSpotCenter = projectPitch(0f, 0.90f)
            val ringColor = when {
                state.ball.inHitZone && state.ball.sweetSpotProximity > 0.65f -> BoundaryGold
                state.ball.inHitZone -> FourEmerald
                else -> CreaseChalk.copy(alpha = 0.55f)
            }
            val ringRadiusX = nearHalfW * (0.44f + state.ball.sweetSpotProximity * 0.06f)
            val ringRadiusY = 16.dp.toPx()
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

            // 6. Fielders Set Around the Outfield
            state.fielders.forEach { fielder ->
                val fPos = Offset(fielder.currentX * w, fielder.currentY * h)
                val fScale = (0.60f + 0.30f * ((fielder.currentY - 0.35f) / 0.50f)).coerceIn(0.58f, 0.92f)
                drawDoodleFielder(
                    baseCenter = fPos,
                    scale = fScale,
                    isChasing = fielder.isChasing,
                    isCelebrating = fielder.isCelebrating,
                    animSeed = state.hitTrajectory.progress + fielder.id * 0.37f
                )
            }

            // 7. Far-End Stumps, Non-Striker & Animated Doodle Bowler
            drawStumps(
                center = Offset(w * 0.5f, farCreaseY),
                scale = 0.40f,
                shatterProgress = 0f
            )
            drawDoodleBowler(
                baseCenter = Offset(w * 0.5f - farHalfW * 0.55f, farCreaseY - 4.dp.toPx()),
                runUpProgress = state.bowlerRunUpProgress,
                isBallInFlight = state.phase == PlayPhase.BALL_IN_FLIGHT
            )
            if (!state.runningState.active) {
                val nonStrikerPos = projectPitch(0.56f, 0.06f)
                drawRunningBatsman(
                    baseCenter = nonStrikerPos,
                    scale = 0.48f,
                    stridePhase = 0f,
                    isRunning = false
                )
            }

            // 8. Incoming Ball in Flight
            if (state.ball.isVisible) {
                val p = state.ball.progress
                val groundPos = projectPitch(state.ball.lateralX, p)
                val perspectiveScale = (0.48f + 0.85f * p.coerceIn(0f, 1.1f))
                val ballRadius = 8.5.dp.toPx() * perspectiveScale
                val liftPx = state.ball.heightY * 105.dp.toPx() * perspectiveScale

                drawOval(
                    color = InkBlack.copy(alpha = (0.28f - state.ball.heightY * 0.2f).coerceIn(0.08f, 0.28f)),
                    topLeft = Offset(groundPos.x - ballRadius * 0.9f, groundPos.y - ballRadius * 0.35f),
                    size = Size(ballRadius * 1.8f, ballRadius * 0.7f)
                )

                val ballCenter = Offset(groundPos.x, groundPos.y - liftPx)
                drawCricketBall(
                    center = ballCenter,
                    radius = ballRadius,
                    rotationDeg = state.ball.spinRotationDeg
                )
            }

            // 9. Hit Ball Flight Arc
            if (state.hitTrajectory.active) {
                val ht = state.hitTrajectory
                val t = ht.progress
                val curX = ht.startX + (ht.endX - ht.startX) * t
                val curZ = ht.startZ + (ht.endZ - ht.startZ) * t
                val curPos = projectPitch(curX, curZ)
                val arcHeight = 4f * ht.peakHeight * t * (1f - t) * 230.dp.toPx()
                val scale = (1.15f - 0.65f * t).coerceIn(0.35f, 1.15f)
                val ballRadius = 9.dp.toPx() * scale

                val startScreen = projectPitch(ht.startX, ht.startZ)
                drawLine(
                    color = if (ht.isSix) SixerOrange.copy(alpha = 0.7f) else BoundaryGold.copy(alpha = 0.7f),
                    start = startScreen,
                    end = Offset(curPos.x, curPos.y - arcHeight),
                    strokeWidth = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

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

            // 10. Near-End Stumps
            drawStumps(
                center = Offset(w * 0.5f, stumpsY),
                scale = 0.96f,
                shatterProgress = state.stumpShatterProgress
            )

            // 11. Animated Doodle Batsman (or Both Batsmen Running Between Wickets!)
            if (state.runningState.active) {
                val r = state.runningState
                val strikerPos = projectPitch(-0.56f, r.strikerZ)
                val strikerScale = (0.48f + 0.50f * r.strikerZ).coerceIn(0.46f, 0.98f)
                drawRunningBatsman(
                    baseCenter = strikerPos,
                    scale = strikerScale,
                    stridePhase = r.progress * r.totalRuns * 4f,
                    isRunning = true
                )

                val nonStrikerPos = projectPitch(0.56f, r.nonStrikerZ)
                val nonStrikerScale = (0.48f + 0.50f * r.nonStrikerZ).coerceIn(0.46f, 0.98f)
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

            // 12. Tactile Touch-Feel Ripple Rings right under the user's finger!
            val now = if (frameNanos == 0L) System.nanoTime() else frameNanos
            tapRipples.forEach { ripple ->
                val t = ((now - ripple.startNanos) / 380_000_000f).coerceIn(0f, 1f)
                val radius = (14.dp + 38.dp * t).toPx()
                val alpha = (1f - t).coerceIn(0f, 1f)
                drawCircle(
                    color = BoundaryGold.copy(alpha = alpha * 0.35f),
                    radius = radius * 0.72f,
                    center = ripple.center
                )
                drawCircle(
                    color = ChalkWhite.copy(alpha = alpha * 0.9f),
                    radius = radius,
                    center = ripple.center,
                    style = Stroke(width = 3.dp.toPx() * (1f - t * 0.5f))
                )
            }

            // 14. Arcade Wicket Impact Flash
            if (state.wicketShakeTimer > 0f) {
                val flashAlpha = (state.wicketShakeTimer * 0.28f).coerceAtMost(0.20f)
                drawRect(
                    color = WicketCrimson.copy(alpha = flashAlpha),
                    size = size
                )
            }
        }

        // Expressive Comic Outcome / Timing Callout Banner positioned ABOVE the stadium roof
        AnimatedVisibility(
            visible = state.calloutBanner.isNotEmpty() &&
                state.phase != PlayPhase.READY_TO_START &&
                state.phase != PlayPhase.INNINGS_OVER,
            enter = fadeIn() + scaleIn(spring(dampingRatio = 0.6f)),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = bannerTopPadding)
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
                shape = RoundedCornerShape(14.dp),
                color = badgeBg,
                border = BorderStroke(2.2.dp, InkBlack),
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("callout_banner")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.calloutBanner,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp),
                        color = textColor
                    )
                    if (state.timingFeedback != TimingFeedback.NONE &&
                        state.timingFeedback.label != state.calloutBanner
                    ) {
                        Text(
                            text = state.timingFeedback.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = textColor.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Audience Loud Shout Bubble tucked neatly by the stadium stands on 4s & 6s
        AnimatedVisibility(
            visible = state.crowdCheerTimer > 0f && state.crowdShoutText.isNotEmpty(),
            enter = fadeIn() + scaleIn(spring(dampingRatio = 0.55f)),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = minStadiumRoofDp - 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BoundaryGold,
                border = BorderStroke(1.8.dp, InkBlack),
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("crowd_shout_badge")
            ) {
                Text(
                    text = state.crowdShoutText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = InkBlack,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawStadiumFloodlight(
    base: Offset,
    w: Float,
    h: Float,
    lightOnFactor: Float
) {
    val poleTopY = base.y - h * 0.13f
    // Lattice pole
    drawLine(
        color = ScoreboardSlate,
        start = base,
        end = Offset(base.x, poleTopY),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Light panel
    val panelW = (w * 0.085f).coerceIn(26.dp.toPx(), 48.dp.toPx())
    val panelH = 16.dp.toPx()

    // Warm radiant halo around floodlight head when night lights are ON
    if (lightOnFactor > 0.04f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    FloodlightGlow.copy(alpha = 0.65f * lightOnFactor),
                    BoundaryGold.copy(alpha = 0.25f * lightOnFactor),
                    Color.Transparent
                ),
                center = Offset(base.x, poleTopY),
                radius = panelW * 1.45f
            ),
            radius = panelW * 1.45f,
            center = Offset(base.x, poleTopY)
        )
    }

    drawRoundRect(
        color = ScoreboardSlate,
        topLeft = Offset(base.x - panelW / 2f, poleTopY - panelH / 2f),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(base.x - panelW / 2f, poleTopY - panelH / 2f),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Floodlight bulbs: muted glass during Day, bright blazing FloodlightGlow at Night
    val bulbColor = lerp(Color(0xFF7B8C9C), FloodlightGlow, lightOnFactor)
    for (col in -1..1) {
        for (row in -1..1 step 2) {
            val bulbCenter = Offset(base.x + col * (panelW * 0.28f), poleTopY + row * 3.dp.toPx())
            drawCircle(
                color = bulbColor,
                radius = if (lightOnFactor > 0.2f) 2.6.dp.toPx() else 2.0.dp.toPx(),
                center = bulbCenter
            )
            if (lightOnFactor > 0.2f) {
                drawCircle(
                    color = ChalkWhite.copy(alpha = lightOnFactor * 0.9f),
                    radius = 1.2.dp.toPx(),
                    center = bulbCenter
                )
            }
        }
    }
}

private fun DrawScope.drawFloodlightBeam(
    towerTop: Offset,
    targetCenter: Offset,
    beamSpread: Float,
    intensity: Float
) {
    val beamPath = Path().apply {
        moveTo(towerTop.x - 10.dp.toPx(), towerTop.y)
        lineTo(towerTop.x + 10.dp.toPx(), towerTop.y)
        lineTo(targetCenter.x + beamSpread * 0.55f, targetCenter.y)
        lineTo(targetCenter.x - beamSpread * 0.55f, targetCenter.y)
        close()
    }
    drawPath(
        path = beamPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                FloodlightGlow.copy(alpha = 0.24f * intensity),
                FloodlightGlow.copy(alpha = 0.10f * intensity),
                Color.Transparent
            ),
            startY = towerTop.y,
            endY = targetCenter.y
        )
    )
}

private fun DrawScope.drawStadiumStands(
    w: Float,
    roofY: Float,
    horizonY: Float,
    cheering: Boolean,
    cheerTimer: Float
) {
    val standsPath = Path().apply {
        moveTo(0f, roofY + 18.dp.toPx())
        quadraticTo(w * 0.5f, roofY - 12.dp.toPx(), w, roofY + 18.dp.toPx())
        lineTo(w, horizonY)
        lineTo(0f, horizonY)
        close()
    }
    drawPath(
        path = standsPath,
        brush = Brush.verticalGradient(
            colors = listOf(StadiumStandsTop, StadiumStandsBottom),
            startY = roofY,
            endY = horizonY
        )
    )
    // Stadium roof arch trim
    val roofArch = Path().apply {
        moveTo(0f, roofY + 18.dp.toPx())
        quadraticTo(w * 0.5f, roofY - 12.dp.toPx(), w, roofY + 18.dp.toPx())
    }
    drawPath(
        path = roofArch,
        color = ChalkWhite,
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
        path = roofArch,
        color = InkBlack,
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )

    // Curved tiered stadium seating benches + spectators seated inside the stands
    val crowdColors = listOf(SixerOrange, BoundaryGold, FourEmerald, CricketBallRed, PaperCream)
    val tiers = listOf(
        0.44f to 0.72f, // upper tier (y fraction, scale)
        0.72f to 0.86f  // middle tier
    )
    tiers.forEachIndexed { tierIdx, (yFrac, scale) ->
        val tierCenterY = roofY + (horizonY - roofY) * yFrac
        val curveSag = 5.dp.toPx()

        // Concrete tier step riser behind/below the bench
        val riserPath = Path().apply {
            moveTo(0f, tierCenterY - 2.dp.toPx())
            quadraticTo(w * 0.5f, tierCenterY - 2.dp.toPx() - curveSag, w, tierCenterY - 2.dp.toPx())
            lineTo(w, tierCenterY + 9.dp.toPx())
            quadraticTo(w * 0.5f, tierCenterY + 9.dp.toPx() - curveSag, 0f, tierCenterY + 9.dp.toPx())
            close()
        }
        drawPath(path = riserPath, color = StadiumTierStep)

        // Bench seat plank
        val benchTopPath = Path().apply {
            moveTo(0f, tierCenterY)
            quadraticTo(w * 0.5f, tierCenterY - curveSag, w, tierCenterY)
        }
        drawPath(
            path = benchTopPath,
            color = StadiumBenchSeat,
            style = Stroke(width = 5.5.dp.toPx() * scale)
        )
        drawPath(
            path = benchTopPath,
            color = StadiumBenchPlank,
            style = Stroke(width = 1.6.dp.toPx() * scale)
        )

        // Spectators sitting on this tier (stand up & shout on 4/6!)
        val step = (20.dp.toPx() * scale).coerceAtLeast(14.dp.toPx())
        var x = if (tierIdx % 2 == 0) 14.dp.toPx() else 23.dp.toPx()
        var idx = tierIdx * 37
        while (x < w - 12.dp.toPx()) {
            val u = (x / w).coerceIn(0f, 1f)
            val archDrop = 4f * u * (1f - u) * curveSag
            val seatY = tierCenterY - archDrop
            drawStadiumSpectator(
                seatPos = Offset(x, seatY),
                scale = scale,
                shirtColor = crowdColors[(idx + 2) % crowdColors.size],
                cheering = cheering,
                cheerTimer = cheerTimer,
                index = idx
            )
            x += step
            idx++
        }
    }
}

private fun DrawScope.drawNightStars(w: Float, maxSkyY: Float, alpha: Float) {
    val starSpots = listOf(
        0.10f to 0.18f, 0.19f to 0.36f, 0.28f to 0.14f, 0.37f to 0.42f,
        0.48f to 0.22f, 0.56f to 0.46f, 0.64f to 0.15f, 0.74f to 0.33f,
        0.84f to 0.19f, 0.91f to 0.44f, 0.15f to 0.68f, 0.86f to 0.72f
    )
    starSpots.forEachIndexed { idx, (fx, fy) ->
        val sx = w * fx
        val sy = (maxSkyY - 12.dp.toPx()).coerceAtLeast(24.dp.toPx()) * fy
        val starRadius = (if (idx % 3 == 0) 2.2.dp else 1.5.dp).toPx()
        val starColor = if (idx % 4 == 0) BoundaryGold else ChalkWhite
        drawCircle(
            color = starColor.copy(alpha = alpha * 0.85f),
            radius = starRadius,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawDoodleCloud(center: Offset, radius: Float, nightFactor: Float) {
    val strokeW = 1.8.dp.toPx()
    val cloudColor = lerp(ChalkWhite.copy(alpha = 0.9f), Color(0xFF3E557B).copy(alpha = 0.62f), nightFactor)
    drawCircle(cloudColor, radius * 0.55f, Offset(center.x - radius * 0.45f, center.y + radius * 0.1f))
    drawCircle(cloudColor, radius * 0.72f, Offset(center.x, center.y - radius * 0.08f))
    drawCircle(cloudColor, radius * 0.52f, Offset(center.x + radius * 0.48f, center.y + radius * 0.12f))
    drawOval(
        color = cloudColor,
        topLeft = Offset(center.x - radius * 0.85f, center.y),
        size = Size(radius * 1.7f, radius * 0.6f)
    )
    drawArc(
        color = InkBlack.copy(alpha = 0.25f),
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
    // Front-row stadium bench ledge along the boundary wall
    drawRect(
        color = StadiumBenchSeat,
        topLeft = Offset(0f, horizonY - 6.dp.toPx()),
        size = Size(width, 6.dp.toPx())
    )
    drawLine(
        color = StadiumBenchPlank,
        start = Offset(0f, horizonY - 6.dp.toPx()),
        end = Offset(width, horizonY - 6.dp.toPx()),
        strokeWidth = 1.6.dp.toPx()
    )

    val step = 22.dp.toPx()
    val colors = listOf(SixerOrange, BoundaryGold, FourEmerald, CricketBallRed, PaperCream)
    var x = 12.dp.toPx()
    var i = 0
    while (x < width - 12.dp.toPx()) {
        drawStadiumSpectator(
            seatPos = Offset(x, horizonY - 3.dp.toPx()),
            scale = 1.0f,
            shirtColor = colors[i % colors.size],
            cheering = cheering,
            cheerTimer = cheerTimer,
            index = i + 100
        )
        x += step
        i++
    }

    // Crisp stadium boundary parapet rail in front of the front-row spectators
    drawLine(
        color = ChalkWhite,
        start = Offset(0f, horizonY - 1.dp.toPx()),
        end = Offset(width, horizonY - 1.dp.toPx()),
        strokeWidth = 2.4.dp.toPx()
    )
    drawLine(
        color = InkBlack,
        start = Offset(0f, horizonY + 0.5.dp.toPx()),
        end = Offset(width, horizonY + 0.5.dp.toPx()),
        strokeWidth = 1.5.dp.toPx()
    )
}

private fun DrawScope.drawStadiumSpectator(
    seatPos: Offset,
    scale: Float,
    shirtColor: Color,
    cheering: Boolean,
    cheerTimer: Float,
    index: Int
) {
    val sx = seatPos.x
    val sy = seatPos.y
    val strokeW = (1.6.dp.toPx() * scale).coerceAtLeast(1.2f)

    if (!cheering) {
        // SEATED POSTURE: Sitting down on the stadium bench with bent legs & relaxed arms
        // Bent knees extending forward off the bench edge
        drawLine(
            color = InkBlack,
            start = Offset(sx - 2.dp.toPx() * scale, sy),
            end = Offset(sx - 3.5.dp.toPx() * scale, sy + 4.5.dp.toPx() * scale),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkBlack,
            start = Offset(sx + 2.dp.toPx() * scale, sy),
            end = Offset(sx + 3.5.dp.toPx() * scale, sy + 4.5.dp.toPx() * scale),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        // Compact seated torso resting on bench
        val shoulderY = sy - 7.dp.toPx() * scale
        drawLine(
            color = shirtColor,
            start = Offset(sx, sy),
            end = Offset(sx, shoulderY),
            strokeWidth = 6.2.dp.toPx() * scale,
            cap = StrokeCap.Round
        )
        // Relaxed arms resting down at sides
        drawLine(
            color = InkBlack,
            start = Offset(sx - 2.5.dp.toPx() * scale, shoulderY + 1.dp.toPx() * scale),
            end = Offset(sx - 4.2.dp.toPx() * scale, sy - 0.5.dp.toPx() * scale),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkBlack,
            start = Offset(sx + 2.5.dp.toPx() * scale, shoulderY + 1.dp.toPx() * scale),
            end = Offset(sx + 4.2.dp.toPx() * scale, sy - 0.5.dp.toPx() * scale),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
        // Calm seated head
        val headCenter = Offset(sx, shoulderY - 3.5.dp.toPx() * scale)
        drawCircle(
            color = SkinCream,
            radius = 3.1.dp.toPx() * scale,
            center = headCenter
        )
        drawCircle(
            color = InkBlack,
            radius = 3.1.dp.toPx() * scale,
            center = headCenter,
            style = Stroke(width = 1.1.dp.toPx() * scale)
        )
        // Hair/cap top
        drawArc(
            color = InkBlack,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(headCenter.x - 3.1.dp.toPx() * scale, headCenter.y - 3.3.dp.toPx() * scale),
            size = Size(6.2.dp.toPx() * scale, 4.dp.toPx() * scale)
        )
    } else {
        // STANDING & SHOUTING POSTURE on 4s and 6s!
        val jumpOffset = abs(sin(cheerTimer * 18f + index * 0.85f)) * 6.5.dp.toPx() * scale
        val feetY = sy - jumpOffset
        val hipY = feetY - 7.dp.toPx() * scale
        val shoulderY = hipY - 9.dp.toPx() * scale
        val headCenter = Offset(sx, shoulderY - 3.8.dp.toPx() * scale)

        // Straight standing legs lifted off the bench
        drawLine(
            color = InkBlack,
            start = Offset(sx - 2.dp.toPx() * scale, hipY),
            end = Offset(sx - 2.8.dp.toPx() * scale, feetY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkBlack,
            start = Offset(sx + 2.dp.toPx() * scale, hipY),
            end = Offset(sx + 2.8.dp.toPx() * scale, feetY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        // Upright cheering torso
        drawLine(
            color = shirtColor,
            start = Offset(sx, hipY),
            end = Offset(sx, shoulderY),
            strokeWidth = 6.5.dp.toPx() * scale,
            cap = StrokeCap.Round
        )
        // Both arms thrown high up and waving!
        val wave = sin(cheerTimer * 26f + index * 1.15f) * 3.2.dp.toPx() * scale
        drawLine(
            color = InkBlack,
            start = Offset(sx - 2.5.dp.toPx() * scale, shoulderY + 1.dp.toPx() * scale),
            end = Offset(sx - 6.8.dp.toPx() * scale, shoulderY - 8.dp.toPx() * scale + wave),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkBlack,
            start = Offset(sx + 2.5.dp.toPx() * scale, shoulderY + 1.dp.toPx() * scale),
            end = Offset(sx + 6.8.dp.toPx() * scale, shoulderY - 8.dp.toPx() * scale - wave),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        // Raised head with open shouting mouth
        drawCircle(
            color = SkinCream,
            radius = 3.3.dp.toPx() * scale,
            center = headCenter
        )
        drawCircle(
            color = InkBlack,
            radius = 3.3.dp.toPx() * scale,
            center = headCenter,
            style = Stroke(width = 1.2.dp.toPx() * scale)
        )
        drawArc(
            color = InkBlack,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(headCenter.x - 3.3.dp.toPx() * scale, headCenter.y - 3.5.dp.toPx() * scale),
            size = Size(6.6.dp.toPx() * scale, 4.dp.toPx() * scale)
        )
        // Open shouting mouth
        drawCircle(
            color = WicketCrimson,
            radius = 1.15.dp.toPx() * scale,
            center = Offset(headCenter.x, headCenter.y + 1.2.dp.toPx() * scale)
        )
        // Comic shout rays radiating above cheering spectators
        if (index % 2 == 0) {
            val rayColor = if (index % 4 == 0) BoundaryGold else ChalkWhite
            val rayBaseY = headCenter.y - 5.dp.toPx() * scale
            drawLine(
                color = rayColor,
                start = Offset(sx - 2.dp.toPx() * scale, rayBaseY),
                end = Offset(sx - 4.5.dp.toPx() * scale, rayBaseY - 4.dp.toPx() * scale),
                strokeWidth = 1.3.dp.toPx() * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = rayColor,
                start = Offset(sx, rayBaseY - 0.5.dp.toPx() * scale),
                end = Offset(sx, rayBaseY - 5.dp.toPx() * scale),
                strokeWidth = 1.3.dp.toPx() * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = rayColor,
                start = Offset(sx + 2.dp.toPx() * scale, rayBaseY),
                end = Offset(sx + 4.5.dp.toPx() * scale, rayBaseY - 4.dp.toPx() * scale),
                strokeWidth = 1.3.dp.toPx() * scale,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawDoodleFielder(
    baseCenter: Offset,
    scale: Float,
    isChasing: Boolean,
    isCelebrating: Boolean,
    animSeed: Float
) {
    // Team Australia Fielder Kit: Canary Gold Jersey + Baggy Green Trousers & Cap
    val cx = baseCenter.x
    val hop = if (isChasing || isCelebrating) abs(sin(animSeed * PI.toFloat() * 5f)) * 5.dp.toPx() * scale else 0f
    val cy = baseCenter.y - hop
    val strokeW = 2.4.dp.toPx() * scale

    drawOval(
        color = InkBlack.copy(alpha = 0.20f),
        topLeft = Offset(cx - 8.dp.toPx() * scale, baseCenter.y - 2.dp.toPx() * scale),
        size = Size(16.dp.toPx() * scale, 5.dp.toPx() * scale)
    )

    val stride = if (isChasing) sin(animSeed * PI.toFloat() * 6f) * 7.dp.toPx() * scale else 3.5.dp.toPx() * scale
    // Australia Green Trousers
    drawLine(AustraliaGreen, Offset(cx, cy - 11.dp.toPx() * scale), Offset(cx - stride, cy), strokeW * 1.35f, StrokeCap.Round)
    drawLine(InkBlack, Offset(cx, cy - 11.dp.toPx() * scale), Offset(cx - stride, cy), strokeW * 0.55f, StrokeCap.Round)
    drawLine(AustraliaGreen, Offset(cx, cy - 11.dp.toPx() * scale), Offset(cx + stride, cy), strokeW * 1.35f, StrokeCap.Round)
    drawLine(InkBlack, Offset(cx, cy - 11.dp.toPx() * scale), Offset(cx + stride, cy), strokeW * 0.55f, StrokeCap.Round)

    // Australia Canary Yellow/Gold Jersey with Dark Green Collar & Trim
    drawLine(
        color = AustraliaGold,
        start = Offset(cx, cy - 11.dp.toPx() * scale),
        end = Offset(cx, cy - 24.dp.toPx() * scale),
        strokeWidth = 8.dp.toPx() * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = AustraliaGreen,
        start = Offset(cx - 3.dp.toPx() * scale, cy - 22.dp.toPx() * scale),
        end = Offset(cx + 3.dp.toPx() * scale, cy - 22.dp.toPx() * scale),
        strokeWidth = 2.2.dp.toPx() * scale,
        cap = StrokeCap.Round
    )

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

    val headCenter = Offset(cx, cy - 30.dp.toPx() * scale)
    drawCircle(SkinCream, 5.2.dp.toPx() * scale, headCenter)
    drawCircle(InkBlack, 5.2.dp.toPx() * scale, headCenter, style = Stroke(width = 1.6.dp.toPx() * scale))
    // Australian Baggy Green Cap with Gold trim
    drawArc(
        color = AustraliaGreen,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 5.6.dp.toPx() * scale, headCenter.y - 5.6.dp.toPx() * scale),
        size = Size(11.2.dp.toPx() * scale, 6.2.dp.toPx() * scale)
    )
    drawLine(
        color = AustraliaGold,
        start = Offset(headCenter.x - 5.dp.toPx() * scale, headCenter.y - 2.4.dp.toPx() * scale),
        end = Offset(headCenter.x + 5.dp.toPx() * scale, headCenter.y - 2.4.dp.toPx() * scale),
        strokeWidth = 1.2.dp.toPx() * scale,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRunningBatsman(
    baseCenter: Offset,
    scale: Float,
    stridePhase: Float,
    isRunning: Boolean
) {
    // Team India Running Batsman Kit: Royal India Blue Jersey, Saffron & Tricolor Trim, Blue Helmet & White Pads
    val bx = baseCenter.x
    val hop = if (isRunning) abs(sin(stridePhase * PI.toFloat())) * 6.dp.toPx() * scale else 0f
    val by = baseCenter.y - hop
    val strokeW = 2.8.dp.toPx() * scale

    drawOval(
        color = InkBlack.copy(alpha = 0.22f),
        topLeft = Offset(bx - 10.dp.toPx() * scale, baseCenter.y - 2.dp.toPx() * scale),
        size = Size(20.dp.toPx() * scale, 6.dp.toPx() * scale)
    )

    val stride = if (isRunning) sin(stridePhase * PI.toFloat()) * 10.dp.toPx() * scale else 4.dp.toPx() * scale
    // White pads over India Blue trousers
    drawLine(ChalkWhite, Offset(bx - 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx - stride, by), strokeW * 1.45f, StrokeCap.Round)
    drawLine(IndiaBlueDark, Offset(bx - 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx - stride, by), strokeW * 0.65f, StrokeCap.Round)
    drawLine(ChalkWhite, Offset(bx + 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx + stride, by), strokeW * 1.45f, StrokeCap.Round)
    drawLine(IndiaBlueDark, Offset(bx + 2.dp.toPx() * scale, by - 16.dp.toPx() * scale), Offset(bx + stride, by), strokeW * 0.65f, StrokeCap.Round)

    // India Blue Jersey
    drawRoundRect(
        color = IndiaBlue,
        topLeft = Offset(bx - 9.dp.toPx() * scale, by - 40.dp.toPx() * scale),
        size = Size(18.dp.toPx() * scale, 24.dp.toPx() * scale),
        cornerRadius = CornerRadius(6.dp.toPx() * scale)
    )
    // Saffron shoulder trim + tricolor chest stripe
    drawLine(
        color = IndiaSaffron,
        start = Offset(bx - 7.dp.toPx() * scale, by - 37.dp.toPx() * scale),
        end = Offset(bx + 7.dp.toPx() * scale, by - 37.dp.toPx() * scale),
        strokeWidth = 2.6.dp.toPx() * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = IndiaGreen,
        start = Offset(bx - 6.dp.toPx() * scale, by - 27.dp.toPx() * scale),
        end = Offset(bx + 6.dp.toPx() * scale, by - 27.dp.toPx() * scale),
        strokeWidth = 1.8.dp.toPx() * scale,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(bx - 9.dp.toPx() * scale, by - 40.dp.toPx() * scale),
        size = Size(18.dp.toPx() * scale, 24.dp.toPx() * scale),
        cornerRadius = CornerRadius(6.dp.toPx() * scale),
        style = Stroke(width = 2.dp.toPx() * scale)
    )

    val headCenter = Offset(bx, by - 49.dp.toPx() * scale)
    drawCircle(SkinCream, 8.dp.toPx() * scale, headCenter)
    drawCircle(InkBlack, 8.dp.toPx() * scale, headCenter, style = Stroke(width = 1.8.dp.toPx() * scale))
    // Team India Blue Helmet with Saffron Crest
    drawArc(
        color = IndiaBlue,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 8.5.dp.toPx() * scale, headCenter.y - 8.5.dp.toPx() * scale),
        size = Size(17.dp.toPx() * scale, 13.dp.toPx() * scale)
    )
    drawLine(
        color = IndiaSaffron,
        start = Offset(headCenter.x - 2.dp.toPx() * scale, headCenter.y - 7.5.dp.toPx() * scale),
        end = Offset(headCenter.x + 2.dp.toPx() * scale, headCenter.y - 7.5.dp.toPx() * scale),
        strokeWidth = 1.8.dp.toPx() * scale,
        cap = StrokeCap.Round
    )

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
    drawCircle(
        color = CricketBallHighlight,
        radius = radius * 0.34f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
    )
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

    val progress = shatterProgress.coerceIn(0f, 1f)

    // Arcade Comic Impact Burst behind the stumps when knocked over
    if (progress in 0.01f..0.55f) {
        val burstAlpha = (1f - (progress / 0.55f)).coerceIn(0f, 1f)
        val burstRadius = (16.dp + 34.dp * progress).toPx() * scale
        val burstCenter = Offset(center.x, center.y - stumpHeight * 0.45f)
        for (ray in 0 until 8) {
            val rad = (ray * 45f) * (PI.toFloat() / 180f)
            drawLine(
                color = if (ray % 2 == 0) BoundaryGold.copy(alpha = burstAlpha) else WicketCrimson.copy(alpha = burstAlpha),
                start = Offset(
                    burstCenter.x + cos(rad) * (burstRadius * 0.35f),
                    burstCenter.y + sin(rad) * (burstRadius * 0.35f)
                ),
                end = Offset(
                    burstCenter.x + cos(rad) * burstRadius,
                    burstCenter.y + sin(rad) * burstRadius
                ),
                strokeWidth = 3.dp.toPx() * scale,
                cap = StrokeCap.Round
            )
        }
    }

    val offsets = listOf(-stumpSpacing, 0f, stumpSpacing)
    // Dramatic flying & cartwheeling physics for all 3 stumps
    val shatterAngles = listOf(-265f, 385f, 305f)
    val shatterPushX = listOf(-72.dp.toPx() * scale, 16.dp.toPx() * scale, 78.dp.toPx() * scale)
    val shatterPeakArcY = listOf(84.dp.toPx() * scale, 114.dp.toPx() * scale, 76.dp.toPx() * scale)
    val shatterDropY = listOf(12.dp.toPx() * scale, 6.dp.toPx() * scale, 16.dp.toPx() * scale)

    offsets.forEachIndexed { idx, dx ->
        val arcLift = sin(progress * PI.toFloat()) * shatterPeakArcY[idx]
        val cx = center.x + dx + shatterPushX[idx] * progress
        val cy = center.y - arcLift + shatterDropY[idx] * (progress * progress)
        val angle = shatterAngles[idx] * progress

        rotate(degrees = angle, pivot = Offset(cx, cy - stumpHeight * 0.5f)) {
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

    // Both bails fly high into the air and spin wildly!
    val bailArcLeft = sin(progress * PI.toFloat()) * 124.dp.toPx() * scale
    val bailArcRight = sin(progress * PI.toFloat()) * 108.dp.toPx() * scale
    val bailSpreadLeft = 56.dp.toPx() * scale * progress
    val bailSpreadRight = 62.dp.toPx() * scale * progress
    val bailBaseY = center.y - stumpHeight - 2.dp.toPx() * scale

    val leftBailCenter = Offset(center.x - stumpSpacing * 0.5f - bailSpreadLeft, bailBaseY - bailArcLeft)
    rotate(degrees = -540f * progress, pivot = leftBailCenter) {
        drawLine(
            color = WillowWoodDark,
            start = Offset(leftBailCenter.x - stumpSpacing * 0.45f, leftBailCenter.y),
            end = Offset(leftBailCenter.x + stumpSpacing * 0.45f, leftBailCenter.y),
            strokeWidth = 3.2.dp.toPx() * scale,
            cap = StrokeCap.Round
        )
    }

    val rightBailCenter = Offset(center.x + stumpSpacing * 0.5f + bailSpreadRight, bailBaseY - bailArcRight)
    rotate(degrees = 620f * progress, pivot = rightBailCenter) {
        drawLine(
            color = WillowWoodDark,
            start = Offset(rightBailCenter.x - stumpSpacing * 0.45f, rightBailCenter.y),
            end = Offset(rightBailCenter.x + stumpSpacing * 0.45f, rightBailCenter.y),
            strokeWidth = 3.2.dp.toPx() * scale,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawDoodleBowler(
    baseCenter: Offset,
    runUpProgress: Float,
    isBallInFlight: Boolean
) {
    // Team Australia Bowler Kit: Canary Gold Jersey + Baggy Green Trousers & Cap
    val hop = if (!isBallInFlight) abs(sin(runUpProgress * PI.toFloat() * 4f)) * 7.dp.toPx() else 0f
    val approachY = baseCenter.y - (1f - runUpProgress) * 18.dp.toPx() - hop
    val cx = baseCenter.x
    val strokeW = 2.6.dp.toPx()

    val stride = if (!isBallInFlight) sin(runUpProgress * PI.toFloat() * 4f) * 8.dp.toPx() else 5.dp.toPx()
    // Australia Green Trousers
    drawLine(AustraliaGreen, Offset(cx, approachY - 12.dp.toPx()), Offset(cx - 5.dp.toPx() + stride, approachY), strokeW * 1.35f, StrokeCap.Round)
    drawLine(InkBlack, Offset(cx, approachY - 12.dp.toPx()), Offset(cx - 5.dp.toPx() + stride, approachY), strokeW * 0.5f, StrokeCap.Round)
    drawLine(AustraliaGreen, Offset(cx, approachY - 12.dp.toPx()), Offset(cx + 5.dp.toPx() - stride, approachY), strokeW * 1.35f, StrokeCap.Round)
    drawLine(InkBlack, Offset(cx, approachY - 12.dp.toPx()), Offset(cx + 5.dp.toPx() - stride, approachY), strokeW * 0.5f, StrokeCap.Round)

    // Australia Gold Jersey with Dark Green Collar Accent
    drawLine(
        color = AustraliaGold,
        start = Offset(cx, approachY - 12.dp.toPx()),
        end = Offset(cx, approachY - 26.dp.toPx()),
        strokeWidth = 7.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = AustraliaGreen,
        start = Offset(cx - 3.dp.toPx(), approachY - 24.dp.toPx()),
        end = Offset(cx + 3.dp.toPx(), approachY - 24.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )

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

    drawCircle(SkinCream, 5.5.dp.toPx(), Offset(cx, approachY - 32.dp.toPx()))
    drawCircle(InkBlack, 5.5.dp.toPx(), Offset(cx, approachY - 32.dp.toPx()), style = Stroke(width = 1.8.dp.toPx()))
    // Australian Baggy Green Cap with Gold trim
    drawArc(
        color = AustraliaGreen,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - 6.dp.toPx(), approachY - 38.dp.toPx()),
        size = Size(12.dp.toPx(), 7.dp.toPx())
    )
    drawLine(
        color = AustraliaGold,
        start = Offset(cx - 5.2.dp.toPx(), approachY - 34.4.dp.toPx()),
        end = Offset(cx + 5.2.dp.toPx(), approachY - 34.4.dp.toPx()),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawDoodleBatsman(
    creaseCenter: Offset,
    swingProgress: Float,
    isSwinging: Boolean,
    isOut: Boolean
) {
    // Team India Striker Kit: Royal India Blue Jersey, Saffron & Tricolor Accent, India Blue Helmet & White Batting Pads
    val bx = creaseCenter.x
    val by = creaseCenter.y
    val inkW = 3.5.dp.toPx()

    // India Blue trousers beneath crisp white cricket pads
    drawRoundRect(
        color = ChalkWhite,
        topLeft = Offset(bx - 12.dp.toPx(), by - 36.dp.toPx()),
        size = Size(9.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawLine(
        color = IndiaBlueDark,
        start = Offset(bx - 11.dp.toPx(), by - 22.dp.toPx()),
        end = Offset(bx - 4.dp.toPx(), by - 22.dp.toPx()),
        strokeWidth = 2.dp.toPx()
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
    drawLine(
        color = IndiaBlueDark,
        start = Offset(bx + 2.dp.toPx(), by - 22.dp.toPx()),
        end = Offset(bx + 9.dp.toPx(), by - 22.dp.toPx()),
        strokeWidth = 2.dp.toPx()
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(bx + 1.dp.toPx(), by - 36.dp.toPx()),
        size = Size(9.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )

    // India Blue Jersey Torso + Saffron Shoulder Yoke + Tricolor Chest Stripe
    drawRoundRect(
        color = IndiaBlue,
        topLeft = Offset(bx - 14.dp.toPx(), by - 68.dp.toPx()),
        size = Size(26.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx())
    )
    // Saffron shoulder/collar highlight
    drawRoundRect(
        color = IndiaSaffron,
        topLeft = Offset(bx - 12.dp.toPx(), by - 67.dp.toPx()),
        size = Size(22.dp.toPx(), 7.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    // Compact tricolor chest accent (Saffron / White / Green)
    drawLine(
        color = IndiaSaffron,
        start = Offset(bx - 10.dp.toPx(), by - 51.dp.toPx()),
        end = Offset(bx + 8.dp.toPx(), by - 51.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = ChalkWhite,
        start = Offset(bx - 10.dp.toPx(), by - 48.5.dp.toPx()),
        end = Offset(bx + 8.dp.toPx(), by - 48.5.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = IndiaGreen,
        start = Offset(bx - 10.dp.toPx(), by - 46.dp.toPx()),
        end = Offset(bx + 8.dp.toPx(), by - 46.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(bx - 14.dp.toPx(), by - 68.dp.toPx()),
        size = Size(26.dp.toPx(), 34.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx()),
        style = Stroke(width = 2.4.dp.toPx())
    )

    val headCenter = Offset(bx - 1.dp.toPx(), by - 82.dp.toPx())
    drawCircle(SkinCream, 12.dp.toPx(), headCenter)
    drawCircle(InkBlack, 12.dp.toPx(), headCenter, style = Stroke(width = 2.2.dp.toPx()))
    // Team India Blue Helmet with Saffron Crest & Visor
    drawArc(
        color = IndiaBlue,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 13.dp.toPx(), headCenter.y - 13.dp.toPx()),
        size = Size(26.dp.toPx(), 20.dp.toPx())
    )
    drawLine(
        color = IndiaSaffron,
        start = Offset(headCenter.x - 4.dp.toPx(), headCenter.y - 11.5.dp.toPx()),
        end = Offset(headCenter.x + 5.dp.toPx(), headCenter.y - 11.5.dp.toPx()),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = IndiaBlueDark,
        start = Offset(headCenter.x + 2.dp.toPx(), headCenter.y - 2.dp.toPx()),
        end = Offset(headCenter.x + 15.dp.toPx(), headCenter.y),
        strokeWidth = 2.8.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Helmet steel grill bars
    drawLine(
        color = InkBlack,
        start = Offset(headCenter.x + 5.dp.toPx(), headCenter.y + 3.dp.toPx()),
        end = Offset(headCenter.x + 12.dp.toPx(), headCenter.y + 3.dp.toPx()),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = InkBlack,
        start = Offset(headCenter.x + 4.dp.toPx(), headCenter.y + 6.dp.toPx()),
        end = Offset(headCenter.x + 11.dp.toPx(), headCenter.y + 6.dp.toPx()),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    val batPivot = Offset(bx + 8.dp.toPx(), by - 48.dp.toPx())
    val batAngle = when {
        isOut -> 55f
        isSwinging -> {
            val ease = sin(swingProgress * PI.toFloat())
            -45f + ease * 145f
        }
        else -> 22f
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

    rotate(degrees = batAngle, pivot = batPivot) {
        drawLine(
            color = InkBlack,
            start = batPivot,
            end = Offset(batPivot.x + 4.dp.toPx(), batPivot.y + 16.dp.toPx()),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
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

    // India Blue batting glove at bat grip
    drawCircle(IndiaBlue, 5.dp.toPx(), batPivot)
    drawCircle(InkBlack, 5.dp.toPx(), batPivot, style = Stroke(width = 1.8.dp.toPx()))
    drawLine(
        color = IndiaBlue,
        start = Offset(bx + 8.dp.toPx(), by - 60.dp.toPx()),
        end = batPivot,
        strokeWidth = inkW * 1.15f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = InkBlack,
        start = Offset(bx + 8.dp.toPx(), by - 60.dp.toPx()),
        end = batPivot,
        strokeWidth = inkW * 0.45f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSkyFireworkSparkles(
    particles: List<com.example.game.ConfettiParticle>,
    w: Float,
    h: Float,
    minSkyY: Float,
    maxSkyY: Float
) {
    val fireworkColors = listOf(
        BoundaryGold,
        SixerOrange,
        FourEmerald,
        ChalkWhite,
        IndiaSaffron
    )
    val bandHeight = (maxSkyY - minSkyY - 10.dp.toPx()).coerceAtLeast(28.dp.toPx())
    particles.forEach { p ->
        val px = p.x * w
        val normY = ((p.y - 0.10f) / 0.24f).coerceIn(0f, 1.1f)
        val py = minSkyY + normY * bandHeight
        if (py > maxSkyY || py < 4.dp.toPx()) return@forEach

        val color = fireworkColors[p.colorIndex % fireworkColors.size]
        val radius = p.sizeDp.dp.toPx() * 0.55f

        // Trailing firework streak along velocity vector
        val tailX = px - p.vx * w * 0.035f
        val tailY = py - p.vy * h * 0.035f
        drawLine(
            color = color.copy(alpha = 0.80f),
            start = Offset(tailX, tailY),
            end = Offset(px, py),
            strokeWidth = (radius * 0.45f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )

        if (p.id % 2 == 0) {
            // Crisp 4-point celebration star sparkle in the sky
            val starPath = Path().apply {
                moveTo(px, py - radius * 1.45f)
                lineTo(px + radius * 0.38f, py - radius * 0.38f)
                lineTo(px + radius * 1.45f, py)
                lineTo(px + radius * 0.38f, py + radius * 0.38f)
                lineTo(px, py + radius * 1.45f)
                lineTo(px - radius * 0.38f, py + radius * 0.38f)
                lineTo(px - radius * 1.45f, py)
                lineTo(px - radius * 0.38f, py - radius * 0.38f)
                close()
            }
            drawPath(path = starPath, color = color)
            drawPath(
                path = starPath,
                color = ChalkWhite.copy(alpha = 0.85f),
                style = Stroke(width = 0.9.dp.toPx())
            )
        } else {
            // Festive tilted diamond confetti sparkle
            val diamond = Path().apply {
                moveTo(px, py - radius * 1.15f)
                lineTo(px + radius * 0.95f, py)
                lineTo(px, py + radius * 1.15f)
                lineTo(px - radius * 0.95f, py)
                close()
            }
            drawPath(path = diamond, color = color)
        }
    }
}

