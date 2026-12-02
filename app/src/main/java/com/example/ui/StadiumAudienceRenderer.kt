package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AustraliaGold
import com.example.ui.theme.BoundaryGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.IndiaBlue
import com.example.ui.theme.IndiaBlueDark
import com.example.ui.theme.IndiaSaffron
import com.example.ui.theme.InkBlack
import kotlin.math.abs
import kotlin.math.sin

private val SpectatorSkinPalettes = listOf(
    Color(0xFFFFE6CE) to Color(0xFFE3B78E),
    Color(0xFFF3C79E) to Color(0xFFC99162),
    Color(0xFFDEA374) to Color(0xFFB27549)
)

private val HairShades = listOf(
    Color(0xFF171317),
    Color(0xFF2D1A14),
    Color(0xFF5D3422)
)

private val GlamDressColors = listOf(
    Color(0xFFE91E63), // Hot Pink
    Color(0xFFD81B45), // Glamorous Crimson
    Color(0xFFFF5252), // Electric Coral
    Color(0xFF2563EB), // Royal Electric Blue
    Color(0xFF14B8A6), // Emerald Teal
    Color(0xFFF59E0B)  // Sunlit Gold
)

private val DenimBlue = Color(0xFF285085)

internal fun DrawScope.drawStadiumSpectator(
    seatPos: Offset,
    scale: Float,
    shirtColor: Color,
    cheering: Boolean,
    cheerTimer: Float,
    index: Int
) {
    val isGirl = index % 2 == 0
    if (isGirl) {
        drawFemaleSpectator(
            seatPos = seatPos,
            scale = scale,
            cheering = cheering,
            cheerTimer = cheerTimer,
            index = index
        )
    } else {
        drawMaleSpectator(
            seatPos = seatPos,
            scale = scale,
            shirtColor = shirtColor,
            cheering = cheering,
            cheerTimer = cheerTimer,
            index = index
        )
    }
}

