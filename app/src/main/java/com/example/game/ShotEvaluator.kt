package com.example.game

import kotlin.math.abs
import kotlin.random.Random

data class ShotEvaluationResult(
    val outcome: BallOutcome,
    val feedback: TimingFeedback,
    val hitTargetX: Float,
    val hitTargetZ: Float,
    val peakHeight: Float
)

/**
 * Evaluates human bat-swing timing relative to the ball's arrival at the batting crease.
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

        // Swinging way too early before the ball is even halfway down the pitch results in an air-whiff
        // (the ball keeps coming, though the player already burned their swing for this delivery)
        return when {
            absDelta <= 0.048f -> {
                // Dead-center sweet spot -> Lofted SIX!
                val side = if (delta < 0f) -0.45f else 0.45f
                ShotEvaluationResult(
                    outcome = BallOutcome.SIX,
                    feedback = TimingFeedback.PERFECT,
                    hitTargetX = side + (random.nextFloat() - 0.5f) * 0.5f,
                    hitTargetZ = -0.35f,
                    peakHeight = 0.92f
                )
            }
            absDelta <= 0.098f -> {
                // Crisp timing -> Racing Boundary FOUR!
                val direction = if (delta < 0f) -2.35f else 2.35f
                ShotEvaluationResult(
                    outcome = BallOutcome.FOUR,
                    feedback = TimingFeedback.GREAT,
                    hitTargetX = direction + (random.nextFloat() - 0.5f) * 0.35f,
                    hitTargetZ = 0.10f + random.nextFloat() * 0.18f,
                    peakHeight = 0.28f
                )
            }
            absDelta <= 0.148f -> {
                // Solid placement -> 2 or 3 runs into the deep outfield gap
                val isThree = absDelta <= 0.120f
                val direction = if (delta < 0f) -1.75f else 1.75f
                ShotEvaluationResult(
                    outcome = if (isThree) BallOutcome.THREE else BallOutcome.TWO,
                    feedback = TimingFeedback.GOOD,
                    hitTargetX = direction + (random.nextFloat() - 0.5f) * 0.25f,
                    hitTargetZ = if (isThree) 0.20f else 0.34f,
                    peakHeight = 0.22f
                )
            }
            absDelta <= 0.195f -> {
                // Slight mistime -> 1 run nudge past inner ring
                val direction = if (delta < 0f) -1.25f else 1.25f
                ShotEvaluationResult(
                    outcome = BallOutcome.ONE,
                    feedback = if (delta < 0f) TimingFeedback.TOO_EARLY else TimingFeedback.TOO_LATE,
                    hitTargetX = direction,
                    hitTargetZ = 0.56f,
                    peakHeight = 0.14f
                )
            }
            absDelta <= 0.228f -> {
                // Top edge / mistimed spooned catch straight toward a fielder!
                ShotEvaluationResult(
                    outcome = BallOutcome.CAUGHT,
                    feedback = if (delta < 0f) TimingFeedback.TOO_EARLY else TimingFeedback.TOO_LATE,
                    hitTargetX = if (delta < 0f) -1.45f else 1.45f,
                    hitTargetZ = 0.48f,
                    peakHeight = 0.46f
                )
            }
            else -> {
                // Complete whiff: caller lets the ball continue to the stumps!
                null
            }
        }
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
                peakHeight = 0.1f
            )
        } else {
            ShotEvaluationResult(
                outcome = BallOutcome.DOT,
                feedback = TimingFeedback.NONE,
                hitTargetX = ballLateralX,
                hitTargetZ = 1.10f,
                peakHeight = 0.1f
            )
        }
    }
}
