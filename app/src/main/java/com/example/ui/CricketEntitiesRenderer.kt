package com.example.ui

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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.game.CricketShotType
import com.example.game.FielderActionPose
import com.example.ui.theme.AustraliaGold
import com.example.ui.theme.AustraliaGreen
import com.example.ui.theme.AustraliaGreenDark
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CricketBallRed
import com.example.ui.theme.IndiaBlue
import com.example.ui.theme.IndiaBlueDark
import com.example.ui.theme.IndiaGreen
import com.example.ui.theme.IndiaSaffron
import com.example.ui.theme.InkBlack
import com.example.ui.theme.SixerOrange
import com.example.ui.theme.SkinCream
import com.example.ui.theme.WicketCrimson
import com.example.ui.theme.WillowWood
import com.example.ui.theme.WillowWoodDark
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

internal fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(lerpFloat(a.x, b.x, t), lerpFloat(a.y, b.y, t))

internal fun smoothStep(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

private data class QuadOffsets(
    val a: Offset,
    val b: Offset,
    val c: Offset,
    val d: Offset
)

private val CricketBallCrimsonDeep = Color(0xFF7D0D1A)
private val CricketBallRim = Color(0xFF3E050B)
private val CricketBallShine = Color(0xFFFF7A85)
private val WillowHighlight = Color(0xFFFCF2DA)
private val WillowMidShadow = Color(0xFFCE9D5D)
private val PadShadow = Color(0xFFD6E0EA)
private val HairDark = Color(0xFF231F20)
private val TitaniumGrille = Color(0xFF28323B)

private fun skinPaletteFor(id: Int): Pair<Color, Color> = when (id % 3) {
    0 -> SkinCream to Color(0xFFE0BA8D)
    1 -> Color(0xFFF2C89E) to Color(0xFFC89364)
    else -> Color(0xFFDDA577) to Color(0xFFB07449)
}

internal fun DrawScope.drawCricketBall(
    center: Offset,
    radius: Float,
    rotationDeg: Float
) {
    val ballPath = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = center.x - radius,
                top = center.y - radius,
                right = center.x + radius,
                bottom = center.y + radius
            )
        )
    }

    // 3D polished leather sphere shading
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CricketBallShine,
                CricketBallRed,
                CricketBallCrimsonDeep
            ),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f),
            radius = radius * 1.40f
        ),
        radius = radius,
        center = center
    )

    // Raised stitched equator seam clipped cleanly to the ball sphere
    clipPath(ballPath) {
        rotate(degrees = rotationDeg, pivot = center) {
            val seamDarkW = (radius * 0.30f).coerceAtLeast(1.8f)
            drawLine(
                color = Color(0xFF530811),
                start = Offset(center.x - radius * 1.05f, center.y),
                end = Offset(center.x + radius * 1.05f, center.y),
                strokeWidth = seamDarkW,
                cap = StrokeCap.Butt
            )

            // Twin parallel rows of white leather stitches
            val stitchOffset = (radius * 0.12f).coerceAtLeast(0.8f)
            val stitchW = (radius * 0.13f).coerceAtLeast(1.0f)
            val dashOn = (radius * 0.28f).coerceAtLeast(2.0f)
            val dashOff = (radius * 0.18f).coerceAtLeast(1.4f)
            val stitchEffect = PathEffect.dashPathEffect(floatArrayOf(dashOn, dashOff), 0f)

            drawLine(
                color = ChalkWhite.copy(alpha = 0.94f),
                start = Offset(center.x - radius * 0.98f, center.y - stitchOffset),
                end = Offset(center.x + radius * 0.98f, center.y - stitchOffset),
                strokeWidth = stitchW,
                pathEffect = stitchEffect,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ChalkWhite.copy(alpha = 0.94f),
                start = Offset(center.x - radius * 0.98f, center.y + stitchOffset),
                end = Offset(center.x + radius * 0.98f, center.y + stitchOffset),
                strokeWidth = stitchW,
                pathEffect = stitchEffect,
                cap = StrokeCap.Round
            )
        }

        // Subtle glossy lacquer shine crescent
        drawCircle(
            color = Color.White.copy(alpha = 0.32f),
            radius = radius * 0.24f,
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
        )
    }

    drawCircle(
        color = CricketBallRim,
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.13f).coerceAtLeast(1.1f))
    )
}

internal fun DrawScope.drawStumps(
    center: Offset,
    scale: Float,
    shatterProgress: Float
) {
    val stumpSpacing = 11.5.dp.toPx() * scale
    val stumpHeight = 46.dp.toPx() * scale
    val stumpWidth = 4.2.dp.toPx() * scale
    val progress = shatterProgress.coerceIn(0f, 1f)
    val isHit = progress > 0.01f

    // Ground contact shadow beneath the three stumps
    if (progress < 0.7f) {
        val shadowAlpha = (0.28f * (1f - progress / 0.7f)).coerceIn(0f, 0.28f)
        drawOval(
            color = InkBlack.copy(alpha = shadowAlpha),
            topLeft = Offset(center.x - stumpSpacing * 1.45f, center.y - 2.dp.toPx() * scale),
            size = Size(stumpSpacing * 2.9f, 5.2.dp.toPx() * scale)
        )
    }

    // Zing LED burst glow when ball strikes the stumps
    if (progress in 0.01f..0.60f) {
        val burstAlpha = (1f - (progress / 0.60f)).coerceIn(0f, 1f)
        val burstRadius = (16.dp + 32.dp * progress).toPx() * scale
        val burstCenter = Offset(center.x, center.y - stumpHeight * 0.50f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    WicketCrimson.copy(alpha = burstAlpha * 0.50f),
                    BoundaryGold.copy(alpha = burstAlpha * 0.25f),
                    Color.Transparent
                ),
                center = burstCenter,
                radius = burstRadius
            ),
            radius = burstRadius,
            center = burstCenter
        )
        for (ray in 0 until 8) {
            val rad = (ray * 45f) * (PI.toFloat() / 180f)
            drawLine(
                color = if (ray % 2 == 0) SixerOrange.copy(alpha = burstAlpha) else BoundaryGold.copy(alpha = burstAlpha),
                start = Offset(
                    burstCenter.x + cos(rad) * (burstRadius * 0.30f),
                    burstCenter.y + sin(rad) * (burstRadius * 0.30f)
                ),
                end = Offset(
                    burstCenter.x + cos(rad) * burstRadius,
                    burstCenter.y + sin(rad) * burstRadius
                ),
                strokeWidth = 2.4.dp.toPx() * scale,
                cap = StrokeCap.Round
            )
        }
    }

    val offsets = listOf(-stumpSpacing, 0f, stumpSpacing)
    val shatterAngles = listOf(-265f, 385f, 305f)
    val shatterPushX = listOf(-72.dp.toPx() * scale, 16.dp.toPx() * scale, 78.dp.toPx() * scale)
    val shatterPeakArcY = listOf(84.dp.toPx() * scale, 114.dp.toPx() * scale, 76.dp.toPx() * scale)
    val shatterDropY = listOf(12.dp.toPx() * scale, 6.dp.toPx() * scale, 16.dp.toPx() * scale)

    offsets.forEachIndexed { idx, dx ->
        val arcLift = sin(progress * PI.toFloat()) * shatterPeakArcY[idx]
        val cx = center.x + dx + shatterPushX[idx] * progress
        val cy = center.y - arcLift + shatterDropY[idx] * (progress * progress)
        val angle = shatterAngles[idx] * progress
        val left = cx - stumpWidth / 2f
        val top = cy - stumpHeight

        rotate(degrees = angle, pivot = Offset(cx, cy - stumpHeight * 0.5f)) {
            // Cylindrical 3D shaded stump body
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(WillowHighlight, WillowWood, WillowMidShadow),
                    startX = left,
                    endX = left + stumpWidth
                ),
                topLeft = Offset(left, top),
                size = Size(stumpWidth, stumpHeight),
                cornerRadius = CornerRadius(1.8.dp.toPx() * scale)
            )

            // Zing LED top cap & illuminated collar band (flashes bright crimson on hit)
            val zingColor = if (isHit) Color(0xFFFF2E43) else Color(0xFFE03A4B)
            drawRoundRect(
                color = zingColor,
                topLeft = Offset(left + stumpWidth * 0.08f, top + stumpHeight * 0.14f),
                size = Size(stumpWidth * 0.84f, stumpHeight * 0.12f),
                cornerRadius = CornerRadius(0.8.dp.toPx() * scale)
            )
            // Lower sponsor collar band on stump
            drawRect(
                color = Color(0xFF1F2D3A),
                topLeft = Offset(left + stumpWidth * 0.08f, top + stumpHeight * 0.54f),
                size = Size(stumpWidth * 0.84f, stumpHeight * 0.16f)
            )
            drawRect(
                color = BoundaryGold.copy(alpha = 0.85f),
                topLeft = Offset(left + stumpWidth * 0.08f, top + stumpHeight * 0.58f),
                size = Size(stumpWidth * 0.84f, stumpHeight * 0.05f)
            )
            // Domed wooden bail-groove cap
            drawRoundRect(
                color = WillowWoodDark,
                topLeft = Offset(left, top),
                size = Size(stumpWidth, 2.6.dp.toPx() * scale),
                cornerRadius = CornerRadius(1.2.dp.toPx() * scale)
            )

            drawRoundRect(
                color = InkBlack.copy(alpha = 0.78f),
                topLeft = Offset(left, top),
                size = Size(stumpWidth, stumpHeight),
                cornerRadius = CornerRadius(1.8.dp.toPx() * scale),
                style = Stroke(width = 1.2.dp.toPx() * scale)
            )
        }
    }

    // Authentic Turned Cricket Bails (Center barrel + tapered spigots + Zing LED flash on hit)
    val bailArcLeft = sin(progress * PI.toFloat()) * 124.dp.toPx() * scale
    val bailArcRight = sin(progress * PI.toFloat()) * 108.dp.toPx() * scale
    val bailSpreadLeft = 56.dp.toPx() * scale * progress
    val bailSpreadRight = 62.dp.toPx() * scale * progress
    val bailBaseY = center.y - stumpHeight - 1.2.dp.toPx() * scale

    val leftBailCenter = Offset(center.x - stumpSpacing * 0.5f - bailSpreadLeft, bailBaseY - bailArcLeft)
    drawRealBail(
        center = leftBailCenter,
        spanHalfWidth = stumpSpacing * 0.46f,
        scale = scale,
        angleDeg = -540f * progress,
        isLit = isHit
    )

    val rightBailCenter = Offset(center.x + stumpSpacing * 0.5f + bailSpreadRight, bailBaseY - bailArcRight)
    drawRealBail(
        center = rightBailCenter,
        spanHalfWidth = stumpSpacing * 0.46f,
        scale = scale,
        angleDeg = 620f * progress,
        isLit = isHit
    )
}

