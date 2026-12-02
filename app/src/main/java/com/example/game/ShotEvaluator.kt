package com.example.game

import kotlin.math.abs
import kotlin.random.Random

data class ShotEvaluationResult(
    val outcome: BallOutcome,
    val feedback: TimingFeedback,
    val hitTargetX: Float,
    val hitTargetZ: Float,
    val peakHeight: Float,
    val shotType: CricketShotType = CricketShotType.COVER_DRIVE
)

/**
 * Evaluates human bat-swing timing relative to the ball's arrival at the batting crease
 * and selects an authentic cricket stroke matching the delivery type and timing window.
 */
class ShotEvaluator(
    private val random: Random = Random.Default
) {

    fun evaluateSwing(
        ballProgress: Float,
        plan: DeliveryPlan
    ): ShotEvaluationResult? {
        val delta = ballProgress - plan.idealHitProgress
        val absDelta = abs(delta)

        return when {
            absDelta <= 0.048f -> {
                val shotType = selectShotForOutcome(plan.type, BallOutcome.SIX, delta, absDelta)
                val targetX = targetXForShot(shotType, spread = 0.55f, boundaryScale = 1.0f)
                ShotEvaluationResult(
                    outcome = BallOutcome.SIX,
                    feedback = TimingFeedback.PERFECT,
                    hitTargetX = targetX,
                    hitTargetZ = if (shotType == CricketShotType.HELICOPTER_SHOT || shotType == CricketShotType.STRAIGHT_LOFTED_DRIVE) -0.74f else -0.66f,
                    peakHeight = if (shotType == CricketShotType.HELICOPTER_SHOT) 1.08f else 1.04f,
                    shotType = shotType
                )
            }
            absDelta <= 0.098f -> {
                val shotType = selectShotForOutcome(plan.type, BallOutcome.FOUR, delta, absDelta)
                val targetX = targetXForShot(shotType, spread = 0.45f, boundaryScale = 1.65f)
                ShotEvaluationResult(
                    outcome = BallOutcome.FOUR,
                    feedback = TimingFeedback.GREAT,
                    hitTargetX = targetX,
                    hitTargetZ = -0.14f - random.nextFloat() * 0.06f,
                    peakHeight = if (shotType == CricketShotType.STRAIGHT_LOFTED_DRIVE || shotType == CricketShotType.HELICOPTER_SHOT) 0.28f else 0.22f,
                    shotType = shotType
                )
            }
            absDelta <= 0.148f -> {
                val isThree = absDelta <= 0.120f
                val outcome = if (isThree) BallOutcome.THREE else BallOutcome.TWO
                val shotType = selectShotForOutcome(plan.type, outcome, delta, absDelta)
                val targetX = targetXForShot(shotType, spread = 0.28f, boundaryScale = 1.05f)
                ShotEvaluationResult(
                    outcome = outcome,
                    feedback = TimingFeedback.GOOD,
                    hitTargetX = targetX,
                    hitTargetZ = if (isThree) 0.20f else 0.34f,
                    peakHeight = 0.22f,
                    shotType = shotType
                )
            }
            absDelta <= 0.195f -> {
                val shotType = selectShotForOutcome(plan.type, BallOutcome.ONE, delta, absDelta)
                val targetX = targetXForShot(shotType, spread = 0.18f, boundaryScale = 0.78f)
                ShotEvaluationResult(
                    outcome = BallOutcome.ONE,
                    feedback = if (delta < 0f) TimingFeedback.TOO_EARLY else TimingFeedback.TOO_LATE,
                    hitTargetX = targetX,
                    hitTargetZ = 0.56f,
                    peakHeight = 0.14f,
                    shotType = shotType
                )
            }
            absDelta <= 0.228f -> {
                val shotType = selectShotForOutcome(plan.type, BallOutcome.CAUGHT, delta, absDelta)
                val targetX = targetXForShot(shotType, spread = 0.15f, boundaryScale = 0.92f)
                ShotEvaluationResult(
                    outcome = BallOutcome.CAUGHT,
                    feedback = if (delta < 0f) TimingFeedback.TOO_EARLY else TimingFeedback.TOO_LATE,
                    hitTargetX = targetX,
                    hitTargetZ = 0.48f,
                    peakHeight = 0.46f,
                    shotType = shotType
                )
            }
            else -> null
        }
    }

    fun selectShadowShotForDelivery(plan: DeliveryPlan?, swingIndex: Int): CricketShotType {
        if (plan == null) {
            val entries = CricketShotType.entries
            return entries[swingIndex % entries.size]
        }
        return when (plan.type) {
            DeliveryType.SLOWER_YORKER -> CricketShotType.HELICOPTER_SHOT
            DeliveryType.BOUNCER -> if (swingIndex % 2 == 0) CricketShotType.PULL_SHOT else CricketShotType.SQUARE_CUT
            DeliveryType.OFF_SPIN -> if (swingIndex % 2 == 0) CricketShotType.SWEEP_SHOT else CricketShotType.COVER_DRIVE
            DeliveryType.IN_SWINGER -> if (swingIndex % 2 == 0) CricketShotType.HELICOPTER_SHOT else CricketShotType.STRAIGHT_LOFTED_DRIVE
            DeliveryType.FAST_STRAIGHT -> when (swingIndex % 3) {
                0 -> CricketShotType.COVER_DRIVE
                1 -> CricketShotType.STRAIGHT_LOFTED_DRIVE
                else -> CricketShotType.HELICOPTER_SHOT
            }
        }
    }

    private fun selectShotForOutcome(
        deliveryType: DeliveryType,
        outcome: BallOutcome,
        delta: Float,
        absDelta: Float
    ): CricketShotType {
        val isEarly = delta < 0f
        return when (outcome) {
            BallOutcome.SIX -> when (deliveryType) {
                DeliveryType.SLOWER_YORKER -> CricketShotType.HELICOPTER_SHOT
                DeliveryType.BOUNCER -> CricketShotType.PULL_SHOT
                DeliveryType.IN_SWINGER -> if (delta <= 0.012f) CricketShotType.HELICOPTER_SHOT else CricketShotType.STRAIGHT_LOFTED_DRIVE
                DeliveryType.OFF_SPIN -> if (isEarly) CricketShotType.SWEEP_SHOT else CricketShotType.STRAIGHT_LOFTED_DRIVE
                DeliveryType.FAST_STRAIGHT -> when {
                    absDelta <= 0.018f -> CricketShotType.HELICOPTER_SHOT
                    isEarly -> CricketShotType.STRAIGHT_LOFTED_DRIVE
                    else -> CricketShotType.COVER_DRIVE
                }
            }
            BallOutcome.FOUR -> when (deliveryType) {
                DeliveryType.SLOWER_YORKER -> if (delta <= 0.01f) CricketShotType.HELICOPTER_SHOT else CricketShotType.COVER_DRIVE
                DeliveryType.BOUNCER -> if (isEarly) CricketShotType.PULL_SHOT else CricketShotType.SQUARE_CUT
                DeliveryType.OFF_SPIN -> if (isEarly) CricketShotType.SWEEP_SHOT else CricketShotType.COVER_DRIVE
                DeliveryType.IN_SWINGER -> if (isEarly) CricketShotType.STRAIGHT_LOFTED_DRIVE else CricketShotType.COVER_DRIVE
                DeliveryType.FAST_STRAIGHT -> if (isEarly) CricketShotType.STRAIGHT_LOFTED_DRIVE else CricketShotType.COVER_DRIVE
            }
            else -> when (deliveryType) {
                DeliveryType.BOUNCER -> if (isEarly) CricketShotType.PULL_SHOT else CricketShotType.SQUARE_CUT
                DeliveryType.OFF_SPIN -> if (isEarly) CricketShotType.SWEEP_SHOT else CricketShotType.SQUARE_CUT
                DeliveryType.SLOWER_YORKER -> if (isEarly) CricketShotType.HELICOPTER_SHOT else CricketShotType.COVER_DRIVE
                DeliveryType.IN_SWINGER -> if (isEarly) CricketShotType.STRAIGHT_LOFTED_DRIVE else CricketShotType.COVER_DRIVE
                DeliveryType.FAST_STRAIGHT -> if (isEarly) CricketShotType.STRAIGHT_LOFTED_DRIVE else CricketShotType.COVER_DRIVE
            }
        }
    }

    private fun targetXForShot(
        shotType: CricketShotType,
        spread: Float,
        boundaryScale: Float
    ): Float {
        // Camera is behind keeper: left (-x) is leg-side, right (+x) is off-side, center (~0) is straight.
        val baseX = when (shotType) {
            CricketShotType.HELICOPTER_SHOT -> -1.15f
            CricketShotType.PULL_SHOT -> -1.95f
            CricketShotType.SWEEP_SHOT -> -1.85f
            CricketShotType.STRAIGHT_LOFTED_DRIVE -> -0.25f
            CricketShotType.COVER_DRIVE -> 1.75f
            CricketShotType.SQUARE_CUT -> 2.05f
        }
        return baseX * boundaryScale + (random.nextFloat() - 0.5f) * spread
    }

    /**
     * When the batsman misses or doesn't swing and the ball reaches the stumps (progress >= 1.02f),
     * determines if the ball hits the stumps (BOWLED) or passes safely outside (DOT).
     */
    fun evaluateBallPassingStumps(ballLateralX: Float): ShotEvaluationResult {
        val hitsStumps = abs(ballLateralX) <= 0.26f
        return if (hitsStumps) {
            ShotEvaluationResult(
                outcome = BallOutcome.BOWLED,
                feedback = TimingFeedback.MISSED,
                hitTargetX = ballLateralX,
                hitTargetZ = 1.05f,
                peakHeight = 0.1f,
                shotType = CricketShotType.COVER_DRIVE
            )
        } else {
            ShotEvaluationResult(
                outcome = BallOutcome.DOT,
                feedback = TimingFeedback.NONE,
                hitTargetX = ballLateralX,
                hitTargetZ = 1.10f,
                peakHeight = 0.1f,
                shotType = CricketShotType.COVER_DRIVE
            )
        }
    }
}
