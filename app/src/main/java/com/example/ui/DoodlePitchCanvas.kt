package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BallOutcome
import com.example.game.MatchUiState
import com.example.game.PlayPhase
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
    val currentOnPitchTap by rememberUpdatedState(onPitchTap)
    val currentIsPaused by rememberUpdatedState(state.isPaused)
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
                    if (!currentIsPaused) {
                        tapRipples.add(TapRipple(down.position, System.nanoTime()))
                        currentOnPitchTap()
                    }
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
                val clampedZ = z.coerceIn(-0.95f, 1.25f)
                val py = farCreaseY + (nearCreaseY - farCreaseY) * clampedZ
                val halfWidthAtZ = farHalfW + (nearHalfW - farHalfW) * clampedZ.coerceAtLeast(0.05f)
                val px = (w * 0.5f) + lateralX * halfWidthAtZ
                return Offset(px, py)
            }

            // 1. Stadium Sky (Day <-> Night every 50 runs)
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

            if (nightFactor > 0.05f) {
                drawNightStars(
                    w = w,
                    maxSkyY = stadiumRoofY,
                    alpha = nightFactor
                )
            }

            // Visible open sky band between scoreboard header and stadium roof
            val skySafeTopY = (bannerTopPadding.toPx() - 4.dp.toPx()).coerceAtLeast(h * 0.08f)
            val skyOpenBottomY = (stadiumRoofY - 10.dp.toPx()).coerceAtLeast(skySafeTopY + 24.dp.toPx())
            val cloudY = (skySafeTopY + (skyOpenBottomY - skySafeTopY) * 0.52f)
                .coerceIn(h * 0.10f, (stadiumRoofY - 14.dp.toPx()).coerceAtLeast(h * 0.10f))

            // Fluffy Doodle Clouds & Stadium Floodlight Towers (lights turn ON at night!)
            val leftTowerBase = Offset(w * 0.08f, stadiumRoofY + 6.dp.toPx())
            val rightTowerBase = Offset(w * 0.92f, stadiumRoofY + 6.dp.toPx())
            drawDoodleCloud(
                center = Offset(w * 0.21f, cloudY),
                radius = (w * 0.050f).coerceIn(15.dp.toPx(), 21.dp.toPx()),
                nightFactor = nightFactor
            )
            drawDoodleCloud(
                center = Offset(w * 0.78f, (cloudY + 3.dp.toPx()).coerceAtMost(stadiumRoofY - 13.dp.toPx())),
                radius = (w * 0.056f).coerceIn(17.dp.toPx(), 23.dp.toPx()),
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

            // 2. Authentic Multi-Tiered Cricket Stadium Bowl, Canopy Roof & Pavilion
            drawStadiumStands(
                w = w,
                roofY = stadiumRoofY,
                horizonY = horizonY,
                cheering = state.crowdCheerTimer > 0f,
                cheerTimer = state.crowdCheerTimer,
                nightFactor = nightFactor
            )

            // 3. Outfield Grass with authentic stadium concentric mowed turf bands
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(PitchTurfDark, PitchTurfLight, PitchTurfDeep),
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            // Alternating mowed grass rings curving smoothly with the oval stadium ground
            val bandCount = 8
            val bandH = (h - horizonY) / bandCount
            for (i in 0 until bandCount) {
                if (i % 2 == 0) {
                    val yTop = horizonY + i * bandH
                    val yBot = yTop + bandH
                    val arch = h * 0.018f
                    val turfBand = Path().apply {
                        moveTo(0f, yTop + arch)
                        quadraticTo(w * 0.5f, yTop - arch, w, yTop + arch)
                        lineTo(w, yBot + arch)
                        quadraticTo(w * 0.5f, yBot - arch, 0f, yBot + arch)
                        close()
                    }
                    drawPath(
                        path = turfBand,
                        color = Color.White.copy(alpha = 0.055f)
                    )
                }
            }

            // Subtle vertical center-strip mow lines flanking the pitch square
            val squareLeft = w * 0.5f - nearHalfW * 1.45f
            val squareWidth = nearHalfW * 2.90f
            drawRect(
                color = PitchTurfLight.copy(alpha = 0.14f),
                topLeft = Offset(squareLeft, horizonY),
                size = Size(squareWidth, h - horizonY)
            )

            // 30-yard inner fielding restriction oval around the cricket pitch
            drawOval(
                color = CreaseChalk.copy(alpha = 0.32f),
                topLeft = Offset(w * 0.08f, horizonY + h * 0.16f),
                size = Size(w * 0.84f, h * 0.64f),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )

            // Subtle night stadium ambience (floodlight towers stay lit ON without spotlight focus cones)
            if (nightFactor > 0.02f) {
                drawRect(
                    color = NightSkyTop.copy(alpha = 0.20f * nightFactor),
                    topLeft = Offset(0f, stadiumRoofY),
                    size = Size(w, h - stadiumRoofY)
                )
            }

            // Stadium Perimeter Advertising Boards, Sightscreen & Front-Row Crowd
            drawDoodleCrowd(
                width = w,
                horizonY = horizonY,
                cheering = state.crowdCheerTimer > 0f,
                cheerTimer = state.crowdCheerTimer
            )

            // Original Stadium Padded Boundary Rope (alternating crisp white & accent segments)
            val ropePath = Path().apply {
                moveTo(0f, horizonY + h * 0.13f)
                quadraticTo(w * 0.5f, horizonY + h * 0.01f, w, horizonY + h * 0.13f)
            }
            drawPath(
                path = ropePath,
                color = InkBlack.copy(alpha = 0.35f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = ropePath,
                color = BoundaryGold.copy(alpha = 0.90f),
                style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = ropePath,
                color = CreaseChalk.copy(alpha = 0.96f),
                style = Stroke(
                    width = 3.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 16f), 0f)
                )
            )

            // 4. Perspective Clay Cricket Pitch with authentic crease box & scuff marks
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
            // Subtle bowler landing & batter crease wear patches
            drawOval(
                color = PitchClayShadow.copy(alpha = 0.52f),
                topLeft = Offset(w * 0.5f - farHalfW * 0.58f, farCreaseY + 8.dp.toPx()),
                size = Size(farHalfW * 0.42f, 14.dp.toPx())
            )
            drawOval(
                color = PitchClayShadow.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.5f - nearHalfW * 0.35f, nearCreaseY - 4.dp.toPx()),
                size = Size(nearHalfW * 0.70f, 16.dp.toPx())
            )
            drawPath(
                path = pitchPath,
                color = InkBlack,
                style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round)
            )

            // Far (bowler) popping crease & return creases
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - farHalfW * 1.12f, farCreaseY + 5.dp.toPx()),
                end = Offset(w * 0.5f + farHalfW * 1.12f, farCreaseY + 5.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - farHalfW * 0.90f, farCreaseY - 2.dp.toPx()),
                end = Offset(w * 0.5f - farHalfW * 0.96f, farCreaseY + 12.dp.toPx()),
                strokeWidth = 1.6.dp.toPx()
            )
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f + farHalfW * 0.90f, farCreaseY - 2.dp.toPx()),
                end = Offset(w * 0.5f + farHalfW * 0.96f, farCreaseY + 12.dp.toPx()),
                strokeWidth = 1.6.dp.toPx()
            )

            // Near (batting) popping crease, bowling crease & return creases
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - nearHalfW * 1.08f, nearCreaseY),
                end = Offset(w * 0.5f + nearHalfW * 1.08f, nearCreaseY),
                strokeWidth = 3.dp.toPx()
            )
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - nearHalfW * 1.10f, stumpsY),
                end = Offset(w * 0.5f + nearHalfW * 1.10f, stumpsY),
                strokeWidth = 2.5.dp.toPx()
            )
            // Return crease side lines & wide guide lines at batting end
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f - nearHalfW * 0.86f, nearCreaseY - 8.dp.toPx()),
                end = Offset(w * 0.5f - nearHalfW * 0.94f, stumpsY + 14.dp.toPx()),
                strokeWidth = 2.2.dp.toPx()
            )
            drawLine(
                color = CreaseChalk,
                start = Offset(w * 0.5f + nearHalfW * 0.86f, nearCreaseY - 8.dp.toPx()),
                end = Offset(w * 0.5f + nearHalfW * 0.94f, stumpsY + 14.dp.toPx()),
                strokeWidth = 2.2.dp.toPx()
            )
            drawLine(
                color = CreaseChalk.copy(alpha = 0.72f),
                start = Offset(w * 0.5f - nearHalfW * 0.62f, nearCreaseY),
                end = Offset(w * 0.5f - nearHalfW * 0.65f, stumpsY),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = CreaseChalk.copy(alpha = 0.72f),
                start = Offset(w * 0.5f + nearHalfW * 0.62f, nearCreaseY),
                end = Offset(w * 0.5f + nearHalfW * 0.65f, stumpsY),
                strokeWidth = 1.5.dp.toPx()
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

            // 9. Hit Ball Flight Arc (visibly crosses boundary rope on 4 & soars over stands on 6!)
            if (state.hitTrajectory.active) {
                val ht = state.hitTrajectory
                val t = ht.progress
                val curX = ht.startX + (ht.endX - ht.startX) * t
                val curZ = ht.startZ + (ht.endZ - ht.startZ) * t
                val curPos = projectPitch(curX, curZ)
                val arcHeight = if (ht.isFour) {
                    // Two-bounce racing skimmer crossing right over the white boundary rope
                    abs(sin(t * PI.toFloat() * 2.1f)) * (1f - t * 0.45f) * ht.peakHeight * 145.dp.toPx()
                } else {
                    4f * ht.peakHeight * t * (1f - t) * 245.dp.toPx()
                }
                val scale = (1.15f - 0.52f * t).coerceIn(0.46f, 1.15f)
                val ballRadius = 9.dp.toPx() * scale

                val ballDrawCenter = Offset(curPos.x, curPos.y - arcHeight)

                if (curPos.y >= horizonY) {
                    drawOval(
                        color = InkBlack.copy(alpha = 0.20f),
                        topLeft = Offset(curPos.x - ballRadius * 0.8f, curPos.y - ballRadius * 0.3f),
                        size = Size(ballRadius * 1.6f, ballRadius * 0.6f)
                    )
                }

                drawCricketBall(
                    center = ballDrawCenter,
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

        // Simple, borderless outcome text positioned above the stadium roof (no box, no sub-label)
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
            val simpleTextColor = when (state.lastOutcome) {
                BallOutcome.SIX -> lerp(SixerOrange, BoundaryGold, nightFactor)
                BallOutcome.FOUR -> lerp(FourEmerald, Color(0xFF4ADE80), nightFactor)
                BallOutcome.BOWLED, BallOutcome.CAUGHT -> lerp(WicketCrimson, Color(0xFFFF6B6B), nightFactor)
                else -> lerp(ScoreboardSlate, ChalkWhite, nightFactor)
            }
            val simpleTextShadow = Shadow(
                color = lerp(ChalkWhite.copy(alpha = 0.88f), InkBlack.copy(alpha = 0.90f), nightFactor),
                offset = Offset(1.5f, 1.5f),
                blurRadius = 3f
            )

            val isNumericCallout = state.calloutBanner.all { it.isDigit() }
            Text(
                text = state.calloutBanner,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (isNumericCallout) 29.sp else 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = simpleTextShadow
                ),
                color = simpleTextColor,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .testTag("callout_banner")
            )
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

    // Floodlight bulbs always ON (bright FloodlightGlow + white core)
    for (col in -1..1) {
        for (row in -1..1 step 2) {
            val bulbCenter = Offset(base.x + col * (panelW * 0.28f), poleTopY + row * 3.dp.toPx())
            drawCircle(
                color = FloodlightGlow,
                radius = 2.6.dp.toPx(),
                center = bulbCenter
            )
            drawCircle(
                color = ChalkWhite.copy(alpha = 0.92f),
                radius = 1.2.dp.toPx(),
                center = bulbCenter
            )
        }
    }
}

private fun DrawScope.drawStadiumStands(
    w: Float,
    roofY: Float,
    horizonY: Float,
    cheering: Boolean,
    cheerTimer: Float,
    nightFactor: Float
) {
    val edgeDrop = 18.dp.toPx()
    val archRise = 13.dp.toPx()
    val bowlH = (horizonY - roofY).coerceAtLeast(36.dp.toPx())

    // Main curved stadium concrete bowl backdrop
    val standsPath = Path().apply {
        moveTo(0f, roofY + edgeDrop)
        quadraticTo(w * 0.5f, roofY - archRise, w, roofY + edgeDrop)
        lineTo(w, horizonY)
        lineTo(0f, horizonY)
        close()
    }
    drawPath(
        path = standsPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF17222D), StadiumStandsTop, StadiumStandsBottom),
            startY = roofY - archRise,
            endY = horizonY
        )
    )

    // Stadium Canopy Roof Under-Fascia & Steel Truss Ribs
    val roofDepth = (bowlH * 0.24f).coerceIn(14.dp.toPx(), 24.dp.toPx())
    val roofCanopyPath = Path().apply {
        moveTo(0f, roofY + edgeDrop)
        quadraticTo(w * 0.5f, roofY - archRise, w, roofY + edgeDrop)
        lineTo(w, roofY + edgeDrop + roofDepth)
        quadraticTo(w * 0.5f, roofY - archRise + roofDepth * 0.72f, 0f, roofY + edgeDrop + roofDepth)
        close()
    }
    drawPath(
        path = roofCanopyPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFE6EEF6), Color(0xFF8EA4BA), Color(0xFF283948)),
            startY = roofY - archRise,
            endY = roofY + edgeDrop + roofDepth
        )
    )

    // Radial stadium steel truss ribs supporting the curved roof canopy
    val ribCount = 11
    for (r in 1 until ribCount) {
        val u = r.toFloat() / ribCount
        val rx = w * u
        val archFactor = 4f * u * (1f - u)
        val topY = (roofY + edgeDrop) - archFactor * (edgeDrop + archRise * 0.5f)
        val botY = topY + roofDepth * (0.72f + 0.28f * (1f - archFactor))
        val inwardShift = (0.5f - u) * 8.dp.toPx()
        drawLine(
            color = ScoreboardSlate.copy(alpha = 0.78f),
            start = Offset(rx, topY + 2.dp.toPx()),
            end = Offset(rx + inwardShift, botY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Stadium roof outer rim trim
    val roofArch = Path().apply {
        moveTo(0f, roofY + edgeDrop)
        quadraticTo(w * 0.5f, roofY - archRise, w, roofY + edgeDrop)
    }
    drawPath(
        path = roofArch,
        color = ChalkWhite,
        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
        path = roofArch,
        color = InkBlack,
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )

    // Central Stadium Media / Commentary Pavilion Box tucked cleanly under the canopy center
    val pavW = (w * 0.26f).coerceIn(78.dp.toPx(), 132.dp.toPx())
    val pavH = (bowlH * 0.22f).coerceIn(13.dp.toPx(), 20.dp.toPx())
    val pavLeft = w * 0.5f - pavW / 2f
    val pavTop = roofY + roofDepth * 0.55f
    drawRoundRect(
        color = ScoreboardSlate,
        topLeft = Offset(pavLeft, pavTop),
        size = Size(pavW, pavH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    // Tinted glass windows along the pavilion box
    val windowTint = lerp(Color(0xFF4FA3D1), Color(0xFFFFD86B), nightFactor * 0.65f)
    val winPad = 3.dp.toPx()
    val winCount = 5
    val winGap = 2.5.dp.toPx()
    val winW = (pavW - winPad * 2 - winGap * (winCount - 1)) / winCount
    for (wi in 0 until winCount) {
        val wx = pavLeft + winPad + wi * (winW + winGap)
        drawRoundRect(
            color = windowTint.copy(alpha = 0.85f),
            topLeft = Offset(wx, pavTop + 3.dp.toPx()),
            size = Size(winW, pavH - 6.dp.toPx()),
            cornerRadius = CornerRadius(1.5.dp.toPx())
        )
    }
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(pavLeft, pavTop),
        size = Size(pavW, pavH),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx())
    )

    // Radial concrete stadium aisles dividing left/center/right stand sections
    listOf(0.24f, 0.76f).forEach { aisleU ->
        val topX = w * aisleU
        val botX = w * (aisleU + (aisleU - 0.5f) * 0.08f)
        drawLine(
            color = StadiumTierStep.copy(alpha = 0.92f),
            start = Offset(topX, roofY + roofDepth + 4.dp.toPx()),
            end = Offset(botX, horizonY - 4.dp.toPx()),
            strokeWidth = 7.dp.toPx()
        )
        drawLine(
            color = StadiumBenchPlank.copy(alpha = 0.35f),
            start = Offset(topX, roofY + roofDepth + 4.dp.toPx()),
            end = Offset(botX, horizonY - 4.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Middle-deck Stadium Ribbon Fascia separating upper deck & lower deck
    val fasciaY = roofY + bowlH * 0.54f
    val fasciaCurve = 6.dp.toPx()
    val fasciaPath = Path().apply {
        moveTo(0f, fasciaY)
        quadraticTo(w * 0.5f, fasciaY - fasciaCurve, w, fasciaY)
    }
    drawPath(
        path = fasciaPath,
        color = IndiaBlueDark,
        style = Stroke(width = 5.5.dp.toPx())
    )
    drawPath(
        path = fasciaPath,
        color = BoundaryGold.copy(alpha = 0.85f),
        style = Stroke(
            width = 1.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 18f), 0f)
        )
    )

    // Upper & Middle curved stadium seating decks (Front-row deck is drawn at horizonY behind LED boards)
    val crowdColors = listOf(SixerOrange, BoundaryGold, FourEmerald, CricketBallRed, PaperCream, IndiaBlue)
    val tiers = listOf(
        0.42f to 0.64f, // upper deck tier
        0.69f to 0.78f  // middle deck tier
    )
    tiers.forEachIndexed { tierIdx, (yFrac, scale) ->
        val tierCenterY = roofY + bowlH * yFrac
        val curveSag = 5.dp.toPx()

        // Concrete tier step riser behind/below the bench
        val riserPath = Path().apply {
            moveTo(0f, tierCenterY - 2.dp.toPx())
            quadraticTo(w * 0.5f, tierCenterY - 2.dp.toPx() - curveSag, w, tierCenterY - 2.dp.toPx())
            lineTo(w, tierCenterY + 8.dp.toPx())
            quadraticTo(w * 0.5f, tierCenterY + 8.dp.toPx() - curveSag, 0f, tierCenterY + 8.dp.toPx())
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
            style = Stroke(width = 4.8.dp.toPx() * scale)
        )
        drawPath(
            path = benchTopPath,
            color = StadiumBenchPlank,
            style = Stroke(width = 1.4.dp.toPx() * scale)
        )

        // Spectators sitting on this tier (skip center sightscreen zone on lower middle deck)
        val step = (18.dp.toPx() * scale).coerceAtLeast(13.dp.toPx())
        var x = if (tierIdx % 2 == 0) 14.dp.toPx() else 22.dp.toPx()
        var idx = tierIdx * 37
        while (x < w - 12.dp.toPx()) {
            val inSightscreenGap = tierIdx == 1 && x in (w * 0.42f)..(w * 0.58f)
            if (!inSightscreenGap) {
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
            }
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

private fun buildCloudPath(cx: Float, cy: Float, r: Float): Path {
    return Path().apply {
        val baseY = cy + r * 0.34f
        val leftX = cx - r * 0.96f
        val rightX = cx + r * 0.96f

        moveTo(leftX, baseY)
        // Left rounded puff
        cubicTo(
            cx - r * 1.28f, baseY - r * 0.02f,
            cx - r * 1.22f, cy - r * 0.24f,
            cx - r * 0.72f, cy - r * 0.22f
        )
        // Left-center shoulder puff
        cubicTo(
            cx - r * 0.68f, cy - r * 0.56f,
            cx - r * 0.32f, cy - r * 0.62f,
            cx - r * 0.18f, cy - r * 0.42f
        )
        // Tall fluffy main center dome
        cubicTo(
            cx - r * 0.06f, cy - r * 0.84f,
            cx + r * 0.46f, cy - r * 0.82f,
            cx + r * 0.48f, cy - r * 0.32f
        )
        // Right rounded puff
        cubicTo(
            cx + r * 0.86f, cy - r * 0.34f,
            cx + r * 1.22f, cy - r * 0.06f,
            rightX, baseY
        )
        // Gently curved fluffy cloud belly
        quadraticTo(cx, baseY + r * 0.09f, leftX, baseY)
        close()
    }
}

private fun DrawScope.drawDoodleCloud(center: Offset, radius: Float, nightFactor: Float) {
    val cloudPath = buildCloudPath(center.x, center.y, radius)
    val shadowPath = buildCloudPath(center.x + radius * 0.04f, center.y + radius * 0.11f, radius)

    val shadowColor = lerp(
        Color(0xFFA9D1EA).copy(alpha = 0.55f),
        Color(0xFF1A2845).copy(alpha = 0.48f),
        nightFactor
    )
    drawPath(path = shadowPath, color = shadowColor)

    val topTint = lerp(
        ChalkWhite.copy(alpha = 0.98f),
        Color(0xFF6B85B0).copy(alpha = 0.78f),
        nightFactor
    )
    val bottomTint = lerp(
        Color(0xFFDDF0FA).copy(alpha = 0.95f),
        Color(0xFF3E5378).copy(alpha = 0.72f),
        nightFactor
    )
    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(
            colors = listOf(topTint, bottomTint),
            startY = center.y - radius * 0.85f,
            endY = center.y + radius * 0.42f
        )
    )

    // Soft top-dome highlight so the puffs feel pillowy and bright
    val highlightColor = lerp(
        ChalkWhite.copy(alpha = 0.75f),
        Color(0xFF9AB4DE).copy(alpha = 0.35f),
        nightFactor
    )
    drawArc(
        color = highlightColor,
        startAngle = 205f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.06f, center.y - radius * 0.62f),
        size = Size(radius * 0.46f, radius * 0.40f),
        style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.8.dp.toPx()), cap = StrokeCap.Round)
    )

    // Crisp hand-drawn doodle outline matching the rest of the stadium art
    val outlineColor = lerp(
        InkBlack.copy(alpha = 0.38f),
        Color(0xFF9BB6DF).copy(alpha = 0.42f),
        nightFactor
    )
    drawPath(
        path = cloudPath,
        color = outlineColor,
        style = Stroke(
            width = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun DrawScope.drawDoodleCrowd(
    width: Float,
    horizonY: Float,
    cheering: Boolean,
    cheerTimer: Float
) {
    // Iconic White Cricket Sightscreen centered straight behind the bowler
    val sightW = (width * 0.16f).coerceIn(52.dp.toPx(), 96.dp.toPx())
    val sightH = 22.dp.toPx()
    val sightLeft = width * 0.5f - sightW / 2f
    val sightTop = horizonY - sightH - 4.dp.toPx()
    drawRoundRect(
        color = ChalkWhite,
        topLeft = Offset(sightLeft, sightTop),
        size = Size(sightW, sightH),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
    // Subtle vertical sightscreen slats
    for (s in 1..4) {
        val sx = sightLeft + (sightW * s / 5f)
        drawLine(
            color = NotebookGridBlue,
            start = Offset(sx, sightTop + 2.dp.toPx()),
            end = Offset(sx, sightTop + sightH - 2.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(sightLeft, sightTop),
        size = Size(sightW, sightH),
        cornerRadius = CornerRadius(2.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Front-row stadium bench ledge along the boundary wall
    drawRect(
        color = StadiumBenchSeat,
        topLeft = Offset(0f, horizonY - 12.dp.toPx()),
        size = Size(width, 6.dp.toPx())
    )
    drawLine(
        color = StadiumBenchPlank,
        start = Offset(0f, horizonY - 12.dp.toPx()),
        end = Offset(width, horizonY - 12.dp.toPx()),
        strokeWidth = 1.4.dp.toPx()
    )

    val step = 22.dp.toPx()
    val colors = listOf(SixerOrange, BoundaryGold, FourEmerald, CricketBallRed, PaperCream)
    var x = 12.dp.toPx()
    var i = 0
    while (x < width - 12.dp.toPx()) {
        // Leave the central sightscreen clear for authentic stadium authenticity
        if (x !in (sightLeft - 4.dp.toPx())..(sightLeft + sightW + 4.dp.toPx())) {
            drawStadiumSpectator(
                seatPos = Offset(x, horizonY - 10.dp.toPx()),
                scale = 0.96f,
                shirtColor = colors[i % colors.size],
                cheering = cheering,
                cheerTimer = cheerTimer,
                index = i + 100
            )
        }
        x += step
        i++
    }

    // Segmented Stadium Perimeter LED Boundary Boards at ground level
    val boardH = 9.dp.toPx()
    val boardTop = horizonY - boardH
    val boardCount = 10
    val boardW = width / boardCount
    val boardColors = listOf(
        IndiaBlue,
        ScoreboardSlate,
        FourEmerald,
        SixerOrange,
        IndiaBlueDark
    )
    for (b in 0 until boardCount) {
        val bx = b * boardW
        drawRect(
            color = boardColors[b % boardColors.size],
            topLeft = Offset(bx, boardTop),
            size = Size(boardW + 1f, boardH)
        )
        // Bright top trim & subtle panel seam
        drawLine(
            color = ChalkWhite.copy(alpha = 0.85f),
            start = Offset(bx + 4.dp.toPx(), boardTop + boardH * 0.48f),
            end = Offset(bx + boardW - 4.dp.toPx(), boardTop + boardH * 0.48f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkBlack.copy(alpha = 0.7f),
            start = Offset(bx, boardTop),
            end = Offset(bx, horizonY),
            strokeWidth = 1.2.dp.toPx()
        )
    }
    drawLine(
        color = ChalkWhite,
        start = Offset(0f, boardTop),
        end = Offset(width, boardTop),
        strokeWidth = 1.8.dp.toPx()
    )
    drawLine(
        color = InkBlack,
        start = Offset(0f, horizonY),
        end = Offset(width, horizonY),
        strokeWidth = 2.dp.toPx()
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