private fun DrawScope.drawRealBail(
    center: Offset,
    spanHalfWidth: Float,
    scale: Float,
    angleDeg: Float,
    isLit: Boolean
) {
    rotate(degrees = angleDeg, pivot = center) {
        if (isLit) {
            drawCircle(
                color = Color(0xFFFF3B4E).copy(alpha = 0.65f),
                radius = 6.5.dp.toPx() * scale,
                center = center
            )
        }
        val spigotH = 2.0.dp.toPx() * scale
        // Tapered outer spigots resting on stump grooves
        drawRoundRect(
            color = WillowWoodDark,
            topLeft = Offset(center.x - spanHalfWidth, center.y - spigotH * 0.5f),
            size = Size(spanHalfWidth * 2f, spigotH),
            cornerRadius = CornerRadius(spigotH * 0.5f)
        )
        // Center thicker turned barrel
        val barrelW = spanHalfWidth * 1.12f
        val barrelH = 3.5.dp.toPx() * scale
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = if (isLit) {
                    listOf(Color(0xFFFF9AA2), Color(0xFFFF2E43))
                } else {
                    listOf(WillowHighlight, WillowWoodDark)
                },
                startY = center.y - barrelH * 0.5f,
                endY = center.y + barrelH * 0.5f
            ),
            topLeft = Offset(center.x - barrelW * 0.5f, center.y - barrelH * 0.5f),
            size = Size(barrelW, barrelH),
            cornerRadius = CornerRadius(barrelH * 0.5f)
        )
        drawRoundRect(
            color = InkBlack.copy(alpha = 0.72f),
            topLeft = Offset(center.x - barrelW * 0.5f, center.y - barrelH * 0.5f),
            size = Size(barrelW, barrelH),
            cornerRadius = CornerRadius(barrelH * 0.5f),
            style = Stroke(width = 0.9.dp.toPx() * scale)
        )
    }
}