private fun DrawScope.drawFemaleSpectator(
    seatPos: Offset,
    scale: Float,
    cheering: Boolean,
    cheerTimer: Float,
    index: Int
) {
    val u = 1.dp.toPx() * scale
    val sx = seatPos.x
    val sy = seatPos.y
    val (skin, skinShadow) = SpectatorSkinPalettes[index % SpectatorSkinPalettes.size]
    val hairColor = HairShades[(index / 2) % HairShades.size]
    val dressColor = GlamDressColors[(index / 2) % GlamDressColors.size]
    val outfitStyle = (index / 2) % 3 // 0 = glam bodycon dress, 1 = off-shoulder crop + mini skirt, 2 = halter crop + denim shorts
    val hasSunglasses = (index / 2) % 4 == 1
    val hasPonytail = (index / 2) % 3 == 2

    val jumpOffset = if (cheering) {
        abs(sin(cheerTimer * 18f + index * 0.85f)) * 5.8f * u
    } else {
        0f
    }
    val wave = if (cheering) sin(cheerTimer * 26f + index * 1.15f) * 2.8f * u else 0f

    val baseFeetY = sy - jumpOffset
    val hipY = if (cheering) baseFeetY - 7.8f * u else sy - 1.2f * u
    val waistY = hipY - 4.0f * u
    val shoulderY = waistY - 5.4f * u
    val headCenter = Offset(sx, shoulderY - 4.8f * u)

    // 1. Long Flowing Hair Back Layer (behind shoulders & neck)
    if (hasPonytail) {
        val ponySway = if (cheering) sin(cheerTimer * 18f + index) * 2.0f * u else 0.8f * u
        val ponyPath = Path().apply {
            moveTo(headCenter.x + 2.0f * u, headCenter.y - 3.6f * u)
            quadraticTo(
                headCenter.x + 6.4f * u + ponySway,
                headCenter.y - 1.2f * u,
                headCenter.x + 5.6f * u + ponySway,
                shoulderY + 4.2f * u
            )
            quadraticTo(
                headCenter.x + 3.4f * u + ponySway * 0.5f,
                shoulderY + 2.0f * u,
                headCenter.x + 2.0f * u,
                headCenter.y - 1.2f * u
            )
            close()
        }
        drawPath(path = ponyPath, color = hairColor)
    } else {
        val hairFlow = Path().apply {
            moveTo(headCenter.x - 4.4f * u, headCenter.y - 1.4f * u)
            quadraticTo(headCenter.x - 6.0f * u, shoulderY + 1.5f * u, headCenter.x - 5.2f * u, shoulderY + 5.6f * u)
            lineTo(headCenter.x + 5.2f * u, shoulderY + 5.6f * u)
            quadraticTo(headCenter.x + 6.0f * u, shoulderY + 1.5f * u, headCenter.x + 4.4f * u, headCenter.y - 1.4f * u)
            close()
        }
        drawPath(path = hairFlow, color = hairColor)
    }

    // 2. Shapely Feminine Legs (standing jumping legs on cheer, or seated crossed/bent legs on bench)
    if (cheering) {
        drawAudienceLimb(Offset(sx - 2.0f * u, hipY), Offset(sx - 2.4f * u, baseFeetY), 2.3f * u, skin, 0.7f * u)
        drawAudienceLimb(Offset(sx + 2.0f * u, hipY), Offset(sx + 2.4f * u, baseFeetY), 2.3f * u, skin, 0.7f * u)
        // Stylish white/gold sneakers
        drawCircle(ChalkWhite, 1.3f * u, Offset(sx - 2.5f * u, baseFeetY))
        drawCircle(ChalkWhite, 1.3f * u, Offset(sx + 2.5f * u, baseFeetY))
    } else {
        drawAudienceLimb(Offset(sx - 1.9f * u, sy - 0.5f * u), Offset(sx - 2.5f * u, sy + 4.4f * u), 2.2f * u, skin, 0.7f * u)
        drawAudienceLimb(Offset(sx + 1.9f * u, sy - 0.5f * u), Offset(sx + 2.5f * u, sy + 4.4f * u), 2.2f * u, skin, 0.7f * u)
    }

    // 3. Neck & Collarbone / Bare Shoulders
    drawAudienceLimb(Offset(sx, shoulderY + 1.0f * u), Offset(sx, headCenter.y + 2.4f * u), 2.1f * u, skinShadow, 0.5f * u)
    drawLine(
        color = skin,
        start = Offset(sx - 4.0f * u, shoulderY + 0.6f * u),
        end = Offset(sx + 4.0f * u, shoulderY + 0.6f * u),
        strokeWidth = 2.1f * u,
        cap = StrokeCap.Round
    )

    // 4. Glamorous Feminine Stadium Outfit (Hourglass Silhouette + Skirt / Dress / Denim Shorts)
    when (outfitStyle) {
        0 -> {
            // Glamorous fitted sleeveless mini-dress with sweetheart neckline & contoured flare
            val dressPath = Path().apply {
                moveTo(sx - 3.3f * u, shoulderY + 0.8f * u)
                lineTo(sx, shoulderY + 2.6f * u)
                lineTo(sx + 3.3f * u, shoulderY + 0.8f * u)
                quadraticTo(sx + 3.7f * u, (shoulderY + waistY) * 0.5f, sx + 2.5f * u, waistY)
                quadraticTo(sx + 4.6f * u, hipY - 0.8f * u, sx + 4.9f * u, hipY + 2.2f * u)
                lineTo(sx - 4.9f * u, hipY + 2.2f * u)
                quadraticTo(sx - 4.6f * u, hipY - 0.8f * u, sx - 2.5f * u, waistY)
                quadraticTo(sx - 3.7f * u, (shoulderY + waistY) * 0.5f, sx - 3.3f * u, shoulderY + 0.8f * u)
                close()
            }
            drawPath(
                path = dressPath,
                brush = Brush.verticalGradient(
                    colors = listOf(dressColor, dressColor.copy(alpha = 0.86f)),
                    startY = shoulderY,
                    endY = hipY + 2f * u
                )
            )
            // Subtle gold belt accent at waist
            drawLine(
                color = BoundaryGold,
                start = Offset(sx - 2.4f * u, waistY),
                end = Offset(sx + 2.4f * u, waistY),
                strokeWidth = 1.0f * u,
                cap = StrokeCap.Round
            )
            drawPath(path = dressPath, color = InkBlack.copy(alpha = 0.65f), style = Stroke(width = 0.85f * u, join = StrokeJoin.Round))
        }
        1 -> {
            // Trendy off-shoulder crop top (showing midriff) + flared pleated mini skirt
            val topPath = Path().apply {
                moveTo(sx - 3.6f * u, shoulderY + 1.3f * u)
                quadraticTo(sx, shoulderY + 2.5f * u, sx + 3.6f * u, shoulderY + 1.3f * u)
                lineTo(sx + 2.6f * u, waistY - 0.5f * u)
                lineTo(sx - 2.6f * u, waistY - 0.5f * u)
                close()
            }
            drawPath(path = topPath, color = dressColor)
            drawPath(path = topPath, color = InkBlack.copy(alpha = 0.65f), style = Stroke(width = 0.8f * u))

            // Bare waist/midriff
            drawRect(
                color = skin,
                topLeft = Offset(sx - 2.3f * u, waistY - 0.6f * u),
                size = Size(4.6f * u, 1.9f * u)
            )

            // Flared skater mini skirt
            val skirtColor = if (dressColor == ChalkWhite) IndiaBlue else ChalkWhite
            val skirtPath = Path().apply {
                moveTo(sx - 2.7f * u, waistY + 1.1f * u)
                lineTo(sx + 2.7f * u, waistY + 1.1f * u)
                lineTo(sx + 5.2f * u, hipY + 2.0f * u)
                lineTo(sx - 5.2f * u, hipY + 2.0f * u)
                close()
            }
            drawPath(path = skirtPath, color = skirtColor)
            drawLine(
                color = dressColor,
                start = Offset(sx - 4.7f * u, hipY + 1.4f * u),
                end = Offset(sx + 4.7f * u, hipY + 1.4f * u),
                strokeWidth = 0.9f * u
            )
            drawPath(path = skirtPath, color = InkBlack.copy(alpha = 0.65f), style = Stroke(width = 0.8f * u, join = StrokeJoin.Round))
        }
        else -> {
            // Chic halter crop top + high-waist fitted denim shorts
            val halterPath = Path().apply {
                moveTo(sx - 2.0f * u, shoulderY + 0.5f * u)
                lineTo(sx + 2.0f * u, shoulderY + 0.5f * u)
                lineTo(sx + 3.2f * u, shoulderY + 2.8f * u)
                lineTo(sx + 2.5f * u, waistY - 0.4f * u)
                lineTo(sx - 2.5f * u, waistY - 0.4f * u)
                lineTo(sx - 3.2f * u, shoulderY + 2.8f * u)
                close()
            }
            drawPath(path = halterPath, color = dressColor)
            drawPath(path = halterPath, color = InkBlack.copy(alpha = 0.65f), style = Stroke(width = 0.8f * u))

            // Bare midriff
            drawRect(
                color = skin,
                topLeft = Offset(sx - 2.3f * u, waistY - 0.5f * u),
                size = Size(4.6f * u, 1.8f * u)
            )

            // High-waist fitted denim shorts
            val shortsPath = Path().apply {
                moveTo(sx - 2.8f * u, waistY + 1.1f * u)
                lineTo(sx + 2.8f * u, waistY + 1.1f * u)
                lineTo(sx + 4.0f * u, hipY + 1.6f * u)
                lineTo(sx + 0.4f * u, hipY + 1.6f * u)
                lineTo(sx, hipY + 0.3f * u)
                lineTo(sx - 0.4f * u, hipY + 1.6f * u)
                lineTo(sx - 4.0f * u, hipY + 1.6f * u)
                close()
            }
            drawPath(path = shortsPath, color = DenimBlue)
            drawPath(path = shortsPath, color = InkBlack.copy(alpha = 0.65f), style = Stroke(width = 0.8f * u, join = StrokeJoin.Round))
        }
    }

    // 5. Graceful Arms (raised & cheering on boundaries, or resting/clapping when seated)
    if (cheering) {
        val leftElbow = Offset(sx - 5.2f * u, shoulderY - 2.2f * u + wave * 0.4f)
        val leftHand = Offset(sx - 6.6f * u, shoulderY - 6.8f * u + wave)
        val rightElbow = Offset(sx + 5.2f * u, shoulderY - 2.2f * u - wave * 0.4f)
        val rightHand = Offset(sx + 6.6f * u, shoulderY - 6.8f * u - wave)
        drawAudienceLimb(Offset(sx - 3.6f * u, shoulderY + 0.9f * u), leftElbow, 1.7f * u, skin, 0.55f * u)
        drawAudienceLimb(leftElbow, leftHand, 1.5f * u, skin, 0.55f * u)
        drawAudienceLimb(Offset(sx + 3.6f * u, shoulderY + 0.9f * u), rightElbow, 1.7f * u, skin, 0.55f * u)
        drawAudienceLimb(rightElbow, rightHand, 1.5f * u, skin, 0.55f * u)
    } else {
        drawAudienceLimb(Offset(sx - 3.6f * u, shoulderY + 0.9f * u), Offset(sx - 4.6f * u, hipY - 0.6f * u), 1.6f * u, skin, 0.55f * u)
        drawAudienceLimb(Offset(sx + 3.6f * u, shoulderY + 0.9f * u), Offset(sx + 4.6f * u, hipY - 0.6f * u), 1.6f * u, skin, 0.55f * u)
    }

    // 6. Realistic Female Face, Expressive Eyes, Rose Lips, Gold Hoop Earrings & Glossy Hair Crown
    val headR = 3.5f * u
    val faceSize = Size(headR * 1.82f, headR * 2.02f)
    val faceTopLeft = Offset(headCenter.x - faceSize.width * 0.5f, headCenter.y - faceSize.height * 0.5f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skin, skinShadow),
            center = Offset(headCenter.x, headCenter.y - 0.6f * u),
            radius = headR * 1.35f
        ),
        topLeft = faceTopLeft,
        size = faceSize
    )
    drawOval(color = InkBlack.copy(alpha = 0.68f), topLeft = faceTopLeft, size = faceSize, style = Stroke(width = 0.75f * u))

    // Gold hoop earrings glint
    drawCircle(BoundaryGold, 0.75f * u, Offset(headCenter.x - headR * 0.92f, headCenter.y + 1.1f * u), style = Stroke(width = 0.6f * u))
    drawCircle(BoundaryGold, 0.75f * u, Offset(headCenter.x + headR * 0.92f, headCenter.y + 1.1f * u), style = Stroke(width = 0.6f * u))

    // Hair bangs framing the forehead + glossy shine
    drawArc(
        color = hairColor,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - headR * 1.06f, headCenter.y - headR * 1.12f),
        size = Size(headR * 2.12f, headR * 1.32f)
    )
    drawArc(
        color = Color.White.copy(alpha = 0.24f),
        startAngle = 215f,
        sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 0.75f, headCenter.y - headR * 0.92f),
        size = Size(headR * 1.50f, headR * 0.95f),
        style = Stroke(width = 0.8f * u, cap = StrokeCap.Round)
    )

    // Rosy cheek blush
    drawCircle(Color(0xFFFF758F).copy(alpha = 0.35f), 0.95f * u, Offset(headCenter.x - 1.6f * u, headCenter.y + 0.8f * u))
    drawCircle(Color(0xFFFF758F).copy(alpha = 0.35f), 0.95f * u, Offset(headCenter.x + 1.6f * u, headCenter.y + 0.8f * u))

    val eyeY = headCenter.y - 0.1f * u
    if (hasSunglasses) {
        drawRoundRect(
            color = Color(0xFF141821),
            topLeft = Offset(headCenter.x - 2.6f * u, eyeY - 0.9f * u),
            size = Size(2.2f * u, 1.5f * u),
            cornerRadius = CornerRadius(0.6f * u)
        )
        drawRoundRect(
            color = Color(0xFF141821),
            topLeft = Offset(headCenter.x + 0.4f * u, eyeY - 0.9f * u),
            size = Size(2.2f * u, 1.5f * u),
            cornerRadius = CornerRadius(0.6f * u)
        )
        drawLine(
            color = BoundaryGold,
            start = Offset(headCenter.x - 2.6f * u, eyeY - 0.8f * u),
            end = Offset(headCenter.x + 2.6f * u, eyeY - 0.8f * u),
            strokeWidth = 0.6f * u
        )
    } else {
        drawCircle(InkBlack, 0.55f * u, Offset(headCenter.x - 1.15f * u, eyeY))
        drawCircle(InkBlack, 0.55f * u, Offset(headCenter.x + 1.15f * u, eyeY))
    }

    // Glamorous crimson/rose lips (smiling or open cheer)
    if (cheering) {
        drawOval(
            color = Color(0xFFD81B45),
            topLeft = Offset(headCenter.x - 1.0f * u, headCenter.y + 1.2f * u),
            size = Size(2.0f * u, 1.4f * u)
        )
    } else {
        drawLine(
            color = Color(0xFFD81B45),
            start = Offset(headCenter.x - 1.0f * u, headCenter.y + 1.6f * u),
            end = Offset(headCenter.x + 1.0f * u, headCenter.y + 1.6f * u),
            strokeWidth = 0.9f * u,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMaleSpectator(
    seatPos: Offset,
    scale: Float,
    shirtColor: Color,
    cheering: Boolean,
    cheerTimer: Float,
    index: Int
) {
    val u = 1.dp.toPx() * scale
    val sx = seatPos.x
    val sy = seatPos.y
    val (skin, skinShadow) = SpectatorSkinPalettes[index % SpectatorSkinPalettes.size]
    val hairColor = HairShades[index % HairShades.size]
    val hasCap = index % 3 == 0
    val hasSunglasses = index % 5 == 0
    val hasBeard = index % 4 == 1

    val jumpOffset = if (cheering) {
        abs(sin(cheerTimer * 18f + index * 0.85f)) * 6.2f * u
    } else {
        0f
    }
    val wave = if (cheering) sin(cheerTimer * 26f + index * 1.15f) * 3.0f * u else 0f

    val baseFeetY = sy - jumpOffset
    val hipY = if (cheering) baseFeetY - 7.4f * u else sy - 1.0f * u
    val shoulderY = hipY - 9.2f * u
    val headCenter = Offset(sx, shoulderY - 4.7f * u)

    // 1. Athletic Legs / Denim Jeans
    if (cheering) {
        drawAudienceLimb(Offset(sx - 2.1f * u, hipY), Offset(sx - 2.5f * u, baseFeetY), 2.7f * u, DenimBlue, 0.7f * u)
        drawAudienceLimb(Offset(sx + 2.1f * u, hipY), Offset(sx + 2.5f * u, baseFeetY), 2.7f * u, DenimBlue, 0.7f * u)
        drawCircle(ChalkWhite, 1.3f * u, Offset(sx - 2.6f * u, baseFeetY))
        drawCircle(ChalkWhite, 1.3f * u, Offset(sx + 2.6f * u, baseFeetY))
    } else {
        drawAudienceLimb(Offset(sx - 2.1f * u, sy - 0.5f * u), Offset(sx - 2.8f * u, sy + 4.4f * u), 2.6f * u, DenimBlue, 0.7f * u)
        drawAudienceLimb(Offset(sx + 2.1f * u, sy - 0.5f * u), Offset(sx + 2.8f * u, sy + 4.4f * u), 2.6f * u, DenimBlue, 0.7f * u)
    }

    // 2. Athletic Boy Match-Day Jersey / Tee Torso
    val torsoPath = Path().apply {
        moveTo(sx - 4.8f * u, shoulderY)
        lineTo(sx + 4.8f * u, shoulderY)
        lineTo(sx + 3.6f * u, hipY + 0.8f * u)
        lineTo(sx - 3.6f * u, hipY + 0.8f * u)
        close()
    }
    drawPath(path = torsoPath, color = shirtColor)
    clipPath(torsoPath) {
        // Athletic collar & chest stripe
        drawLine(
            color = if (shirtColor == ChalkWhite) IndiaBlue else ChalkWhite.copy(alpha = 0.85f),
            start = Offset(sx - 4.4f * u, shoulderY + 3.4f * u),
            end = Offset(sx + 4.4f * u, shoulderY + 3.4f * u),
            strokeWidth = 1.4f * u
        )
    }
    drawPath(path = torsoPath, color = InkBlack.copy(alpha = 0.70f), style = Stroke(width = 0.9f * u, join = StrokeJoin.Round))

    // 3. Arms (Short Jersey Sleeve + Forearm)
    if (cheering) {
        val leftElbow = Offset(sx - 5.6f * u, shoulderY - 2.0f * u + wave * 0.4f)
        val leftHand = Offset(sx - 6.8f * u, shoulderY - 6.8f * u + wave)
        val rightElbow = Offset(sx + 5.6f * u, shoulderY - 2.0f * u - wave * 0.4f)
        val rightHand = Offset(sx + 6.8f * u, shoulderY - 6.8f * u - wave)
        drawAudienceLimb(Offset(sx - 4.4f * u, shoulderY + 0.8f * u), leftElbow, 2.1f * u, shirtColor, 0.6f * u)
        drawAudienceLimb(leftElbow, leftHand, 1.8f * u, skin, 0.6f * u)
        drawAudienceLimb(Offset(sx + 4.4f * u, shoulderY + 0.8f * u), rightElbow, 2.1f * u, shirtColor, 0.6f * u)
        drawAudienceLimb(rightElbow, rightHand, 1.8f * u, skin, 0.6f * u)
    } else {
        drawAudienceLimb(Offset(sx - 4.4f * u, shoulderY + 1.0f * u), Offset(sx - 5.2f * u, hipY - 0.4f * u), 2.0f * u, skin, 0.6f * u)
        drawAudienceLimb(Offset(sx + 4.4f * u, shoulderY + 1.0f * u), Offset(sx + 5.2f * u, hipY - 0.4f * u), 2.0f * u, skin, 0.6f * u)
    }

    // 4. Neck, Male Face, Beard/Hair or Team India Cap
    drawAudienceLimb(Offset(sx, shoulderY + 0.6f * u), Offset(sx, headCenter.y + 2.5f * u), 2.3f * u, skinShadow, 0.5f * u)
    val headR = 3.5f * u
    val faceSize = Size(headR * 1.88f, headR * 2.02f)
    val faceTopLeft = Offset(headCenter.x - faceSize.width * 0.5f, headCenter.y - faceSize.height * 0.5f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skin, skinShadow),
            center = Offset(headCenter.x, headCenter.y - 0.6f * u),
            radius = headR * 1.35f
        ),
        topLeft = faceTopLeft,
        size = faceSize
    )
    drawOval(color = InkBlack.copy(alpha = 0.72f), topLeft = faceTopLeft, size = faceSize, style = Stroke(width = 0.8f * u))

    if (hasBeard) {
        drawArc(
            color = hairColor.copy(alpha = 0.85f),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(faceTopLeft.x + 0.6f * u, faceTopLeft.y + faceSize.height * 0.36f),
            size = Size(faceSize.width - 1.2f * u, faceSize.height * 0.60f),
            style = Stroke(width = 1.3f * u, cap = StrokeCap.Round)
        )
    }

    val eyeY = headCenter.y - 0.1f * u
    if (hasSunglasses) {
        drawRoundRect(
            color = Color(0xFF141821),
            topLeft = Offset(headCenter.x - 2.6f * u, eyeY - 0.9f * u),
            size = Size(2.2f * u, 1.4f * u),
            cornerRadius = CornerRadius(0.5f * u)
        )
        drawRoundRect(
            color = Color(0xFF141821),
            topLeft = Offset(headCenter.x + 0.4f * u, eyeY - 0.9f * u),
            size = Size(2.2f * u, 1.4f * u),
            cornerRadius = CornerRadius(0.5f * u)
        )
    } else {
        drawCircle(InkBlack, 0.58f * u, Offset(headCenter.x - 1.2f * u, eyeY))
        drawCircle(InkBlack, 0.58f * u, Offset(headCenter.x + 1.2f * u, eyeY))
    }

    if (cheering) {
        drawCircle(Color(0xFFB71C1C), 0.95f * u, Offset(headCenter.x, headCenter.y + 1.6f * u))
    }

    if (hasCap) {
        val capMain = if (index % 6 == 0) IndiaBlue else IndiaSaffron
        drawArc(
            color = capMain,
            startAngle = 175f,
            sweepAngle = 190f,
            useCenter = true,
            topLeft = Offset(headCenter.x - headR * 1.05f, headCenter.y - headR * 1.12f),
            size = Size(headR * 2.10f, headR * 1.25f)
        )
        drawLine(
            color = if (capMain == IndiaBlue) IndiaBlueDark else AustraliaGold,
            start = Offset(headCenter.x - headR * 0.4f, headCenter.y - headR * 0.3f),
            end = Offset(headCenter.x + headR * 1.35f, headCenter.y - headR * 0.1f),
            strokeWidth = 1.4f * u,
            cap = StrokeCap.Round
        )
    } else {
        // Modern styled men's hair
        drawArc(
            color = hairColor,
            startAngle = 178f,
            sweepAngle = 184f,
            useCenter = true,
            topLeft = Offset(headCenter.x - headR * 1.02f, headCenter.y - headR * 1.12f),
            size = Size(headR * 2.04f, headR * 1.18f)
        )
    }
}

private fun DrawScope.drawAudienceLimb(
    start: Offset,
    end: Offset,
    thickness: Float,
    fillColor: Color,
    outlineWidth: Float
) {
    drawLine(
        color = InkBlack.copy(alpha = 0.75f),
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
