package com.example.game

import kotlin.random.Random

/**
 * Automated AI bowler that mixes seam, swing, bouncers, yorkers, and off-spin,
 * adapts to repeated early/late swings, and gradually ramps pace with runs scored.
 */
class BowlingAlgorithm(
    private val random: Random = Random.Default
) {
    private var earlySwingStreak = 0
    private var lateSwingStreak = 0
    private var lastDeliveryType: DeliveryType? = null

    fun reset() {
        earlySwingStreak = 0
        lateSwingStreak = 0
        lastDeliveryType = null
    }

    fun recordPlayerTiming(feedback: TimingFeedback) {
        when (feedback) {
            TimingFeedback.TOO_EARLY -> {
                earlySwingStreak++
                lateSwingStreak = 0
            }
            TimingFeedback.TOO_LATE -> {
                lateSwingStreak++
                earlySwingStreak = 0
            }
            TimingFeedback.PERFECT, TimingFeedback.GREAT -> {
                earlySwingStreak = 0
                lateSwingStreak = 0
            }
            else -> Unit
        }
    }

    fun nextDelivery(currentRuns: Int, ballsBowled: Int): DeliveryPlan {
        val type = chooseDeliveryType(currentRuns, ballsBowled)
        lastDeliveryType = type

        // Progressive pace scaling: starts comfortable and gets brisker as score climbs, capped fairly.
        val difficultyFactor = (currentRuns / 180f).coerceIn(0f, 0.24f)
        val jitter = (random.nextFloat() - 0.5f) * 0.08f
        val durationSec = (type.baseDurationSec * (1f - difficultyFactor + jitter))
            .coerceIn(0.76f, 1.56f)

        val startX = (random.nextFloat() - 0.5f) * 0.24f
        // Most deliveries target the stumps or just outside off-stump so every ball is playable
        val lineTargetX = when (type) {
            DeliveryType.FAST_STRAIGHT -> (random.nextFloat() - 0.5f) * 0.14f
            DeliveryType.IN_SWINGER -> -0.18f + random.nextFloat() * 0.10f
            DeliveryType.BOUNCER -> (random.nextFloat() - 0.5f) * 0.16f
            DeliveryType.SLOWER_YORKER -> (random.nextFloat() - 0.5f) * 0.10f
            DeliveryType.OFF_SPIN -> -0.22f + random.nextFloat() * 0.12f
        }

        return DeliveryPlan(
            type = type,
            durationSec = durationSec,
            startX = startX,
            lineTargetX = lineTargetX,
            idealHitProgress = 0.90f
        )
    }

    private fun chooseDeliveryType(currentRuns: Int, ballsBowled: Int): DeliveryType {
        // First 2 balls of an innings are friendly seamers to help the player find rhythm
        if (ballsBowled < 2) {
            return DeliveryType.FAST_STRAIGHT
        }

        // Adaptive counter-play if the human keeps mistiming early or late
        if (earlySwingStreak >= 2) {
            return if (random.nextBoolean()) DeliveryType.SLOWER_YORKER else DeliveryType.OFF_SPIN
        }
        if (lateSwingStreak >= 2) {
            return if (random.nextBoolean()) DeliveryType.FAST_STRAIGHT else DeliveryType.BOUNCER
        }

        val pool = buildList {
            add(DeliveryType.FAST_STRAIGHT)
            add(DeliveryType.FAST_STRAIGHT)
            add(DeliveryType.IN_SWINGER)
            add(DeliveryType.OFF_SPIN)
            if (currentRuns >= 6 || ballsBowled >= 3) {
                add(DeliveryType.BOUNCER)
                add(DeliveryType.SLOWER_YORKER)
            }
        }.filter { it != lastDeliveryType }

        return pool[random.nextInt(pool.size)]
    }

    /**
     * Computes exact 3D-projected pitch coordinates of the ball at normalized flight progress [0..1.05].
     */
    fun computeBallPosition(plan: DeliveryPlan, progress: Float): BallPosition {
        val type = plan.type
        val p = progress.coerceIn(0f, 1.08f)

        // Lateral path: linear interpolation plus swing in air and sharp turn after bounce
        val baseX = plan.startX + (plan.lineTargetX - plan.startX) * p
        val swingCurve = if (p <= type.bounceProgress) {
            val preRatio = (p / type.bounceProgress).coerceIn(0f, 1f)
            type.swingAmount * preRatio * preRatio
        } else {
            val postRatio = ((p - type.bounceProgress) / (1f - type.bounceProgress)).coerceIn(0f, 1.2f)
            type.swingAmount + type.spinTurnAmount * postRatio
        }
        val lateralX = (baseX + swingCurve).coerceIn(-0.95f, 0.95f)

        // Vertical parabola: released from bowler's hand (~0.48f), dips to pitch (0f) at bounceProgress,
        // rises to bouncePeakHeight, then arcs down toward stumps (~0.18f)
        val heightY = if (p <= type.bounceProgress) {
            val u = (p / type.bounceProgress).coerceIn(0f, 1f)
            0.46f * (1f - u * u)
        } else {
            val u = ((p - type.bounceProgress) / (1f - type.bounceProgress)).coerceIn(0f, 1.2f)
            val arc = 4f * type.bouncePeakHeight * u * (1f - u * 0.85f)
            arc.coerceAtLeast(0.04f)
        }

        return BallPosition(lateralX = lateralX, heightY = heightY)
    }
}

data class BallPosition(
    val lateralX: Float,
    val heightY: Float
)