internal fun DrawScope.drawRealCricketBat(
    pivotHand: Offset,
    batAngleDeg: Float,
    u: Float,
    compact: Boolean = false,
    widthBoost: Float = 1f
) {
    val handleLen = (if (compact) 9.5f else 13.0f) * u
    val handleW = (if (compact) 2.8f else 3.8f) * u * widthBoost
    val shoulderHalfW = (if (compact) 2.2f else 3.1f) * u * widthBoost
    val bellyHalfW = (if (compact) 4.1f else 5.8f) * u * widthBoost
    val bladeLen = (if (compact) 24.5f else 34.5f) * u

    val bladeTop = pivotHand.y + handleLen - 1.0f * u
    val bladeBot = bladeTop + bladeLen
    val swellY = bladeTop + bladeLen * 0.24f
    val toeCurveY = bladeBot - bladeLen * 0.12f

    rotate(degrees = batAngleDeg, pivot = pivotHand) {
        // Rubber top handle knob
        drawCircle(
            color = Color(0xFF1F2B38),
            radius = handleW * 0.72f,
            center = Offset(pivotHand.x, pivotHand.y - 0.8f * u)
        )

        // Cane handle with ribbed Team India grip
        drawRoundRect(
            color = IndiaBlueDark,
            topLeft = Offset(pivotHand.x - handleW * 0.5f, pivotHand.y),
            size = Size(handleW, handleLen),
            cornerRadius = CornerRadius(handleW * 0.45f)
        )
        for (band in 1..3) {
            val gy = pivotHand.y + handleLen * (band * 0.23f)
            drawLine(
                color = if (band == 2) IndiaSaffron else ChalkWhite.copy(alpha = 0.85f),
                start = Offset(pivotHand.x - handleW * 0.42f, gy),
                end = Offset(pivotHand.x + handleW * 0.42f, gy),
                strokeWidth = (if (compact) 0.9f else 1.3f) * u,
                cap = StrokeCap.Round
            )
        }
        drawRoundRect(
            color = InkBlack.copy(alpha = 0.72f),
            topLeft = Offset(pivotHand.x - handleW * 0.5f, pivotHand.y),
            size = Size(handleW, handleLen),
            cornerRadius = CornerRadius(handleW * 0.45f),
            style = Stroke(width = (if (compact) 0.9f else 1.2f) * u)
        )

        // Authentic contoured English Willow blade (tapered shoulders -> sweet spot belly -> curved toe)
        val bladePath = Path().apply {
            moveTo(pivotHand.x - shoulderHalfW, bladeTop)
            lineTo(pivotHand.x + shoulderHalfW, bladeTop)
            quadraticTo(pivotHand.x + bellyHalfW, bladeTop + bladeLen * 0.09f, pivotHand.x + bellyHalfW, swellY)
            lineTo(pivotHand.x + bellyHalfW * 0.94f, toeCurveY)
            quadraticTo(pivotHand.x + bellyHalfW * 0.84f, bladeBot, pivotHand.x, bladeBot)
            quadraticTo(pivotHand.x - bellyHalfW * 0.84f, bladeBot, pivotHand.x - bellyHalfW * 0.94f, toeCurveY)
            lineTo(pivotHand.x - bellyHalfW, swellY)
            quadraticTo(pivotHand.x - bellyHalfW, bladeTop + bladeLen * 0.09f, pivotHand.x - shoulderHalfW, bladeTop)
            close()
        }

        drawPath(
            path = bladePath,
            brush = Brush.horizontalGradient(
                colors = listOf(WillowHighlight, WillowWood, WillowMidShadow),
                startX = pivotHand.x - bellyHalfW,
                endX = pivotHand.x + bellyHalfW
            )
        )

        // Raised center willow spine ridge + V-splice chevron
        drawLine(
            color = WillowWoodDark.copy(alpha = 0.65f),
            start = Offset(pivotHand.x, bladeTop + 2.5f * u),
            end = Offset(pivotHand.x, bladeBot - 3.5f * u),
            strokeWidth = (if (compact) 1.0f else 1.4f) * u,
            cap = StrokeCap.Round
        )
        // V-splice throat line
        drawLine(
            color = WillowWoodDark,
            start = Offset(pivotHand.x - shoulderHalfW * 0.85f, bladeTop + 1.5f * u),
            end = Offset(pivotHand.x, bladeTop + bladeLen * 0.16f),
            strokeWidth = (if (compact) 0.8f else 1.2f) * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = WillowWoodDark,
            start = Offset(pivotHand.x + shoulderHalfW * 0.85f, bladeTop + 1.5f * u),
            end = Offset(pivotHand.x, bladeTop + bladeLen * 0.16f),
            strokeWidth = (if (compact) 0.8f else 1.2f) * u,
            cap = StrokeCap.Round
        )

        // Brand decal sticker on sweet spot
        val stickerTop = bladeTop + bladeLen * 0.24f
        val stickerH = bladeLen * 0.34f
        drawRoundRect(
            color = IndiaSaffron,
            topLeft = Offset(pivotHand.x - bellyHalfW * 0.45f, stickerTop),
            size = Size(bellyHalfW * 0.90f, stickerH),
            cornerRadius = CornerRadius(1.2f * u)
        )
        drawRoundRect(
            color = IndiaBlue,
            topLeft = Offset(pivotHand.x - bellyHalfW * 0.45f, stickerTop + stickerH * 0.45f),
            size = Size(bellyHalfW * 0.90f, stickerH * 0.26f),
            cornerRadius = CornerRadius(0.6f * u)
        )

        // Rubber toe guard at bottom of blade
        drawLine(
            color = Color(0xFF1F2B38),
            start = Offset(pivotHand.x - bellyHalfW * 0.62f, bladeBot - 0.8f * u),
            end = Offset(pivotHand.x + bellyHalfW * 0.62f, bladeBot - 0.8f * u),
            strokeWidth = (if (compact) 1.5f else 2.2f) * u,
            cap = StrokeCap.Round
        )

        drawPath(
            path = bladePath,
            color = InkBlack.copy(alpha = 0.82f),
            style = Stroke(
                width = (if (compact) 1.1f else 1.7f) * u,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

private fun DrawScope.drawHumanLimbSegment(
    start: Offset,
    end: Offset,
    thickness: Float,
    fillColor: Color,
    outlineWidth: Float
) {
    drawLine(
        color = InkBlack.copy(alpha = 0.85f),
        start = start,
        end = end,
        strokeWidth = thickness + outlineWidth * 1.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = fillColor,
        start = start,
        end = end,
        strokeWidth = thickness,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSpikedCricketShoe(
    foot: Offset,
    dirX: Float,
    unit: Float,
    primaryColor: Color = ChalkWhite,
    accentColor: Color = AustraliaGreen
) {
    val heelX = foot.x - dirX * 2.8f * unit
    val toeX = foot.x + dirX * 5.8f * unit
    val topY = foot.y - 2.6f * unit
    val soleY = foot.y + 1.8f * unit

    val shoePath = Path().apply {
        moveTo(heelX, soleY)
        lineTo(heelX, topY + 0.6f * unit)
        quadraticTo(foot.x, topY - 0.5f * unit, foot.x + dirX * 2.4f * unit, topY + 0.7f * unit)
        quadraticTo(toeX, foot.y - 0.2f * unit, toeX, soleY)
        close()
    }
    drawPath(path = shoePath, color = primaryColor)
    // Athletic midsole & team stripe
    drawLine(
        color = accentColor,
        start = Offset(heelX + dirX * 0.7f * unit, foot.y + 0.4f * unit),
        end = Offset(toeX - dirX * 0.9f * unit, foot.y + 0.9f * unit),
        strokeWidth = 1.4f * unit,
        cap = StrokeCap.Round
    )
    // Dark sole with spike cleats
    drawLine(
        color = Color(0xFF1F2B38),
        start = Offset(heelX, soleY),
        end = Offset(toeX, soleY),
        strokeWidth = 1.3f * unit,
        cap = StrokeCap.Round
    )
    drawPath(
        path = shoePath,
        color = InkBlack.copy(alpha = 0.80f),
        style = Stroke(width = 1.0f * unit, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawAthleticJerseyTorso(
    hipCenter: Offset,
    shoulderCenter: Offset,
    leftShoulder: Offset,
    rightShoulder: Offset,
    hipHalfW: Float,
    u: Float,
    primaryColor: Color,
    secondaryColor: Color,
    collarAccent: Color,
    chestStripeColor: Color
) {
    val torsoPath = Path().apply {
        moveTo(leftShoulder.x - 1.2f * u, leftShoulder.y - 1.6f * u)
        quadraticTo(shoulderCenter.x, shoulderCenter.y - 2.6f * u, rightShoulder.x + 1.2f * u, rightShoulder.y - 1.6f * u)
        lineTo(hipCenter.x + hipHalfW, hipCenter.y + 1.5f * u)
        lineTo(hipCenter.x - hipHalfW, hipCenter.y + 1.5f * u)
        close()
    }
    drawPath(
        path = torsoPath,
        brush = Brush.verticalGradient(
            colors = listOf(primaryColor, lerp(primaryColor, secondaryColor, 0.22f)),
            startY = shoulderCenter.y - 2f * u,
            endY = hipCenter.y + 2f * u
        )
    )

    // Athletic jersey side panels + V-neck collar
    clipPath(torsoPath) {
        drawLine(
            color = secondaryColor,
            start = Offset(leftShoulder.x, leftShoulder.y + 2f * u),
            end = Offset(hipCenter.x - hipHalfW * 0.86f, hipCenter.y + 1.5f * u),
            strokeWidth = 2.6f * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = secondaryColor,
            start = Offset(rightShoulder.x, rightShoulder.y + 2f * u),
            end = Offset(hipCenter.x + hipHalfW * 0.86f, hipCenter.y + 1.5f * u),
            strokeWidth = 2.6f * u,
            cap = StrokeCap.Round
        )
        // Diagonal chest athletic slash
        drawLine(
            color = chestStripeColor.copy(alpha = 0.90f),
            start = Offset(hipCenter.x - hipHalfW * 0.85f, hipCenter.y - 3.5f * u),
            end = Offset(hipCenter.x + hipHalfW * 0.85f, hipCenter.y - 6.8f * u),
            strokeWidth = 1.9f * u,
            cap = StrokeCap.Round
        )
        // Trouser waistband trim
        drawLine(
            color = secondaryColor,
            start = Offset(hipCenter.x - hipHalfW, hipCenter.y + 0.8f * u),
            end = Offset(hipCenter.x + hipHalfW, hipCenter.y + 0.8f * u),
            strokeWidth = 2.2f * u
        )
    }

    // Crisp V-neck polo collar
    val collarV = Path().apply {
        moveTo(shoulderCenter.x - 3.2f * u, shoulderCenter.y - 1.5f * u)
        lineTo(shoulderCenter.x, shoulderCenter.y + 2.4f * u)
        lineTo(shoulderCenter.x + 3.2f * u, shoulderCenter.y - 1.5f * u)
    }
    drawPath(
        path = collarV,
        color = collarAccent,
        style = Stroke(width = 1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    drawPath(
        path = torsoPath,
        color = InkBlack.copy(alpha = 0.82f),
        style = Stroke(width = 1.4f * u, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawRealisticPlayerHead(
    headCenter: Offset,
    headR: Float,
    u: Float,
    facingX: Float,
    skinTone: Color,
    skinShadow: Color,
    capColor: Color,
    capTrim: Color,
    capBrimColor: Color,
    hasSunglasses: Boolean,
    hasBeard: Boolean
) {
    // Athletic oval human head (ears + shaded jawline)
    drawCircle(skinShadow, headR * 0.24f, Offset(headCenter.x - headR * 0.95f, headCenter.y + 0.4f * u))
    drawCircle(skinShadow, headR * 0.24f, Offset(headCenter.x + headR * 0.95f, headCenter.y + 0.4f * u))

    val faceRect = Size(headR * 1.88f, headR * 2.06f)
    val faceTopLeft = Offset(headCenter.x - faceRect.width * 0.5f, headCenter.y - faceRect.height * 0.5f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skinTone, skinShadow),
            center = Offset(headCenter.x - headR * 0.20f, headCenter.y - headR * 0.25f),
            radius = headR * 1.45f
        ),
        topLeft = faceTopLeft,
        size = faceRect
    )
    drawOval(
        color = InkBlack.copy(alpha = 0.80f),
        topLeft = faceTopLeft,
        size = faceRect,
        style = Stroke(width = 1.2f * u)
    )

    // Hair sides below cap
    drawArc(
        color = HairDark,
        startAngle = 155f,
        sweepAngle = 230f,
        useCenter = false,
        topLeft = faceTopLeft,
        size = Size(faceRect.width, faceRect.height * 0.72f),
        style = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
    )

    // Athletic beard/stubble on jaw if enabled
    if (hasBeard) {
        drawArc(
            color = HairDark.copy(alpha = 0.82f),
            startAngle = 22f,
            sweepAngle = 136f,
            useCenter = false,
            topLeft = Offset(faceTopLeft.x + 1.0f * u, faceTopLeft.y + faceRect.height * 0.34f),
            size = Size(faceRect.width - 2.0f * u, faceRect.height * 0.62f),
            style = Stroke(width = 2.0f * u, cap = StrokeCap.Round)
        )
    }

    val lookShift = facingX * 0.8f * u
    val eyeY = headCenter.y - 0.1f * u
    if (hasSunglasses) {
        // Sporty wrap-around cricket sunglasses
        drawRoundRect(
            color = Color(0xFF141D26),
            topLeft = Offset(headCenter.x - 4.4f * u + lookShift, eyeY - 1.5f * u),
            size = Size(3.8f * u, 2.5f * u),
            cornerRadius = CornerRadius(1.0f * u)
        )
        drawRoundRect(
            color = Color(0xFF141D26),
            topLeft = Offset(headCenter.x + 0.6f * u + lookShift, eyeY - 1.5f * u),
            size = Size(3.8f * u, 2.5f * u),
            cornerRadius = CornerRadius(1.0f * u)
        )
        drawLine(
            color = Color(0xFF3E9444),
            start = Offset(headCenter.x - 4.4f * u + lookShift, eyeY - 1.3f * u),
            end = Offset(headCenter.x + 4.4f * u + lookShift, eyeY - 1.3f * u),
            strokeWidth = 0.9f * u
        )
    } else {
        // Focused human eyes & eyebrows
        drawLine(
            color = HairDark,
            start = Offset(headCenter.x - 3.3f * u + lookShift, eyeY - 1.5f * u),
            end = Offset(headCenter.x - 0.9f * u + lookShift, eyeY - 1.3f * u),
            strokeWidth = 0.9f * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = HairDark,
            start = Offset(headCenter.x + 0.9f * u + lookShift, eyeY - 1.3f * u),
            end = Offset(headCenter.x + 3.3f * u + lookShift, eyeY - 1.5f * u),
            strokeWidth = 0.9f * u,
            cap = StrokeCap.Round
        )
        drawCircle(ChalkWhite, 1.0f * u, Offset(headCenter.x - 2.0f * u + lookShift, eyeY))
        drawCircle(ChalkWhite, 1.0f * u, Offset(headCenter.x + 2.0f * u + lookShift, eyeY))
        drawCircle(InkBlack, 0.65f * u, Offset(headCenter.x - 1.85f * u + lookShift, eyeY))
        drawCircle(InkBlack, 0.65f * u, Offset(headCenter.x + 2.15f * u + lookShift, eyeY))
    }

    // Subtle nose & confident expression
    drawLine(
        color = skinShadow,
        start = Offset(headCenter.x + lookShift * 0.8f, eyeY + 0.3f * u),
        end = Offset(headCenter.x + lookShift * 1.05f, eyeY + 2.0f * u),
        strokeWidth = 0.9f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF7B4837),
        start = Offset(headCenter.x - 1.3f * u + lookShift * 0.6f, headCenter.y + 3.0f * u),
        end = Offset(headCenter.x + 1.3f * u + lookShift * 0.6f, headCenter.y + 2.9f * u),
        strokeWidth = 0.9f * u,
        cap = StrokeCap.Round
    )

    // Multi-panel Cricket Cap + Curved Visor Peak
    drawArc(
        color = capColor,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - headR * 1.05f, headCenter.y - headR * 1.10f),
        size = Size(headR * 2.10f, headR * 1.25f)
    )
    drawArc(
        color = InkBlack.copy(alpha = 0.72f),
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 1.05f, headCenter.y - headR * 1.10f),
        size = Size(headR * 2.10f, headR * 1.25f),
        style = Stroke(width = 1.0f * u)
    )
    // Front team crest badge on cap
    drawCircle(capTrim, 1.1f * u, Offset(headCenter.x + lookShift, headCenter.y - headR * 0.60f))
    // Contoured curved brim
    val brimPath = Path().apply {
        moveTo(headCenter.x - headR * 0.45f, headCenter.y - headR * 0.34f)
        quadraticTo(
            headCenter.x + facingX * headR * 0.9f,
            headCenter.y - headR * 0.48f,
            headCenter.x + facingX * headR * 1.45f,
            headCenter.y - headR * 0.12f
        )
        quadraticTo(
            headCenter.x + facingX * headR * 0.6f,
            headCenter.y - headR * 0.18f,
            headCenter.x - headR * 0.45f,
            headCenter.y - headR * 0.34f
        )
        close()
    }
    drawPath(path = brimPath, color = capBrimColor)
    drawPath(path = brimPath, color = InkBlack.copy(alpha = 0.75f), style = Stroke(width = 0.8f * u))
}

private fun DrawScope.drawProCricketHelmet(
    headCenter: Offset,
    headR: Float,
    u: Float,
    facingRight: Boolean = true,
    shellColor: Color = IndiaBlue,
    shellDark: Color = IndiaBlueDark,
    crestColor: Color = IndiaSaffron,
    skinTone: Color = SkinCream,
    skinShadow: Color = Color(0xFFE0BA8D)
) {
    val dir = if (facingRight) 1f else -1f

    // Face & jawline inside helmet
    val faceSize = Size(headR * 1.88f, headR * 2.02f)
    val faceTopLeft = Offset(headCenter.x - faceSize.width * 0.5f, headCenter.y - faceSize.height * 0.5f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skinTone, skinShadow),
            center = Offset(headCenter.x, headCenter.y - headR * 0.15f),
            radius = headR * 1.4f
        ),
        topLeft = faceTopLeft,
        size = faceSize
    )
    drawOval(
        color = InkBlack.copy(alpha = 0.82f),
        topLeft = faceTopLeft,
        size = faceSize,
        style = Stroke(width = 1.4f * u)
    )

    // Focused batsman eyes peeking cleanly over the top grille bar
    val eyeY = headCenter.y - 0.5f * u
    val eyeShift = dir * headR * 0.32f
    drawLine(
        color = HairDark,
        start = Offset(headCenter.x + eyeShift - 2.0f * u, eyeY - 1.6f * u),
        end = Offset(headCenter.x + eyeShift + 2.4f * u, eyeY - 1.5f * u),
        strokeWidth = 1.1f * u,
        cap = StrokeCap.Round
    )
    drawCircle(ChalkWhite, 1.25f * u, Offset(headCenter.x + eyeShift + 0.6f * u, eyeY))
    drawCircle(InkBlack, 0.75f * u, Offset(headCenter.x + eyeShift + 0.9f * u, eyeY))

    // Molded composite helmet dome + rear ear/neck guard
    drawArc(
        brush = Brush.verticalGradient(
            colors = listOf(shellColor, shellDark),
            startY = headCenter.y - headR * 1.15f,
            endY = headCenter.y + headR * 0.3f
        ),
        startAngle = 172f,
        sweepAngle = 196f,
        useCenter = true,
        topLeft = Offset(headCenter.x - headR * 1.10f, headCenter.y - headR * 1.14f),
        size = Size(headR * 2.20f, headR * 1.62f)
    )
    // Ear-temple guard flap on back side
    drawRoundRect(
        color = shellDark,
        topLeft = Offset(
            if (facingRight) headCenter.x - headR * 1.05f else headCenter.x + headR * 0.35f,
            headCenter.y - headR * 0.15f
        ),
        size = Size(headR * 0.68f, headR * 0.92f),
        cornerRadius = CornerRadius(2.5f * u)
    )
    // Helmet vents & India saffron crest
    drawLine(
        color = crestColor,
        start = Offset(headCenter.x - headR * 0.35f, headCenter.y - headR * 0.98f),
        end = Offset(headCenter.x + headR * 0.45f, headCenter.y - headR * 0.98f),
        strokeWidth = 2.0f * u,
        cap = StrokeCap.Round
    )
    drawArc(
        color = InkBlack.copy(alpha = 0.85f),
        startAngle = 172f,
        sweepAngle = 196f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 1.10f, headCenter.y - headR * 1.14f),
        size = Size(headR * 2.20f, headR * 1.62f),
        style = Stroke(width = 1.5f * u)
    )

    // Helmet curved peak visor
    val peakStart = Offset(headCenter.x + dir * headR * 0.10f, headCenter.y - headR * 0.24f)
    val peakEnd = Offset(headCenter.x + dir * headR * 1.38f, headCenter.y - headR * 0.12f)
    drawLine(
        color = shellDark,
        start = peakStart,
        end = peakEnd,
        strokeWidth = 2.6f * u,
        cap = StrokeCap.Round
    )

    // Contoured Titanium Face Grille (horizontal + vertical protective bars + chin strap)
    val gStartX = headCenter.x + dir * headR * 0.22f
    val gEndX = headCenter.x + dir * headR * 1.18f
    drawLine(
        color = TitaniumGrille,
        start = Offset(gStartX, headCenter.y + headR * 0.22f),
        end = Offset(gEndX, headCenter.y + headR * 0.16f),
        strokeWidth = 1.35f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = TitaniumGrille,
        start = Offset(gStartX - dir * headR * 0.08f, headCenter.y + headR * 0.56f),
        end = Offset(gEndX - dir * headR * 0.06f, headCenter.y + headR * 0.48f),
        strokeWidth = 1.35f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = TitaniumGrille,
        start = Offset(headCenter.x + dir * headR * 0.68f, headCenter.y - headR * 0.10f),
        end = Offset(headCenter.x + dir * headR * 0.62f, headCenter.y + headR * 0.72f),
        strokeWidth = 1.3f * u,
        cap = StrokeCap.Round
    )
    // Chin cup / strap
    drawLine(
        color = InkBlack.copy(alpha = 0.75f),
        start = Offset(headCenter.x - dir * headR * 0.35f, headCenter.y + headR * 0.65f),
        end = Offset(headCenter.x + dir * headR * 0.35f, headCenter.y + headR * 0.96f),
        strokeWidth = 1.4f * u,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawDoodleFielder(
    baseCenter: Offset,
    scale: Float,
    actionPose: FielderActionPose,
    hasBallInHand: Boolean,
    facingTowardPitchX: Float,
    animSeed: Float,
    fielderId: Int = 0
) {
    val u = 1.dp.toPx() * scale
    val cx = baseCenter.x
    val isMoving = actionPose == FielderActionPose.CHASING
    val isCatchJump = actionPose == FielderActionPose.CAUGHT_BALL
    val hop = when {
        isCatchJump -> (2.5f + abs(sin(animSeed * PI.toFloat() * 4f)) * 5.5f) * u
        isMoving -> abs(sin(animSeed * PI.toFloat() * 6f)) * 4.0f * u
        else -> 0f
    }
    val cy = baseCenter.y - hop
    val (skinTone, skinShadow) = skinPaletteFor(fielderId)

    // Ground contact shadow
    drawOval(
        color = InkBlack.copy(alpha = 0.24f),
        topLeft = Offset(cx - 11.5f * u, baseCenter.y - 2.5f * u),
        size = Size(23f * u, 6.2f * u)
    )

    val crouchY = when (actionPose) {
        FielderActionPose.CATCHING_READY -> 4.5f * u
        FielderActionPose.PICKING_UP -> 6.5f * u
        FielderActionPose.CHASING -> 1.8f * u
        else -> 0.5f * u
    }
    val torsoLeanDeg = when (actionPose) {
        FielderActionPose.PICKING_UP -> facingTowardPitchX * 26f
        FielderActionPose.THROWING_TO_BOWLER -> facingTowardPitchX * 16f
        FielderActionPose.CATCHING_READY -> facingTowardPitchX * 10f
        FielderActionPose.CHASING -> facingTowardPitchX * 14f
        else -> 0f
    }

    val hipCenter = Offset(cx, cy - 17.5f * u + crouchY)
    val leftHip = Offset(hipCenter.x - 3.6f * u, hipCenter.y)
    val rightHip = Offset(hipCenter.x + 3.6f * u, hipCenter.y)

    val stride = when {
        isMoving -> sin(animSeed * PI.toFloat() * 6f) * 6.5f * u
        actionPose == FielderActionPose.CATCHING_READY || actionPose == FielderActionPose.PICKING_UP -> 4.5f * u
        else -> 3.6f * u
    }
    val leftFoot = Offset(
        cx - 4.4f * u - stride * 0.6f,
        cy - if (isMoving && stride > 0f) stride * 0.28f else 0f
    )
    val rightFoot = Offset(
        cx + 4.4f * u + stride * 0.6f,
        cy - if (isMoving && stride < 0f) -stride * 0.28f else 0f
    )
    val kneeBend = when (actionPose) {
        FielderActionPose.CATCHING_READY, FielderActionPose.PICKING_UP -> 3.2f * u
        FielderActionPose.CHASING -> 2.0f * u
        else -> 1.0f * u
    }
    val leftKnee = Offset((leftHip.x + leftFoot.x) * 0.5f - kneeBend * 0.6f, (leftHip.y + leftFoot.y) * 0.5f - kneeBend * 0.35f)
    val rightKnee = Offset((rightHip.x + rightFoot.x) * 0.5f + kneeBend * 0.6f, (rightHip.y + rightFoot.y) * 0.5f - kneeBend * 0.35f)

    // 1. Articulated Athletic Trousers & Spiked Cricket Shoes
    drawHumanLimbSegment(leftHip, leftKnee, 4.9f * u, AustraliaGreen, 1.2f * u)
    drawHumanLimbSegment(leftKnee, leftFoot, 4.2f * u, AustraliaGreenDark, 1.2f * u)
    drawSpikedCricketShoe(leftFoot, -1f, u, ChalkWhite, AustraliaGreen)

    drawHumanLimbSegment(rightHip, rightKnee, 4.9f * u, AustraliaGreen, 1.2f * u)
    drawHumanLimbSegment(rightKnee, rightFoot, 4.2f * u, AustraliaGreenDark, 1.2f * u)
    drawSpikedCricketShoe(rightFoot, 1f, u, ChalkWhite, AustraliaGreen)

    // 2. Athletic Team Australia Cricket Jersey
    val torsoH = 16.5f * u
    val leanRad = torsoLeanDeg * (PI.toFloat() / 180f)
    val upX = sin(leanRad)
    val upY = -cos(leanRad)
    val shoulderCenter = Offset(hipCenter.x + upX * torsoH, hipCenter.y + upY * torsoH)
    val leftShoulder = Offset(shoulderCenter.x - 7.0f * u * cos(leanRad), shoulderCenter.y - 7.0f * u * sin(leanRad))
    val rightShoulder = Offset(shoulderCenter.x + 7.0f * u * cos(leanRad), shoulderCenter.y + 7.0f * u * sin(leanRad))

    drawAthleticJerseyTorso(
        hipCenter = hipCenter,
        shoulderCenter = shoulderCenter,
        leftShoulder = leftShoulder,
        rightShoulder = rightShoulder,
        hipHalfW = 5.4f * u,
        u = u,
        primaryColor = AustraliaGold,
        secondaryColor = AustraliaGreen,
        collarAccent = AustraliaGreen,
        chestStripeColor = AustraliaGreenDark
    )

    // 3. Articulated Arms, Sleeves & Hands
    val (leftElbow, leftHand, rightElbow, rightHand) = when (actionPose) {
        FielderActionPose.CATCHING_READY -> {
            val cupCenter = Offset(shoulderCenter.x + facingTowardPitchX * 4f * u, shoulderCenter.y - 8f * u)
            QuadOffsets(
                Offset(leftShoulder.x - 3f * u, leftShoulder.y + 2f * u),
                Offset(cupCenter.x - 2.6f * u, cupCenter.y),
                Offset(rightShoulder.x + 3f * u, rightShoulder.y + 2f * u),
                Offset(cupCenter.x + 2.6f * u, cupCenter.y)
            )
        }
        FielderActionPose.CAUGHT_BALL -> QuadOffsets(
            Offset(leftShoulder.x - 5f * u, leftShoulder.y - 3f * u),
            Offset(leftShoulder.x - 9f * u, leftShoulder.y - 10f * u),
            Offset(rightShoulder.x + 4.5f * u, rightShoulder.y - 5f * u),
            Offset(rightShoulder.x + 6.5f * u, rightShoulder.y - 15.5f * u)
        )
        FielderActionPose.PICKING_UP -> QuadOffsets(
            Offset(leftShoulder.x - 4.5f * u, leftShoulder.y + 4f * u),
            Offset(leftShoulder.x - 6f * u, leftShoulder.y + 9f * u),
            Offset(rightShoulder.x + facingTowardPitchX * 3f * u, rightShoulder.y + 8f * u),
            Offset(cx + facingTowardPitchX * 4f * u, cy - 2.5f * u)
        )
        FielderActionPose.HOLDING_BALL -> QuadOffsets(
            Offset(leftShoulder.x - 4f * u, leftShoulder.y + 3f * u),
            Offset(leftShoulder.x - 6f * u, leftShoulder.y - 2f * u),
            Offset(rightShoulder.x + 6f * u, rightShoulder.y - 2f * u),
            Offset(rightShoulder.x + 9f * u, rightShoulder.y - 9.5f * u)
        )
        FielderActionPose.THROWING_TO_BOWLER -> QuadOffsets(
            Offset(leftShoulder.x - facingTowardPitchX * 3f * u, leftShoulder.y + 4f * u),
            Offset(leftShoulder.x - facingTowardPitchX * 5.5f * u, leftShoulder.y + 8f * u),
            Offset(rightShoulder.x + facingTowardPitchX * 4.5f * u, rightShoulder.y - 5.5f * u),
            Offset(rightShoulder.x + facingTowardPitchX * 8f * u, rightShoulder.y - 12.5f * u)
        )
        FielderActionPose.CHASING -> {
            val pump = sin(animSeed * PI.toFloat() * 6f) * 5f * u
            QuadOffsets(
                Offset(leftShoulder.x - 3.5f * u, leftShoulder.y + 5f * u + pump * 0.4f),
                Offset(leftShoulder.x - 4.5f * u, leftShoulder.y + 9f * u + pump),
                Offset(rightShoulder.x + 3.5f * u, rightShoulder.y + 5f * u - pump * 0.4f),
                Offset(rightShoulder.x + 4.5f * u, rightShoulder.y + 9f * u - pump)
            )
        }
        FielderActionPose.IDLE -> QuadOffsets(
            Offset(leftShoulder.x - 3.5f * u, leftShoulder.y + 5.5f * u),
            Offset(leftShoulder.x - 2f * u, leftShoulder.y + 10.5f * u),
            Offset(rightShoulder.x + 3.5f * u, rightShoulder.y + 5.5f * u),
            Offset(rightShoulder.x + 2f * u, rightShoulder.y + 10.5f * u)
        )
    }

    // Left arm (half sleeve + athletic forearm + hand)
    val leftSleeveEnd = lerpOffset(leftShoulder, leftElbow, 0.62f)
    drawHumanLimbSegment(leftShoulder, leftSleeveEnd, 3.8f * u, AustraliaGold, 1.0f * u)
    drawHumanLimbSegment(leftSleeveEnd, leftElbow, 3.1f * u, skinTone, 0.9f * u)
    drawHumanLimbSegment(leftElbow, leftHand, 2.7f * u, skinTone, 0.9f * u)
    drawCircle(skinTone, 2.0f * u, leftHand)
    drawCircle(InkBlack.copy(alpha = 0.78f), 2.0f * u, leftHand, style = Stroke(width = 0.9f * u))

    // Right arm (half sleeve + athletic forearm + hand)
    val rightSleeveEnd = lerpOffset(rightShoulder, rightElbow, 0.62f)
    drawHumanLimbSegment(rightShoulder, rightSleeveEnd, 3.8f * u, AustraliaGold, 1.0f * u)
    drawHumanLimbSegment(rightSleeveEnd, rightElbow, 3.1f * u, skinTone, 0.9f * u)
    drawHumanLimbSegment(rightElbow, rightHand, 2.7f * u, skinTone, 0.9f * u)
    drawCircle(skinTone, 2.0f * u, rightHand)
    drawCircle(InkBlack.copy(alpha = 0.78f), 2.0f * u, rightHand, style = Stroke(width = 0.9f * u))

    if (actionPose == FielderActionPose.CATCHING_READY) {
        val midHands = Offset((leftHand.x + rightHand.x) * 0.5f, (leftHand.y + rightHand.y) * 0.5f)
        drawCircle(
            color = BoundaryGold.copy(alpha = 0.55f),
            radius = 5.5f * u,
            center = midHands,
            style = Stroke(width = 1.6f * u)
        )
    }

    if (hasBallInHand) {
        val ballRadius = 4.0f * u
        if (actionPose == FielderActionPose.CAUGHT_BALL) {
            drawCircle(
                color = BoundaryGold.copy(alpha = 0.75f),
                radius = ballRadius * 2.1f,
                center = rightHand,
                style = Stroke(width = 2.0f * u)
            )
        }
        drawCricketBall(
            center = rightHand,
            radius = ballRadius,
            rotationDeg = 28f
        )
    }

    // 4. Neck & Realistic Head + Baggy Green Cap + Sunglasses/Beard Variety
    val neckEnd = Offset(shoulderCenter.x + upX * 2.8f * u, shoulderCenter.y + upY * 2.8f * u)
    drawHumanLimbSegment(shoulderCenter, neckEnd, 3.4f * u, skinShadow, 0.8f * u)
    val headCenter = Offset(neckEnd.x + upX * 5.2f * u, neckEnd.y + upY * 5.2f * u)
    drawRealisticPlayerHead(
        headCenter = headCenter,
        headR = 5.8f * u,
        u = u,
        facingX = facingTowardPitchX,
        skinTone = skinTone,
        skinShadow = skinShadow,
        capColor = AustraliaGreen,
        capTrim = AustraliaGold,
        capBrimColor = AustraliaGreenDark,
        hasSunglasses = fielderId % 2 == 1,
        hasBeard = fielderId % 3 == 0
    )
}

internal fun DrawScope.drawRunningBatsman(
    baseCenter: Offset,
    scale: Float,
    stridePhase: Float,
    isRunning: Boolean
) {
    val u = 1.dp.toPx() * scale
    val bx = baseCenter.x
    val hop = if (isRunning) abs(sin(stridePhase * PI.toFloat())) * 5.5f * u else 0f
    val by = baseCenter.y - hop

    drawOval(
        color = InkBlack.copy(alpha = 0.24f),
        topLeft = Offset(bx - 12f * u, baseCenter.y - 2.5f * u),
        size = Size(24f * u, 6.5f * u)
    )

    val stride = if (isRunning) sin(stridePhase * PI.toFloat()) * 10f * u else 4.2f * u
    val hipCenter = Offset(bx, by - 21.5f * u)
    val leftHip = Offset(hipCenter.x - 4f * u, hipCenter.y)
    val rightHip = Offset(hipCenter.x + 4f * u, hipCenter.y)
    val leftFoot = Offset(bx - 4.5f * u - stride * 0.65f, by - if (isRunning && stride > 0f) stride * 0.25f else 0f)
    val rightFoot = Offset(bx + 4.5f * u + stride * 0.65f, by - if (isRunning && stride < 0f) -stride * 0.25f else 0f)
    val leftKnee = Offset((leftHip.x + leftFoot.x) * 0.5f - 2.2f * u, (leftHip.y + leftFoot.y) * 0.5f - 1.5f * u)
    val rightKnee = Offset((rightHip.x + rightFoot.x) * 0.5f + 2.2f * u, (rightHip.y + rightFoot.y) * 0.5f - 1.5f * u)

    // Articulated trousers + sculpted batting pads + spiked boots
    drawSculptedPaddedLeg(leftHip, leftKnee, leftFoot, u, compact = true)
    drawSculptedPaddedLeg(rightHip, rightKnee, rightFoot, u, compact = true)

    // Tapered India Blue Jersey Torso
    val torsoLean = if (isRunning) 12f else 3f
    val leanRad = torsoLean * (PI.toFloat() / 180f)
    val torsoH = 20.5f * u
    val shoulderCenter = Offset(hipCenter.x + sin(leanRad) * torsoH, hipCenter.y - cos(leanRad) * torsoH)
    val leftShoulder = Offset(shoulderCenter.x - 8.2f * u, shoulderCenter.y)
    val rightShoulder = Offset(shoulderCenter.x + 8.2f * u, shoulderCenter.y)

    drawAthleticJerseyTorso(
        hipCenter = hipCenter,
        shoulderCenter = shoulderCenter,
        leftShoulder = leftShoulder,
        rightShoulder = rightShoulder,
        hipHalfW = 6.3f * u,
        u = u,
        primaryColor = IndiaBlue,
        secondaryColor = IndiaBlueDark,
        collarAccent = IndiaSaffron,
        chestStripeColor = IndiaSaffron
    )

    // Articulated Arms + Batting Gloves + Real Willow Bat
    val armSwing = if (isRunning) sin(stridePhase * PI.toFloat()) * 6f * u else 0f
    val leftElbow = Offset(leftShoulder.x - 4f * u, leftShoulder.y + 7f * u - armSwing * 0.4f)
    val leftHand = Offset(leftShoulder.x - 3f * u, leftShoulder.y + 13f * u - armSwing)
    val leftSleeveEnd = lerpOffset(leftShoulder, leftElbow, 0.62f)
    drawHumanLimbSegment(leftShoulder, leftSleeveEnd, 4.2f * u, IndiaBlue, 1.2f * u)
    drawHumanLimbSegment(leftSleeveEnd, leftHand, 3.2f * u, SkinCream, 1.0f * u)
    drawRealBattingGlove(leftHand, u * 0.72f)

    val rightElbow = Offset(rightShoulder.x + 4.5f * u, rightShoulder.y + 6.5f * u + armSwing * 0.4f)
    val rightHand = Offset(rightShoulder.x + 6.5f * u, rightShoulder.y + 12f * u + armSwing * 0.7f)
    val rightSleeveEnd = lerpOffset(rightShoulder, rightElbow, 0.62f)
    drawHumanLimbSegment(rightShoulder, rightSleeveEnd, 4.2f * u, IndiaBlue, 1.2f * u)
    drawHumanLimbSegment(rightSleeveEnd, rightHand, 3.2f * u, SkinCream, 1.0f * u)

    val batAngle = if (isRunning) -42f else 14f
    drawRealCricketBat(
        pivotHand = rightHand,
        batAngleDeg = batAngle,
        u = u,
        compact = true
    )
    drawRealBattingGlove(rightHand, u * 0.75f)

    // Neck + Pro Helmet
    val neckEnd = Offset(shoulderCenter.x, shoulderCenter.y - 3.2f * u)
    drawHumanLimbSegment(shoulderCenter, neckEnd, 3.8f * u, Color(0xFFE0BA8D), 0.9f * u)
    val headCenter = Offset(neckEnd.x, neckEnd.y - 6.8f * u)
    drawProCricketHelmet(
        headCenter = headCenter,
        headR = 7.4f * u,
        u = u,
        facingRight = true
    )
}

internal fun DrawScope.drawDoodleBowler(
    baseCenter: Offset,
    runUpProgress: Float,
    isBallInFlight: Boolean,
    bowlerHasBall: Boolean = false,
    isReceivingThrow: Boolean = false,
    scale: Float = 1f
) {
    val u = 1.dp.toPx() * scale
    val isRunning = !isBallInFlight && !isReceivingThrow && runUpProgress in 0.01f..0.99f
    val hop = if (isRunning) abs(sin(runUpProgress * PI.toFloat() * 4f)) * 5.5f * u else 0f
    val approachY = baseCenter.y - (1f - runUpProgress) * 18f * u - hop
    val cx = baseCenter.x
    val (skinTone, skinShadow) = skinPaletteFor(1)

    drawOval(
        color = InkBlack.copy(alpha = 0.24f),
        topLeft = Offset(cx - 10f * u, baseCenter.y - (1f - runUpProgress) * 18f * u - 2f * u),
        size = Size(20f * u, 5.5f * u)
    )

    val stride = if (isRunning) sin(runUpProgress * PI.toFloat() * 4f) * 7.5f * u else 4.2f * u
    val hipCenter = Offset(cx, approachY - 15.5f * u)
    val leftHip = Offset(hipCenter.x - 3.2f * u, hipCenter.y)
    val rightHip = Offset(hipCenter.x + 3.2f * u, hipCenter.y)
    val leftFoot = Offset(cx - 3.8f * u - stride * 0.7f, approachY)
    val rightFoot = Offset(cx + 3.8f * u + stride * 0.7f, approachY)
    val leftKnee = Offset((leftHip.x + leftFoot.x) * 0.5f - 1.5f * u, (leftHip.y + leftFoot.y) * 0.5f - 1.2f * u)
    val rightKnee = Offset((rightHip.x + rightFoot.x) * 0.5f + 1.5f * u, (rightHip.y + rightFoot.y) * 0.5f - 1.2f * u)

    drawHumanLimbSegment(leftHip, leftKnee, 4.5f * u, AustraliaGreen, 1.1f * u)
    drawHumanLimbSegment(leftKnee, leftFoot, 3.8f * u, AustraliaGreenDark, 1.1f * u)
    drawSpikedCricketShoe(leftFoot, -1f, u, ChalkWhite, AustraliaGreen)

    drawHumanLimbSegment(rightHip, rightKnee, 4.5f * u, AustraliaGreen, 1.1f * u)
    drawHumanLimbSegment(rightKnee, rightFoot, 3.8f * u, AustraliaGreenDark, 1.1f * u)
    drawSpikedCricketShoe(rightFoot, 1f, u, ChalkWhite, AustraliaGreen)

    // Athletic Canary Gold Bowler Jersey
    val torsoH = 14.5f * u
    val shoulderCenter = Offset(hipCenter.x, hipCenter.y - torsoH)
    val leftShoulder = Offset(shoulderCenter.x - 6.3f * u, shoulderCenter.y)
    val rightShoulder = Offset(shoulderCenter.x + 6.3f * u, shoulderCenter.y)

    drawAthleticJerseyTorso(
        hipCenter = hipCenter,
        shoulderCenter = shoulderCenter,
        leftShoulder = leftShoulder,
        rightShoulder = rightShoulder,
        hipHalfW = 4.9f * u,
        u = u,
        primaryColor = AustraliaGold,
        secondaryColor = AustraliaGreen,
        collarAccent = AustraliaGreen,
        chestStripeColor = AustraliaGreenDark
    )

    if (isReceivingThrow || (!isRunning && !isBallInFlight)) {
        val catchCenter = Offset(shoulderCenter.x + 1.5f * u, shoulderCenter.y + 4.5f * u)
        val frontElbow = Offset(leftShoulder.x - 3.5f * u, leftShoulder.y + 3.5f * u)
        val frontHand = Offset(catchCenter.x - 2.4f * u, catchCenter.y)
        val rightElbow = Offset(rightShoulder.x + 3.5f * u, rightShoulder.y + 3.5f * u)
        val rightHand = Offset(catchCenter.x + 2.4f * u, catchCenter.y)

        val lSleeve = lerpOffset(leftShoulder, frontElbow, 0.62f)
        drawHumanLimbSegment(leftShoulder, lSleeve, 3.3f * u, AustraliaGold, 0.9f * u)
        drawHumanLimbSegment(lSleeve, frontHand, 2.5f * u, skinTone, 0.8f * u)
        drawCircle(skinTone, 1.9f * u, frontHand)

        val rSleeve = lerpOffset(rightShoulder, rightElbow, 0.62f)
        drawHumanLimbSegment(rightShoulder, rSleeve, 3.3f * u, AustraliaGold, 0.9f * u)
        drawHumanLimbSegment(rSleeve, rightHand, 2.5f * u, skinTone, 0.8f * u)
        drawCircle(skinTone, 1.9f * u, rightHand)
        drawCircle(InkBlack.copy(alpha = 0.78f), 1.9f * u, rightHand, style = Stroke(width = 0.8f * u))

        if (isReceivingThrow) {
            drawCircle(
                color = BoundaryGold.copy(alpha = 0.45f),
                radius = 4.5f * u,
                center = catchCenter,
                style = Stroke(width = 1.4f * u)
            )
        }
        if (bowlerHasBall) {
            drawCricketBall(center = rightHand, radius = 3.2f * u, rotationDeg = 18f)
        }
    } else {
        val frontElbow = Offset(leftShoulder.x - 3.5f * u, leftShoulder.y + 4.5f * u)
        val frontHand = Offset(leftShoulder.x - 2.5f * u, leftShoulder.y + 9f * u)
        val lSleeve = lerpOffset(leftShoulder, frontElbow, 0.62f)
        drawHumanLimbSegment(leftShoulder, lSleeve, 3.3f * u, AustraliaGold, 0.9f * u)
        drawHumanLimbSegment(lSleeve, frontHand, 2.5f * u, skinTone, 0.8f * u)
        drawCircle(skinTone, 1.9f * u, frontHand)

        // Articulated Bowling Arm with Cricket Ball
        val armAngle = if (!isBallInFlight) runUpProgress * 320f else 195f
        val armRad = (armAngle - 90f) * (PI.toFloat() / 180f)
        val elbowPos = Offset(
            rightShoulder.x + cos(armRad) * 6.8f * u,
            rightShoulder.y + sin(armRad) * 6.8f * u
        )
        val handPos = Offset(
            rightShoulder.x + cos(armRad) * 13.5f * u,
            rightShoulder.y + sin(armRad) * 13.5f * u
        )
        val rSleeve = lerpOffset(rightShoulder, elbowPos, 0.62f)
        drawHumanLimbSegment(rightShoulder, rSleeve, 3.3f * u, AustraliaGold, 0.9f * u)
        drawHumanLimbSegment(rSleeve, elbowPos, 2.6f * u, skinTone, 0.8f * u)
        drawHumanLimbSegment(elbowPos, handPos, 2.4f * u, skinTone, 0.8f * u)
        drawCircle(skinTone, 2.0f * u, handPos)
        drawCircle(InkBlack.copy(alpha = 0.78f), 2.0f * u, handPos, style = Stroke(width = 0.8f * u))
        if (bowlerHasBall && !isBallInFlight) {
            drawCricketBall(center = handPos, radius = 2.8f * u, rotationDeg = runUpProgress * 360f)
        }
    }

    val neckEnd = Offset(shoulderCenter.x, shoulderCenter.y - 2.6f * u)
    drawHumanLimbSegment(shoulderCenter, neckEnd, 3.0f * u, skinShadow, 0.8f * u)
    val headCenter = Offset(neckEnd.x, neckEnd.y - 4.8f * u)
    drawRealisticPlayerHead(
        headCenter = headCenter,
        headR = 5.3f * u,
        u = u,
        facingX = 0.25f,
        skinTone = skinTone,
        skinShadow = skinShadow,
        capColor = AustraliaGreen,
        capTrim = AustraliaGold,
        capBrimColor = AustraliaGreenDark,
        hasSunglasses = false,
        hasBeard = true
    )
}

private data class BatsmanPose(
    val bodyShiftX: Float,
    val crouchY: Float,
    val torsoLeanDeg: Float,
    val frontFootOffset: Offset,
    val frontKneeOffset: Offset,
    val backFootOffset: Offset,
    val backKneeOffset: Offset,
    val handsOffset: Offset,
    val batAngleDeg: Float,
    val trailStartDeg: Float,
    val trailSweepDeg: Float,
    val isHelicopterSpin: Boolean = false
)

internal fun DrawScope.drawDoodleBatsman(
    creaseCenter: Offset,
    swingProgress: Float,
    isSwinging: Boolean,
    shotType: CricketShotType,
    isOut: Boolean,
    scale: Float = 1f
) {
    val bx = creaseCenter.x
    val by = creaseCenter.y
    val dpPx = 1.dp.toPx() * scale

    val pose = computeBatsmanPose(
        dpPx = dpPx,
        swingProgress = swingProgress.coerceIn(0f, 1f),
        isSwinging = isSwinging,
        shotType = shotType,
        isOut = isOut
    )

    // Ground contact shadow beneath feet
    drawOval(
        color = InkBlack.copy(alpha = 0.25f),
        topLeft = Offset(bx + pose.bodyShiftX - 18f * dpPx, by - 3f * dpPx),
        size = Size(38f * dpPx, 9f * dpPx)
    )

    val hipCenter = Offset(bx + pose.bodyShiftX, by - 34f * dpPx + pose.crouchY)
    val backHip = Offset(hipCenter.x - 5.5f * dpPx, hipCenter.y + 1f * dpPx)
    val frontHip = Offset(hipCenter.x + 5.5f * dpPx, hipCenter.y)

    val backFoot = Offset(bx + pose.backFootOffset.x, by + pose.backFootOffset.y)
    val backKnee = Offset(bx + pose.backKneeOffset.x, by + pose.backKneeOffset.y)
    val frontFoot = Offset(bx + pose.frontFootOffset.x, by + pose.frontFootOffset.y)
    val frontKnee = Offset(bx + pose.frontKneeOffset.x, by + pose.frontKneeOffset.y)

    // 1. Articulated Back & Front Legs with Sculpted White Cricket Pads & Spiked Boots
    drawSculptedPaddedLeg(backHip, backKnee, backFoot, dpPx, compact = false, isFrontLeg = false)
    drawSculptedPaddedLeg(frontHip, frontKnee, frontFoot, dpPx, compact = false, isFrontLeg = true)

    // 2. Athletic Side-On Torso + Team India Jersey
    val torsoHeight = 32f * dpPx
    val leanRad = pose.torsoLeanDeg * (PI.toFloat() / 180f)
    val torsoUpX = sin(leanRad)
    val torsoUpY = -cos(leanRad)
    val shoulderCenter = Offset(
        hipCenter.x + torsoUpX * torsoHeight,
        hipCenter.y + torsoUpY * torsoHeight
    )
    val backShoulder = Offset(
        shoulderCenter.x - 8.5f * dpPx * cos(leanRad),
        shoulderCenter.y - 8.5f * dpPx * sin(leanRad) + 1.5f * dpPx
    )
    val frontShoulder = Offset(
        shoulderCenter.x + 8.5f * dpPx * cos(leanRad),
        shoulderCenter.y + 8.5f * dpPx * sin(leanRad) - 2f * dpPx
    )

    rotate(degrees = pose.torsoLeanDeg, pivot = hipCenter) {
        val jerseyPath = Path().apply {
            moveTo(hipCenter.x - 11.5f * dpPx, hipCenter.y - torsoHeight - 1.5f * dpPx)
            quadraticTo(
                hipCenter.x,
                hipCenter.y - torsoHeight - 4.5f * dpPx,
                hipCenter.x + 11.5f * dpPx,
                hipCenter.y - torsoHeight - 1.5f * dpPx
            )
            lineTo(hipCenter.x + 10.5f * dpPx, hipCenter.y + 1.5f * dpPx)
            lineTo(hipCenter.x - 10.5f * dpPx, hipCenter.y + 1.5f * dpPx)
            close()
        }
        drawPath(
            path = jerseyPath,
            brush = Brush.horizontalGradient(
                colors = listOf(IndiaBlueDark, IndiaBlue, Color(0xFF1A73E8)),
                startX = hipCenter.x - 11.5f * dpPx,
                endX = hipCenter.x + 11.5f * dpPx
            )
        )
        clipPath(jerseyPath) {
            // Saffron athletic shoulder yoke
            drawRoundRect(
                color = IndiaSaffron,
                topLeft = Offset(hipCenter.x - 12f * dpPx, hipCenter.y - torsoHeight - 3f * dpPx),
                size = Size(24f * dpPx, 6.2f * dpPx),
                cornerRadius = CornerRadius(3f * dpPx)
            )
            // Navy athletic side gusset
            drawLine(
                color = IndiaBlueDark,
                start = Offset(hipCenter.x - 10.5f * dpPx, hipCenter.y - torsoHeight + 4f * dpPx),
                end = Offset(hipCenter.x - 9.5f * dpPx, hipCenter.y + 1.5f * dpPx),
                strokeWidth = 3.5f * dpPx
            )
            // India Tricolor chest stripe
            drawLine(
                color = IndiaSaffron,
                start = Offset(hipCenter.x - 9f * dpPx, hipCenter.y - 16.5f * dpPx),
                end = Offset(hipCenter.x + 9.5f * dpPx, hipCenter.y - 18.5f * dpPx),
                strokeWidth = 2.0f * dpPx
            )
            drawLine(
                color = ChalkWhite,
                start = Offset(hipCenter.x - 9f * dpPx, hipCenter.y - 14.3f * dpPx),
                end = Offset(hipCenter.x + 9.5f * dpPx, hipCenter.y - 16.3f * dpPx),
                strokeWidth = 2.0f * dpPx
            )
            drawLine(
                color = IndiaGreen,
                start = Offset(hipCenter.x - 9f * dpPx, hipCenter.y - 12.1f * dpPx),
                end = Offset(hipCenter.x + 9.5f * dpPx, hipCenter.y - 14.1f * dpPx),
                strokeWidth = 2.0f * dpPx
            )
            // Waist trouser belt line
            drawLine(
                color = IndiaBlueDark,
                start = Offset(hipCenter.x - 11f * dpPx, hipCenter.y + 0.5f * dpPx),
                end = Offset(hipCenter.x + 11f * dpPx, hipCenter.y + 0.5f * dpPx),
                strokeWidth = 3.0f * dpPx
            )
        }
        drawPath(
            path = jerseyPath,
            color = InkBlack.copy(alpha = 0.85f),
            style = Stroke(width = 2.0f * dpPx, join = StrokeJoin.Round)
        )
    }

    // Neck + Pro Titanium-Grille Helmet Head Turned Toward Bowler
    val neckTop = Offset(shoulderCenter.x + 1.5f * dpPx, shoulderCenter.y - 5.5f * dpPx)
    drawHumanLimbSegment(shoulderCenter, neckTop, 6.0f * dpPx, Color(0xFFE0BA8D), 1.3f * dpPx)

    val headCenter = Offset(shoulderCenter.x + 2.5f * dpPx, shoulderCenter.y - 12.5f * dpPx)
    drawProCricketHelmet(
        headCenter = headCenter,
        headR = 11.0f * dpPx,
        u = dpPx,
        facingRight = true
    )

    // 3. Bat Pivot (Top Hand) + Bottom Hand Along Bat Handle
    val topHand = Offset(bx + pose.handsOffset.x, by + pose.handsOffset.y)
    val batRad = pose.batAngleDeg * (PI.toFloat() / 180f)
    val batAxisX = -sin(batRad)
    val batAxisY = cos(batRad)
    val bottomHand = Offset(
        topHand.x + batAxisX * (7.5f * dpPx),
        topHand.y + batAxisY * (7.5f * dpPx)
    )

    // Back Arm (Bottom Hand) drawn behind bat
    drawBatsmanArm(
        shoulder = backShoulder,
        hand = bottomHand,
        elbowBias = Offset(-8f * dpPx, 6f * dpPx),
        dpPx = dpPx
    )

    // 4. Signature Shot Swoosh Trails
    if (isSwinging && !isOut) {
        if (pose.isHelicopterSpin && swingProgress in 0.20f..0.96f) {
            val spinAlpha = (1f - ((swingProgress - 0.55f).coerceAtLeast(0f) / 0.41f)).coerceIn(0.22f, 0.85f)
            val rotorCenter = Offset(topHand.x - 4f * dpPx, topHand.y - 16f * dpPx)
            drawArc(
                color = SixerOrange.copy(alpha = spinAlpha * 0.72f),
                startAngle = (swingProgress * 720f) % 360f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(rotorCenter.x - 42f * dpPx, rotorCenter.y - 22f * dpPx),
                size = Size(84f * dpPx, 44f * dpPx),
                style = Stroke(width = 6.5f * dpPx, cap = StrokeCap.Round)
            )
            drawArc(
                color = BoundaryGold.copy(alpha = spinAlpha * 0.85f),
                startAngle = ((swingProgress * 720f) + 150f) % 360f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = Offset(rotorCenter.x - 35f * dpPx, rotorCenter.y - 17f * dpPx),
                size = Size(70f * dpPx, 34f * dpPx),
                style = Stroke(width = 4.2f * dpPx, cap = StrokeCap.Round)
            )
        } else if (swingProgress in 0.14f..0.82f) {
            val swooshAlpha = sin(((swingProgress - 0.14f) / 0.68f).coerceIn(0f, 1f) * PI.toFloat())
            drawArc(
                color = BoundaryGold.copy(alpha = swooshAlpha * 0.62f),
                startAngle = pose.trailStartDeg,
                sweepAngle = pose.trailSweepDeg,
                useCenter = false,
                topLeft = Offset(topHand.x - 44f * dpPx, topHand.y - 26f * dpPx),
                size = Size(92f * dpPx, 82f * dpPx),
                style = Stroke(width = 7.5f * dpPx, cap = StrokeCap.Round)
            )
        }
    }

    // 5. Realistic English Willow Cricket Bat
    drawRealCricketBat(
        pivotHand = topHand,
        batAngleDeg = pose.batAngleDeg,
        u = dpPx,
        compact = false
    )

    // 6. Front Arm (Top Hand) + Padded Batting Gloves
    drawBatsmanArm(
        shoulder = frontShoulder,
        hand = topHand,
        elbowBias = Offset(7f * dpPx, -5f * dpPx),
        dpPx = dpPx
    )

    drawRealBattingGlove(bottomHand, dpPx * 0.96f)
    drawRealBattingGlove(topHand, dpPx * 1.04f)
}

private fun DrawScope.drawRealBattingGlove(
    handCenter: Offset,
    u: Float
) {
    // Wrist sweatband cuff
    drawRoundRect(
        color = IndiaSaffron,
        topLeft = Offset(handCenter.x - 3.6f * u, handCenter.y + 1.8f * u),
        size = Size(7.2f * u, 2.2f * u),
        cornerRadius = CornerRadius(1.0f * u)
    )
    // Padded finger/knuckle shell
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(ChalkWhite, PadShadow),
            startY = handCenter.y - 4.4f * u,
            endY = handCenter.y + 3.4f * u
        ),
        topLeft = Offset(handCenter.x - 4.4f * u, handCenter.y - 4.2f * u),
        size = Size(8.8f * u, 7.6f * u),
        cornerRadius = CornerRadius(3.2f * u)
    )
    // Knuckle protection bars
    drawLine(
        color = IndiaBlue,
        start = Offset(handCenter.x - 3.0f * u, handCenter.y - 1.2f * u),
        end = Offset(handCenter.x + 3.0f * u, handCenter.y - 1.2f * u),
        strokeWidth = 1.6f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = IndiaBlueDark,
        start = Offset(handCenter.x - 2.6f * u, handCenter.y + 1.1f * u),
        end = Offset(handCenter.x + 2.6f * u, handCenter.y + 1.1f * u),
        strokeWidth = 1.4f * u,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = InkBlack.copy(alpha = 0.82f),
        topLeft = Offset(handCenter.x - 4.4f * u, handCenter.y - 4.2f * u),
        size = Size(8.8f * u, 7.6f * u),
        cornerRadius = CornerRadius(3.2f * u),
        style = Stroke(width = 1.3f * u)
    )
}

private fun DrawScope.drawSculptedPaddedLeg(
    hip: Offset,
    knee: Offset,
    foot: Offset,
    u: Float,
    compact: Boolean,
    isFrontLeg: Boolean = true
) {
    val thighW = (if (compact) 5.5f else 8.4f) * u
    val padW = (if (compact) 6.8f else if (isFrontLeg) 10.2f else 9.5f) * u
    val outlineW = (if (compact) 1.1f else 1.5f) * u

    // Upper thigh in India Blue cricket trousers
    drawHumanLimbSegment(hip, knee, thighW, IndiaBlueDark, outlineW)

    // Sculpted white cane-ribbed batting pad from knee roll to ankle
    val ankle = Offset(foot.x, foot.y - (if (compact) 1.8f else 2.6f) * u)
    val dx = ankle.x - knee.x
    val dy = ankle.y - knee.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val topHalf = padW * 0.52f
    val botHalf = padW * 0.40f

    val padPath = Path().apply {
        moveTo(knee.x - nx * topHalf, knee.y - ny * topHalf)
        lineTo(knee.x + nx * topHalf, knee.y + ny * topHalf)
        lineTo(ankle.x + nx * botHalf, ankle.y + ny * botHalf)
        lineTo(ankle.x - nx * botHalf, ankle.y - ny * botHalf)
        close()
    }
    drawPath(
        path = padPath,
        brush = Brush.horizontalGradient(
            colors = listOf(ChalkWhite, PadShadow),
            startX = minOf(knee.x, ankle.x) - topHalf,
            endX = maxOf(knee.x, ankle.x) + topHalf
        )
    )
    // Vertical cane bolster ribs down the front of the pad
    drawLine(
        color = Color(0xFFB4C3D2),
        start = Offset(knee.x - nx * topHalf * 0.34f, knee.y - ny * topHalf * 0.34f),
        end = Offset(ankle.x - nx * botHalf * 0.34f, ankle.y - ny * botHalf * 0.34f),
        strokeWidth = (if (compact) 0.8f else 1.1f) * u
    )
    drawLine(
        color = Color(0xFFB4C3D2),
        start = Offset(knee.x + nx * topHalf * 0.34f, knee.y + ny * topHalf * 0.34f),
        end = Offset(ankle.x + nx * botHalf * 0.34f, ankle.y + ny * botHalf * 0.34f),
        strokeWidth = (if (compact) 0.8f else 1.1f) * u
    )
    // Two authentic buckled calf/ankle pad straps
    for (strapFrac in listOf(0.36f, 0.72f)) {
        val sx = lerpFloat(knee.x, ankle.x, strapFrac)
        val sy = lerpFloat(knee.y, ankle.y, strapFrac)
        val halfS = lerpFloat(topHalf, botHalf, strapFrac) * 0.92f
        drawLine(
            color = IndiaBlueDark,
            start = Offset(sx - nx * halfS, sy - ny * halfS),
            end = Offset(sx + nx * halfS, sy + ny * halfS),
            strokeWidth = (if (compact) 1.2f else 1.8f) * u,
            cap = StrokeCap.Round
        )
    }
    // Molded knee-roll cap
    val kneeR = (if (compact) 3.4f else 4.8f) * u
    drawCircle(ChalkWhite, kneeR, knee)
    drawCircle(InkBlack.copy(alpha = 0.80f), kneeR, knee, style = Stroke(width = outlineW))
    drawPath(path = padPath, color = InkBlack.copy(alpha = 0.82f), style = Stroke(width = outlineW, join = StrokeJoin.Round))

    // Spiked cricket boot
    drawSpikedCricketShoe(
        foot = foot,
        dirX = if (compact && foot.x < hip.x) -1f else 1f,
        unit = if (compact) u else u * 1.45f,
        primaryColor = ChalkWhite,
        accentColor = IndiaBlue
    )
}

private fun DrawScope.drawBatsmanArm(
    shoulder: Offset,
    hand: Offset,
    elbowBias: Offset,
    dpPx: Float
) {
    val elbow = Offset(
        (shoulder.x + hand.x) * 0.5f + elbowBias.x,
        (shoulder.y + hand.y) * 0.5f + elbowBias.y
    )
    val sleeveEnd = lerpOffset(shoulder, elbow, 0.72f)
    drawHumanLimbSegment(shoulder, sleeveEnd, 5.5f * dpPx, IndiaBlue, 1.3f * dpPx)
    drawHumanLimbSegment(sleeveEnd, elbow, 4.6f * dpPx, SkinCream, 1.2f * dpPx)
    drawHumanLimbSegment(elbow, hand, 4.2f * dpPx, SkinCream, 1.2f * dpPx)
}

private fun computeBatsmanPose(
    dpPx: Float,
    swingProgress: Float,
    isSwinging: Boolean,
    shotType: CricketShotType,
    isOut: Boolean
): BatsmanPose {
    val stance = BatsmanPose(
        bodyShiftX = 0f,
        crouchY = 4f * dpPx,
        torsoLeanDeg = 11f,
        frontFootOffset = Offset(8.5f * dpPx, -4f * dpPx),
        frontKneeOffset = Offset(11f * dpPx, -17.5f * dpPx),
        backFootOffset = Offset(-10.5f * dpPx, 1f * dpPx),
        backKneeOffset = Offset(-4.5f * dpPx, -16f * dpPx),
        handsOffset = Offset(7f * dpPx, -43f * dpPx),
        batAngleDeg = -16f,
        trailStartDeg = -55f,
        trailSweepDeg = 135f
    )

    if (isOut && !isSwinging) {
        return stance.copy(
            torsoLeanDeg = 8f,
            handsOffset = Offset(8f * dpPx, -40f * dpPx),
            batAngleDeg = -12f,
            trailStartDeg = 0f,
            trailSweepDeg = 0f
        )
    }

    if (!isSwinging) return stance

    val p = swingProgress.coerceIn(0f, 1f)
    return when (shotType) {
        CricketShotType.HELICOPTER_SHOT -> when {
            p < 0.24f -> {
                val t = smoothStep(p / 0.24f)
                BatsmanPose(
                    bodyShiftX = lerpFloat(0f, 4f * dpPx, t),
                    crouchY = lerpFloat(4f * dpPx, 11f * dpPx, t),
                    torsoLeanDeg = lerpFloat(11f, 18f, t),
                    frontFootOffset = lerpOffset(stance.frontFootOffset, Offset(11.5f * dpPx, -6f * dpPx), t),
                    frontKneeOffset = lerpOffset(stance.frontKneeOffset, Offset(14f * dpPx, -16f * dpPx), t),
                    backFootOffset = lerpOffset(stance.backFootOffset, Offset(-11f * dpPx, 1.5f * dpPx), t),
                    backKneeOffset = lerpOffset(stance.backKneeOffset, Offset(-3f * dpPx, -13f * dpPx), t),
                    handsOffset = lerpOffset(stance.handsOffset, Offset(8f * dpPx, -36f * dpPx), t),
                    batAngleDeg = lerpFloat(-16f, -68f, t),
                    trailStartDeg = -60f,
                    trailSweepDeg = 175f,
                    isHelicopterSpin = true
                )
            }
            p < 0.46f -> {
                val t = smoothStep((p - 0.24f) / 0.22f)
                BatsmanPose(
                    bodyShiftX = lerpFloat(4f * dpPx, 2f * dpPx, t),
                    crouchY = lerpFloat(11f * dpPx, 7f * dpPx, t),
                    torsoLeanDeg = lerpFloat(18f, -6f, t),
                    frontFootOffset = Offset(11.5f * dpPx, -6f * dpPx),
                    frontKneeOffset = lerpOffset(Offset(14f * dpPx, -16f * dpPx), Offset(11f * dpPx, -18f * dpPx), t),
                    backFootOffset = Offset(-11f * dpPx, 1.5f * dpPx),
                    backKneeOffset = lerpOffset(Offset(-3f * dpPx, -13f * dpPx), Offset(-6f * dpPx, -16f * dpPx), t),
                    handsOffset = lerpOffset(Offset(8f * dpPx, -36f * dpPx), Offset(2f * dpPx, -54f * dpPx), t),
                    batAngleDeg = lerpFloat(-68f, 140f, t),
                    trailStartDeg = -70f,
                    trailSweepDeg = 210f,
                    isHelicopterSpin = true
                )
            }
            else -> {
                val t = (p - 0.46f) / 0.54f
                val settle = smoothStep((t * 1.4f).coerceIn(0f, 1f))
                BatsmanPose(
                    bodyShiftX = lerpFloat(2f * dpPx, -2f * dpPx, settle),
                    crouchY = lerpFloat(7f * dpPx, 3f * dpPx, settle),
                    torsoLeanDeg = lerpFloat(-6f, -10f, settle),
                    frontFootOffset = Offset(11.5f * dpPx, -6f * dpPx),
                    frontKneeOffset = Offset(10.5f * dpPx, -18f * dpPx),
                    backFootOffset = Offset(-11f * dpPx, 1.5f * dpPx),
                    backKneeOffset = Offset(-6f * dpPx, -16.5f * dpPx),
                    handsOffset = lerpOffset(Offset(2f * dpPx, -54f * dpPx), Offset(0f, -58f * dpPx), settle),
                    batAngleDeg = 140f + t * 380f,
                    trailStartDeg = 0f,
                    trailSweepDeg = 320f,
                    isHelicopterSpin = true
                )
            }
        }

        CricketShotType.COVER_DRIVE -> {
            val lunge = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val swingT = smoothStep((p / 0.72f).coerceIn(0f, 1f))
            val batAngle = when {
                p < 0.22f -> lerpFloat(-16f, -118f, smoothStep(p / 0.22f))
                p < 0.65f -> lerpFloat(-118f, 118f, smoothStep((p - 0.22f) / 0.43f))
                else -> lerpFloat(118f, 130f, smoothStep((p - 0.65f) / 0.35f))
            }
            BatsmanPose(
                bodyShiftX = 8f * dpPx * lunge,
                crouchY = 4f * dpPx + 5f * dpPx * lunge,
                torsoLeanDeg = lerpFloat(11f, 17f, lunge),
                frontFootOffset = lerpOffset(stance.frontFootOffset, Offset(15.5f * dpPx, -6.5f * dpPx), lunge),
                frontKneeOffset = lerpOffset(stance.frontKneeOffset, Offset(16.5f * dpPx, -17f * dpPx), lunge),
                backFootOffset = lerpOffset(stance.backFootOffset, Offset(-12f * dpPx, 2f * dpPx), lunge),
                backKneeOffset = lerpOffset(stance.backKneeOffset, Offset(-2f * dpPx, -15f * dpPx), lunge),
                handsOffset = lerpOffset(stance.handsOffset, Offset(10f * dpPx, -43f * dpPx), swingT),
                batAngleDeg = batAngle,
                trailStartDeg = -130f,
                trailSweepDeg = 220f
            )
        }

        CricketShotType.STRAIGHT_LOFTED_DRIVE -> {
            val stride = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val batAngle = when {
                p < 0.20f -> lerpFloat(-16f, -126f, smoothStep(p / 0.20f))
                p < 0.64f -> lerpFloat(-126f, 156f, smoothStep((p - 0.20f) / 0.44f))
                else -> lerpFloat(156f, 164f, smoothStep((p - 0.64f) / 0.36f))
            }
            BatsmanPose(
                bodyShiftX = 4f * dpPx * stride,
                crouchY = 4f * dpPx + 4f * dpPx * stride,
                torsoLeanDeg = lerpFloat(11f, 4f, stride),
                frontFootOffset = lerpOffset(stance.frontFootOffset, Offset(11.5f * dpPx, -9f * dpPx), stride),
                frontKneeOffset = lerpOffset(stance.frontKneeOffset, Offset(12.5f * dpPx, -19.5f * dpPx), stride),
                backFootOffset = stance.backFootOffset,
                backKneeOffset = lerpOffset(stance.backKneeOffset, Offset(-4f * dpPx, -16f * dpPx), stride),
                handsOffset = lerpOffset(stance.handsOffset, Offset(6.5f * dpPx, -50f * dpPx), stride),
                batAngleDeg = batAngle,
                trailStartDeg = -125f,
                trailSweepDeg = 240f
            )
        }

        CricketShotType.PULL_SHOT -> {
            val pivotT = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val whipT = smoothStep(((p - 0.16f) / 0.56f).coerceIn(0f, 1f))
            val batAngle = when {
                p < 0.18f -> lerpFloat(-16f, -88f, smoothStep(p / 0.18f))
                else -> lerpFloat(-88f, 140f, whipT)
            }
            BatsmanPose(
                bodyShiftX = -5f * dpPx * pivotT,
                crouchY = 4f * dpPx + 2.5f * dpPx * pivotT,
                torsoLeanDeg = lerpFloat(11f, -14f, pivotT),
                frontFootOffset = lerpOffset(stance.frontFootOffset, Offset(3.5f * dpPx, -7f * dpPx), pivotT),
                frontKneeOffset = lerpOffset(stance.frontKneeOffset, Offset(5.5f * dpPx, -20.5f * dpPx), pivotT),
                backFootOffset = lerpOffset(stance.backFootOffset, Offset(-12.5f * dpPx, 1f * dpPx), pivotT),
                backKneeOffset = lerpOffset(stance.backKneeOffset, Offset(-8f * dpPx, -15f * dpPx), pivotT),
                handsOffset = lerpOffset(stance.handsOffset, Offset(2f * dpPx, -54f * dpPx), pivotT),
                batAngleDeg = batAngle,
                trailStartDeg = -90f,
                trailSweepDeg = 215f
            )
        }

        CricketShotType.SQUARE_CUT -> {
            val cutT = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val batAngle = when {
                p < 0.22f -> lerpFloat(-16f, -134f, smoothStep(p / 0.22f))
                p < 0.62f -> lerpFloat(-134f, -56f, smoothStep((p - 0.22f) / 0.40f))
                else -> lerpFloat(-56f, -76f, smoothStep((p - 0.62f) / 0.38f))
            }
            BatsmanPose(
                bodyShiftX = -4f * dpPx * cutT,
                crouchY = 4f * dpPx + 3.5f * dpPx * cutT,
                torsoLeanDeg = lerpFloat(11f, 5f, cutT),
                frontFootOffset = lerpOffset(stance.frontFootOffset, Offset(6f * dpPx, -4f * dpPx), cutT),
                frontKneeOffset = lerpOffset(stance.frontKneeOffset, Offset(8f * dpPx, -17f * dpPx), cutT),
                backFootOffset = lerpOffset(stance.backFootOffset, Offset(-13f * dpPx, -2f * dpPx), cutT),
                backKneeOffset = lerpOffset(stance.backKneeOffset, Offset(-8f * dpPx, -16f * dpPx), cutT),
                handsOffset = lerpOffset(stance.handsOffset, Offset(6f * dpPx, -52f * dpPx), cutT),
                batAngleDeg = batAngle,
                trailStartDeg = -145f,
                trailSweepDeg = 95f
            )
        }

        CricketShotType.SWEEP_SHOT -> {
            val kneelT = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val sweepAngleT = smoothStep(((p - 0.16f) / 0.58f).coerceIn(0f, 1f))
            val batAngle = when {
                p < 0.18f -> lerpFloat(-16f, -60f, smoothStep(p / 0.18f))
                else -> lerpFloat(-60f, 108f, sweepAngleT)
            }
            BatsmanPose(
                bodyShiftX = 3f * dpPx * kneelT,
                crouchY = 4f * dpPx + 11f * dpPx * kneelT,
                torsoLeanDeg = lerpFloat(11f, 22f, kneelT),
                frontFootOffset = lerpOffset(stance.frontFootOffset, Offset(14.5f * dpPx, -5f * dpPx), kneelT),
                frontKneeOffset = lerpOffset(stance.frontKneeOffset, Offset(13.5f * dpPx, -13f * dpPx), kneelT),
                backFootOffset = lerpOffset(stance.backFootOffset, Offset(-12.5f * dpPx, 2f * dpPx), kneelT),
                backKneeOffset = lerpOffset(stance.backKneeOffset, Offset(-5.5f * dpPx, -4f * dpPx), kneelT),
                handsOffset = lerpOffset(stance.handsOffset, Offset(5.5f * dpPx, -36f * dpPx), kneelT),
                batAngleDeg = batAngle,
                trailStartDeg = -60f,
                trailSweepDeg = 175f
            )
        }
    }
}
