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
import com.example.game.FielderActionPose
import com.example.game.MatchUiState
import com.example.game.PlayPhase
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CreaseChalk
import com.example.ui.theme.CricketBallRed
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
import com.example.ui.theme.SkyBlueDoodle
import com.example.ui.theme.StadiumBenchPlank
import com.example.ui.theme.StadiumBenchSeat
import com.example.ui.theme.StadiumSkyTop
import com.example.ui.theme.StadiumStandsBottom
import com.example.ui.theme.StadiumStandsTop
import com.example.ui.theme.StadiumTierStep
import com.example.ui.theme.WicketCrimson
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
    headerBottomDp: Dp = 124.dp,
    bannerTopPadding: Dp = 170.dp,
    minStadiumRoofDp: Dp = 224.dp,
    bottomReservedDp: Dp = 112.dp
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

            val bottomReservedPx = bottomReservedDp.toPx()
            val playBottomY = (h - bottomReservedPx).coerceAtLeast(h * 0.56f)

            val stadiumRoofY = maxOf(h * 0.29f, minStadiumRoofDp.toPx()).coerceAtMost(playBottomY * 0.45f)
            val horizonY = (stadiumRoofY + (playBottomY - stadiumRoofY) * 0.19f).coerceAtMost(playBottomY * 0.56f)
            val farCreaseY = horizonY + (playBottomY - horizonY) * 0.08f
            val stumpsY = (playBottomY - 18.dp.toPx()).coerceAtLeast(farCreaseY + (playBottomY - farCreaseY) * 0.74f)
            val nearCreaseY = stumpsY - ((stumpsY - farCreaseY) * 0.11f).coerceIn(18.dp.toPx(), 34.dp.toPx())

            val nearHalfW = minOf(w * 0.27f, h * 0.25f, 155.dp.toPx()).coerceAtLeast(64.dp.toPx())
            val farHalfW = (nearHalfW * 0.34f).coerceIn(22.dp.toPx(), 54.dp.toPx())
            val characterScale = ((playBottomY - farCreaseY) / 360.dp.toPx()).coerceIn(0.74f, 1.22f)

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

            // Visible open sky band strictly below scoreboard header and above stadium roof
            val minLightGapPx = if (h < 520.dp.toPx()) 10.dp.toPx() else 16.dp.toPx()
            val floodlightSafeTopY = (headerBottomDp.toPx() + minLightGapPx)
                .coerceAtMost((stadiumRoofY - 36.dp.toPx()).coerceAtLeast(h * 0.08f))
            val skySafeTopY = (bannerTopPadding.toPx() + 2.dp.toPx()).coerceAtLeast(floodlightSafeTopY)
            val skyOpenBottomY = (stadiumRoofY - 10.dp.toPx()).coerceAtLeast(skySafeTopY + 12.dp.toPx())
            val cloudY = (skySafeTopY + (skyOpenBottomY - skySafeTopY) * 0.48f)
                .coerceIn(skySafeTopY + 6.dp.toPx(), (stadiumRoofY - 12.dp.toPx()).coerceAtLeast(skySafeTopY + 6.dp.toPx()))

            // 4 International Stadium Floodlight Pylons rising behind the stadium bowl + fluffy clouds
            drawStadiumFloodlight(
                base = Offset(w * 0.22f, stadiumRoofY + 10.dp.toPx()),
                w = w,
                h = h,
                lightOnFactor = nightFactor,
                towerScale = 0.80f,
                tiltDeg = 8f,
                maxTopY = floodlightSafeTopY
            )
            drawStadiumFloodlight(
                base = Offset(w * 0.78f, stadiumRoofY + 10.dp.toPx()),
                w = w,
                h = h,
                lightOnFactor = nightFactor,
                towerScale = 0.80f,
                tiltDeg = -8f,
                maxTopY = floodlightSafeTopY
            )
            drawDoodleCloud(
                center = Offset(w * 0.36f, cloudY),
                radius = (w * 0.042f).coerceIn(12.dp.toPx(), 17.dp.toPx()),
                nightFactor = nightFactor
            )
            drawDoodleCloud(
                center = Offset(w * 0.64f, (cloudY + 3.dp.toPx()).coerceAtMost((stadiumRoofY - 12.dp.toPx()).coerceAtLeast(skySafeTopY + 6.dp.toPx()))),
                radius = (w * 0.045f).coerceIn(13.dp.toPx(), 18.dp.toPx()),
                nightFactor = nightFactor
            )
            drawStadiumFloodlight(
                base = Offset(w * 0.085f, stadiumRoofY + 12.dp.toPx()),
                w = w,
                h = h,
                lightOnFactor = nightFactor,
                towerScale = 1.0f,
                tiltDeg = 13f,
                maxTopY = floodlightSafeTopY
            )
            drawStadiumFloodlight(
                base = Offset(w * 0.915f, stadiumRoofY + 12.dp.toPx()),
                w = w,
                h = h,
                lightOnFactor = nightFactor,
                towerScale = 1.0f,
                tiltDeg = -13f,
                maxTopY = floodlightSafeTopY
            )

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

            // 2. Authentic International Multi-Tiered Cricket Stadium Bowl, Canopy Roof & Pavilion
            drawStadiumStands(
                w = w,
                roofY = stadiumRoofY,
                horizonY = horizonY,
                runs = state.runs,
                wickets = state.wickets,
                cheering = state.crowdCheerTimer > 0f,
                cheerTimer = state.crowdCheerTimer,
                nightFactor = nightFactor
            )

            // 3. International Stadium Outfield Grass (Radial Sunburst + Circular Mowed Rings)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(PitchTurfDark, PitchTurfLight, PitchTurfDeep),
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            // Signature broadcast radial sunburst mowing wedges fanning out across the oval outfield
            val sunburstCenter = Offset(w * 0.5f, horizonY + (h - horizonY) * 0.20f)
            val wedgeCount = 12
            for (wi in 0 until wedgeCount) {
                if (wi % 2 == 0) {
                    val startFrac = wi.toFloat() / wedgeCount
                    val endFrac = (wi + 1).toFloat() / wedgeCount
                    val a1 = -0.15f + startFrac * (PI.toFloat() + 0.30f)
                    val a2 = -0.15f + endFrac * (PI.toFloat() + 0.30f)
                    val rayLen = maxOf(w, h) * 1.15f
                    val wedgePath = Path().apply {
                        moveTo(sunburstCenter.x, sunburstCenter.y)
                        lineTo(sunburstCenter.x + cos(a1) * rayLen, sunburstCenter.y + sin(a1) * rayLen)
                        lineTo(sunburstCenter.x + cos(a2) * rayLen, sunburstCenter.y + sin(a2) * rayLen)
                        close()
                    }
                    drawPath(
                        path = wedgePath,
                        color = PitchTurfDeep.copy(alpha = 0.14f)
                    )
                }
            }

            // Concentric circular mowed grass rings curving smoothly around the stadium ground
            val bandCount = 8
            val bandH = (h - horizonY) / bandCount
            for (i in 0 until bandCount) {
                if (i % 2 == 0) {
                    val yTop = horizonY + i * bandH
                    val yBot = yTop + bandH
                    val arch = h * 0.020f
                    val turfBand = Path().apply {
                        moveTo(0f, yTop + arch)
                        quadraticTo(w * 0.5f, yTop - arch, w, yTop + arch)
                        lineTo(w, yBot + arch)
                        quadraticTo(w * 0.5f, yBot - arch, 0f, yBot + arch)
                        close()
                    }
                    drawPath(
                        path = turfBand,
                        color = Color.White.copy(alpha = 0.048f)
                    )
                }
            }

            // 30-yard inner fielding restriction oval around the central pitch square
            val ovalWidth = minOf(w * 0.76f, nearHalfW * 3.1f)
            drawOval(
                color = CreaseChalk.copy(alpha = 0.38f),
                topLeft = Offset(w * 0.5f - ovalWidth * 0.5f, farCreaseY - 12.dp.toPx()),
                size = Size(ovalWidth, (nearCreaseY - farCreaseY) + 50.dp.toPx()),
                style = Stroke(
                    width = 1.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                )
            )

            // Night stadium ambience + crisp cool-white LED illumination across pitch & stands
            if (nightFactor > 0.02f) {
                drawRect(
                    color = NightSkyTop.copy(alpha = 0.16f * nightFactor),
                    topLeft = Offset(0f, stadiumRoofY),
                    size = Size(w, h - stadiumRoofY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFEAF5FF).copy(alpha = 0.10f * nightFactor),
                            Color(0xFFC8E6FF).copy(alpha = 0.04f * nightFactor),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, (farCreaseY + nearCreaseY) * 0.5f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.5f, (farCreaseY + nearCreaseY) * 0.5f)
                )
            }

            // Stadium Perimeter LED Advertising Boards, Sightscreen & Front-Row Crowd
            drawDoodleCrowd(
                width = w,
                horizonY = horizonY,
                cheering = state.crowdCheerTimer > 0f,
                cheerTimer = state.crowdCheerTimer
            )

            // International Padded Boundary Cushions ("Toblerone" cushions) along the curved boundary rope
            val ropeStart = Offset(0f, horizonY + h * 0.16f)
            val ropeCtrl = Offset(w * 0.5f, horizonY + h * 0.004f)
            val ropeEnd = Offset(w, horizonY + h * 0.16f)
            val ropePath = Path().apply {
                moveTo(ropeStart.x, ropeStart.y)
                quadraticTo(ropeCtrl.x, ropeCtrl.y, ropeEnd.x, ropeEnd.y)
            }
            drawPath(
                path = ropePath,
                color = InkBlack.copy(alpha = 0.32f),
                style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = ropePath,
                color = CreaseChalk.copy(alpha = 0.88f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            val cushionColors = listOf(IndiaBlue, BoundaryGold, FourEmerald, ChalkWhite)
            val cushionCount = 24
            val cushionW = (w / cushionCount) * 0.76f
            val cushionH = 5.4.dp.toPx()
            for (ci in 0..cushionCount) {
                val u = ci.toFloat() / cushionCount
                val omt = 1f - u
                val cx = omt * omt * ropeStart.x + 2f * omt * u * ropeCtrl.x + u * u * ropeEnd.x
                val cy = omt * omt * ropeStart.y + 2f * omt * u * ropeCtrl.y + u * u * ropeEnd.y
                val dx = 2f * omt * (ropeCtrl.x - ropeStart.x) + 2f * u * (ropeEnd.x - ropeCtrl.x)
                val dy = 2f * omt * (ropeCtrl.y - ropeStart.y) + 2f * u * (ropeEnd.y - ropeCtrl.y)
                val angleDeg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = InkBlack.copy(alpha = 0.30f),
                        topLeft = Offset(cx - cushionW / 2f, cy - cushionH / 2f + 1.5.dp.toPx()),
                        size = Size(cushionW, cushionH),
                        cornerRadius = CornerRadius(1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = cushionColors[ci % cushionColors.size],
                        topLeft = Offset(cx - cushionW / 2f, cy - cushionH / 2f),
                        size = Size(cushionW, cushionH),
                        cornerRadius = CornerRadius(1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = InkBlack.copy(alpha = 0.55f),
                        topLeft = Offset(cx - cushionW / 2f, cy - cushionH / 2f),
                        size = Size(cushionW, cushionH),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
            }

            // 4. Center Pitch Square ("The Square") with adjacent practice strips + Main Match Pitch
            val squareTopHalfW = farHalfW * 2.55f
            val squareBotHalfW = nearHalfW * 1.95f
            val pitchSquarePath = Path().apply {
                moveTo(w * 0.5f - squareTopHalfW, farCreaseY)
                lineTo(w * 0.5f + squareTopHalfW, farCreaseY)
                lineTo(w * 0.5f + squareBotHalfW, stumpsY + 22.dp.toPx())
                lineTo(w * 0.5f - squareBotHalfW, stumpsY + 22.dp.toPx())
                close()
            }
            drawPath(
                path = pitchSquarePath,
                color = Color(0xFF4CA84E).copy(alpha = 0.42f)
            )
            // Adjacent unused/practice pitch strips left & right of the match pitch
            listOf(-1.68f, 1.68f).forEach { stripOffset ->
                val stripHalfTop = farHalfW * 0.62f
                val stripHalfBot = nearHalfW * 0.54f
                val topCenter = w * 0.5f + farHalfW * stripOffset
                val botCenter = w * 0.5f + nearHalfW * stripOffset * 0.90f
                val adjStrip = Path().apply {
                    moveTo(topCenter - stripHalfTop, farCreaseY + 2.dp.toPx())
                    lineTo(topCenter + stripHalfTop, farCreaseY + 2.dp.toPx())
                    lineTo(botCenter + stripHalfBot, stumpsY + 22.dp.toPx())
                    lineTo(botCenter - stripHalfBot, stumpsY + 22.dp.toPx())
                    close()
                }
                drawPath(
                    path = adjStrip,
                    color = PitchClayShadow.copy(alpha = 0.34f)
                )
                drawLine(
                    color = CreaseChalk.copy(alpha = 0.25f),
                    start = Offset(topCenter - stripHalfTop * 0.85f, farCreaseY + 6.dp.toPx()),
                    end = Offset(topCenter + stripHalfTop * 0.85f, farCreaseY + 6.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Main Match Clay Cricket Pitch with authentic crease box & scuff marks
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

            // 6. Fielders Set Around the Outfield (kept cleanly inside visible grass above bat button)
            val outfieldTopY = horizonY + 14.dp.toPx()
            val outfieldBotY = (playBottomY - 18.dp.toPx()).coerceAtLeast(outfieldTopY + 40.dp.toPx())
            val fielderSpanX = minOf(w, h * 1.35f)
            val ht = state.hitTrajectory
            val rt = state.returnThrow
            val targetBallX = if (rt.active) rt.fromEndX else ht.endX
            val targetBallZ = if (rt.active) rt.fromEndZ else ht.endZ
            val rawBallEnd = projectPitch(targetBallX, targetBallZ)
            val clampedBallEnd = Offset(
                rawBallEnd.x.coerceIn(24.dp.toPx(), w - 24.dp.toPx()),
                rawBallEnd.y.coerceIn(outfieldTopY, outfieldBotY)
            )
            state.fielders.forEach { fielder ->
                val homeFyNorm = ((fielder.homeY - 0.38f) / 0.47f).coerceIn(0.06f, 0.96f)
                val homeFx = (w * 0.5f + (fielder.homeX - 0.5f) * fielderSpanX)
                    .coerceIn(22.dp.toPx(), w - 22.dp.toPx())
                val homeFy = outfieldTopY + (outfieldBotY - outfieldTopY) * homeFyNorm
                val homePos = Offset(homeFx, homeFy)

                val atBallSpot = (fielder.isChasing ||
                    fielder.hasBallInHand ||
                    fielder.actionPose == FielderActionPose.THROWING_TO_BOWLER) &&
                    (ht.isCaught || ht.isFielded || rt.active)

                val fPos = if (atBallSpot) {
                    lerpOffset(homePos, clampedBallEnd, smoothStep(fielder.chaseProgress))
                } else {
                    val fyNorm = ((fielder.currentY - 0.38f) / 0.47f).coerceIn(0.06f, 0.96f)
                    val fx = (w * 0.5f + (fielder.currentX - 0.5f) * fielderSpanX)
                        .coerceIn(22.dp.toPx(), w - 22.dp.toPx())
                    val fy = outfieldTopY + (outfieldBotY - outfieldTopY) * fyNorm
                    Offset(fx, fy)
                }

                val depthNorm = ((fPos.y - outfieldTopY) / (outfieldBotY - outfieldTopY).coerceAtLeast(1f)).coerceIn(0f, 1f)
                val fScale = ((0.60f + 0.30f * depthNorm) * characterScale).coerceIn(0.54f, 0.98f)
                drawDoodleFielder(
                    baseCenter = fPos,
                    scale = fScale,
                    actionPose = fielder.actionPose,
                    hasBallInHand = fielder.hasBallInHand,
                    facingTowardPitchX = if (fPos.x < w * 0.5f) 1f else -1f,
                    animSeed = state.hitTrajectory.progress + fielder.id * 0.37f,
                    fielderId = fielder.id
                )
            }

            // 7. Far-End Stumps, Non-Striker & Animated Doodle Bowler
            drawStumps(
                center = Offset(w * 0.5f, farCreaseY),
                scale = 0.40f * characterScale,
                shatterProgress = 0f
            )
            val bowlerHasBall = state.phase == PlayPhase.BOWLER_RUN_UP ||
                state.phase == PlayPhase.READY_TO_START ||
                (rt.active && rt.progress >= 1f)
            val bowlerReceivingThrow = rt.active && rt.progress < 1f
            drawDoodleBowler(
                baseCenter = Offset(w * 0.5f - farHalfW * 0.55f, farCreaseY - 4.dp.toPx()),
                runUpProgress = state.bowlerRunUpProgress,
                isBallInFlight = state.phase == PlayPhase.BALL_IN_FLIGHT,
                bowlerHasBall = bowlerHasBall,
                isReceivingThrow = bowlerReceivingThrow,
                scale = characterScale
            )
            if (!state.runningState.active) {
                val nonStrikerPos = projectPitch(0.56f, 0.06f)
                drawRunningBatsman(
                    baseCenter = nonStrikerPos,
                    scale = 0.48f * characterScale,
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

            // 9. Hit Ball Flight Arc (visibly crosses boundary rope on 4, soars on 6, drops into hands on catch & stops at pickup!)
            if (state.hitTrajectory.active) {
                val t = ht.progress
                val curPos = if (ht.isCaught || ht.isFielded) {
                    val startPos = projectPitch(ht.startX, ht.startZ)
                    lerpOffset(startPos, clampedBallEnd, t)
                } else {
                    val curX = ht.startX + (ht.endX - ht.startX) * t
                    val curZ = ht.startZ + (ht.endZ - ht.startZ) * t
                    projectPitch(curX, curZ)
                }
                val arcHeight = when {
                    ht.isFour -> abs(sin(t * PI.toFloat() * 2.1f)) * (1f - t * 0.45f) * ht.peakHeight * 145.dp.toPx()
                    ht.isCaught -> {
                        val handHeightAtCatch = 24.dp.toPx() * characterScale * (t * t)
                        4f * ht.peakHeight * t * (1f - t) * 215.dp.toPx() + handHeightAtCatch
                    }
                    else -> 4f * ht.peakHeight * t * (1f - t) * 245.dp.toPx()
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

            // 9b. Visible Return Throw Arc from Fielder Back to Bowler
            if (rt.active && rt.progress < 1f) {
                val p = rt.progress
                val throwSideOffset = if (clampedBallEnd.x < w * 0.5f) 6.dp.toPx() else -6.dp.toPx()
                val startThrowPos = Offset(
                    clampedBallEnd.x + throwSideOffset,
                    clampedBallEnd.y - 26.dp.toPx() * characterScale
                )
                val bowlerBasePos = Offset(w * 0.5f - farHalfW * 0.55f, farCreaseY - 4.dp.toPx())
                val bowlerCatchPos = Offset(
                    bowlerBasePos.x + 2.dp.toPx() * characterScale,
                    bowlerBasePos.y - 24.dp.toPx() * characterScale
                )
                val groundNow = lerpOffset(clampedBallEnd, bowlerBasePos, p)
                val airNow = lerpOffset(startThrowPos, bowlerCatchPos, p)
                val throwArcLift = sin(p * PI.toFloat()) * 62.dp.toPx() * characterScale
                val throwBallRadius = (6.8f - 3.4f * p).dp.toPx() * characterScale

                drawOval(
                    color = InkBlack.copy(alpha = 0.18f),
                    topLeft = Offset(groundNow.x - throwBallRadius * 0.8f, groundNow.y - throwBallRadius * 0.3f),
                    size = Size(throwBallRadius * 1.6f, throwBallRadius * 0.6f)
                )
                drawCricketBall(
                    center = Offset(airNow.x, airNow.y - throwArcLift),
                    radius = throwBallRadius,
                    rotationDeg = p * 720f
                )
            }

            // 10. Near-End Stumps
            drawStumps(
                center = Offset(w * 0.5f, stumpsY),
                scale = 0.96f * characterScale,
                shatterProgress = state.stumpShatterProgress
            )

            // 11. Animated Doodle Batsman (or Both Batsmen Running Between Wickets!)
            if (state.runningState.active) {
                val r = state.runningState
                val strikerPos = projectPitch(-0.56f, r.strikerZ)
                val strikerScale = ((0.48f + 0.50f * r.strikerZ) * characterScale).coerceIn(0.42f, 1.10f)
                drawRunningBatsman(
                    baseCenter = strikerPos,
                    scale = strikerScale,
                    stridePhase = r.progress * r.totalRuns * 4f,
                    isRunning = true
                )

                val nonStrikerPos = projectPitch(0.56f, r.nonStrikerZ)
                val nonStrikerScale = ((0.48f + 0.50f * r.nonStrikerZ) * characterScale).coerceIn(0.42f, 1.10f)
                drawRunningBatsman(
                    baseCenter = nonStrikerPos,
                    scale = nonStrikerScale,
                    stridePhase = r.progress * r.totalRuns * 4f + 0.5f,
                    isRunning = true
                )
            } else {
                drawDoodleBatsman(
                    creaseCenter = Offset(w * 0.5f - nearHalfW * 0.30f, nearCreaseY + 6.dp.toPx() * characterScale),
                    swingProgress = state.batSwingProgress,
                    isSwinging = state.isSwinging,
                    shotType = state.activeShotType,
                    isOut = state.phase == PlayPhase.WICKET_SHATTER,
                    scale = characterScale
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
            val calloutFontSize = if (bannerTopPadding < 92.dp) {
                if (isNumericCallout) 24.sp else 19.sp
            } else {
                if (isNumericCallout) 29.sp else 23.sp
            }
            Text(
                text = state.calloutBanner,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = calloutFontSize,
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
    lightOnFactor: Float,
    towerScale: Float = 1.0f,
    tiltDeg: Float = 10f,
    maxTopY: Float = 0f
) {
    val bankW = (w * 0.115f).coerceIn(32.dp.toPx(), 58.dp.toPx()) * towerScale
    val bankH = (22.dp * towerScale).toPx()
    val tiltRad = abs(tiltDeg) * (PI / 180.0)
    val halfHeadExtentY = (bankW / 2f) * sin(tiltRad).toFloat() +
        (bankH / 2f) * cos(tiltRad).toFloat() +
        3.dp.toPx() * towerScale

    val desiredMastH = (h * 0.125f) * towerScale
    val maxAllowedHeadCenterY = maxTopY + halfHeadExtentY
    val maxAllowedMastH = (base.y - maxAllowedHeadCenterY).coerceAtLeast(18.dp.toPx())
    val mastH = minOf(desiredMastH, maxAllowedMastH)

    val headCenter = Offset(base.x, base.y - mastH)
    val baseHalfW = (w * 0.017f).coerceIn(5.5.dp.toPx(), 10.dp.toPx()) * towerScale
    val topHalfW = baseHalfW * 0.42f

    // 1. Tapered Steel Lattice Pylon Mast (with diagonal truss X-bracing & service catwalk collar)
    val mastOutline = Path().apply {
        moveTo(base.x - baseHalfW, base.y)
        lineTo(base.x - topHalfW, headCenter.y + 4.dp.toPx() * towerScale)
        lineTo(base.x + topHalfW, headCenter.y + 4.dp.toPx() * towerScale)
        lineTo(base.x + baseHalfW, base.y)
        close()
    }
    drawPath(path = mastOutline, color = ScoreboardSlate.copy(alpha = 0.42f))

    // Left & right main steel mast chords
    drawLine(
        color = ScoreboardSlate,
        start = Offset(base.x - baseHalfW, base.y),
        end = Offset(base.x - topHalfW, headCenter.y + 4.dp.toPx() * towerScale),
        strokeWidth = (2.4.dp * towerScale).toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = ScoreboardSlate,
        start = Offset(base.x + baseHalfW, base.y),
        end = Offset(base.x + topHalfW, headCenter.y + 4.dp.toPx() * towerScale),
        strokeWidth = (2.4.dp * towerScale).toPx(),
        cap = StrokeCap.Round
    )

    // Lattice truss X-bracing bays
    val bays = 5
    for (b in 0 until bays) {
        val t0 = b.toFloat() / bays
        val t1 = (b + 1).toFloat() / bays
        val y0 = base.y - mastH * t0
        val y1 = base.y - mastH * t1
        val hw0 = baseHalfW + (topHalfW - baseHalfW) * t0
        val hw1 = baseHalfW + (topHalfW - baseHalfW) * t1
        drawLine(
            color = ScoreboardSlate.copy(alpha = 0.85f),
            start = Offset(base.x - hw0, y0),
            end = Offset(base.x + hw1, y1),
            strokeWidth = (1.1.dp * towerScale).toPx()
        )
        drawLine(
            color = ScoreboardSlate.copy(alpha = 0.85f),
            start = Offset(base.x + hw0, y0),
            end = Offset(base.x - hw1, y1),
            strokeWidth = (1.1.dp * towerScale).toPx()
        )
        drawLine(
            color = Color(0xFF9FB2C4).copy(alpha = 0.70f),
            start = Offset(base.x - hw1, y1),
            end = Offset(base.x + hw1, y1),
            strokeWidth = (1.0.dp * towerScale).toPx()
        )
    }

    // Neck service catwalk platform under the floodlight bank
    val collarW = topHalfW * 2.8f
    drawLine(
        color = Color(0xFFCAD7E3),
        start = Offset(headCenter.x - collarW, headCenter.y + 8.dp.toPx() * towerScale),
        end = Offset(headCenter.x + collarW, headCenter.y + 8.dp.toPx() * towerScale),
        strokeWidth = (2.2.dp * towerScale).toPx(),
        cap = StrokeCap.Round
    )

    // 2. International Stadium Floodlight Reflector Bank (5700K Pure Cool-White LED array, ON Day & Night)
    // Crisp pure cool-white stadium LED corona (brightly ON during both day & night, no yellow/gold tint)
    val coreAlpha = 0.68f + lightOnFactor * 0.26f
    val glowAlpha = 0.52f + lightOnFactor * 0.34f
    val glowRadius = bankW * 0.86f
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = coreAlpha),
                0.35f to Color(0xFFEAF5FF).copy(alpha = glowAlpha * 0.72f),
                0.72f to Color(0xFFC8E6FF).copy(alpha = glowAlpha * 0.28f),
                1.0f to Color.Transparent
            ),
            center = headCenter,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = headCenter
    )

    rotate(degrees = tiltDeg, pivot = headCenter) {
        // Outer metallic stadium light housing frame
        val hoodTop = headCenter.y - bankH / 2f
        val hoodLeft = headCenter.x - bankW / 2f
        drawRoundRect(
            color = ScoreboardSlate,
            topLeft = Offset(hoodLeft, hoodTop),
            size = Size(bankW, bankH),
            cornerRadius = CornerRadius(4.dp.toPx() * towerScale)
        )
        // Bright metallic LED reflector bezel with cool-white inner bounce light
        val bezelPad = 1.6.dp.toPx() * towerScale
        drawRoundRect(
            color = Color(0xFF334759),
            topLeft = Offset(hoodLeft + bezelPad, hoodTop + bezelPad),
            size = Size(bankW - bezelPad * 2f, bankH - bezelPad * 2f),
            cornerRadius = CornerRadius(2.5.dp.toPx() * towerScale)
        )
        drawRoundRect(
            color = Color(0xFFEAF5FF).copy(alpha = 0.18f + lightOnFactor * 0.14f),
            topLeft = Offset(hoodLeft + bezelPad, hoodTop + bezelPad),
            size = Size(bankW - bezelPad * 2f, bankH - bezelPad * 2f),
            cornerRadius = CornerRadius(2.5.dp.toPx() * towerScale)
        )
        // Top visor lip of the floodlight frame
        drawLine(
            color = Color(0xFFEAF5FF),
            start = Offset(hoodLeft - 1.dp.toPx(), hoodTop),
            end = Offset(hoodLeft + bankW + 1.dp.toPx(), hoodTop),
            strokeWidth = (2.2.dp * towerScale).toPx(),
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = InkBlack,
            topLeft = Offset(hoodLeft, hoodTop),
            size = Size(bankW, bankH),
            cornerRadius = CornerRadius(4.dp.toPx() * towerScale),
            style = Stroke(width = (1.4.dp * towerScale).toPx())
        )

        // 3 rows x 5 columns high-intensity 5700K pure cool-white LED floodlight emitters (ON day & night)
        val rows = 3
        val cols = 5
        val innerPadX = bankW * 0.14f
        val innerPadY = bankH * 0.20f
        val stepX = (bankW - innerPadX * 2f) / (cols - 1)
        val stepY = (bankH - innerPadY * 2f) / (rows - 1)
        val bulbRadius = (1.9.dp * towerScale).toPx()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val bx = hoodLeft + innerPadX + c * stepX
                val by = hoodTop + innerPadY + r * stepY
                val bc = Offset(bx, by)
                drawCircle(
                    color = Color(0xFFC8E6FF).copy(alpha = 0.88f),
                    radius = bulbRadius * 1.38f,
                    center = bc
                )
                drawCircle(
                    color = Color(0xFFEAF5FF),
                    radius = bulbRadius * 1.05f,
                    center = bc
                )
                drawCircle(
                    color = Color.White,
                    radius = bulbRadius * 0.65f,
                    center = bc
                )
            }
        }
    }
}

private fun DrawScope.drawStadiumStands(
    w: Float,
    roofY: Float,
    horizonY: Float,
    runs: Int,
    wickets: Int,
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

    // Giant Stadium Jumbotron / LED Replay Screen mounted cleanly on the right upper stand wing
    val screenW = (w * 0.145f).coerceIn(44.dp.toPx(), 78.dp.toPx())
    val screenH = (bowlH * 0.22f).coerceIn(13.dp.toPx(), 20.dp.toPx())
    val screenLeft = w * 0.80f - screenW / 2f
    val screenTop = roofY + roofDepth * 0.72f
    drawRoundRect(
        color = Color(0xFF0E1720),
        topLeft = Offset(screenLeft, screenTop),
        size = Size(screenW, screenH),
        cornerRadius = CornerRadius(3.dp.toPx())
    )
    // Glowing stadium screen inner display bars
    drawRoundRect(
        color = IndiaBlueDark.copy(alpha = 0.92f),
        topLeft = Offset(screenLeft + 2.dp.toPx(), screenTop + 2.dp.toPx()),
        size = Size(screenW - 4.dp.toPx(), screenH - 4.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
    val screenAccent = if (cheering) SixerOrange else BoundaryGold
    drawLine(
        color = screenAccent,
        start = Offset(screenLeft + 5.dp.toPx(), screenTop + screenH * 0.38f),
        end = Offset(screenLeft + screenW - 5.dp.toPx(), screenTop + screenH * 0.38f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    val barProgress = ((runs % 50) / 50f).coerceIn(0.18f, 1f)
    drawLine(
        color = FourEmerald,
        start = Offset(screenLeft + 5.dp.toPx(), screenTop + screenH * 0.68f),
        end = Offset(screenLeft + 5.dp.toPx() + (screenW - 10.dp.toPx()) * barProgress, screenTop + screenH * 0.68f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = ChalkWhite.copy(alpha = 0.75f),
        topLeft = Offset(screenLeft, screenTop),
        size = Size(screenW, screenH),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Broadcast Camera / Commentary Deck on left upper stand wing for international stadium symmetry
    val camW = (w * 0.11f).coerceIn(34.dp.toPx(), 60.dp.toPx())
    val camH = screenH * 0.85f
    val camLeft = w * 0.20f - camW / 2f
    val camTop = screenTop + 1.dp.toPx()
    drawRoundRect(
        color = ScoreboardSlate,
        topLeft = Offset(camLeft, camTop),
        size = Size(camW, camH),
        cornerRadius = CornerRadius(3.dp.toPx())
    )
    drawRoundRect(
        color = if (wickets > 0) WicketCrimson.copy(alpha = 0.85f) else FourEmerald.copy(alpha = 0.85f),
        topLeft = Offset(camLeft + 3.dp.toPx(), camTop + 3.dp.toPx()),
        size = Size(camW - 6.dp.toPx(), camH * 0.35f),
        cornerRadius = CornerRadius(1.5.dp.toPx())
    )
    drawRoundRect(
        color = InkBlack,
        topLeft = Offset(camLeft, camTop),
        size = Size(camW, camH),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx())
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
        val step = (19.dp.toPx() * scale).coerceAtLeast(14.dp.toPx())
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

    val step = 24.dp.toPx()
    val colors = listOf(SixerOrange, BoundaryGold, FourEmerald, CricketBallRed, PaperCream)
    var x = 14.dp.toPx()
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

