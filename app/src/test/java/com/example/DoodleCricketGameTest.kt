package com.example

import com.example.audio.CrowdDynamicsCalculator
import com.example.game.BallOutcome
import com.example.game.BowlingAlgorithm
import com.example.game.CricketShotType
import com.example.game.DeliveryPlan
import com.example.game.DeliveryType
import com.example.game.GameMode
import com.example.game.MatchUiState
import com.example.game.ShotEvaluator
import com.example.game.TimingFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DoodleCricketGameTest {

    @Test
    fun `sweet spot swing yields six runs`() {
        val evaluator = ShotEvaluator(Random(42))
        val plan = DeliveryPlan(
            type = DeliveryType.FAST_STRAIGHT,
            durationSec = 1.0f,
            startX = 0f,
            lineTargetX = 0f,
            idealHitProgress = 0.90f
        )

        val result = evaluator.evaluateSwing(ballProgress = 0.90f, plan = plan)
        assertNotNull(result)
        assertEquals(BallOutcome.SIX, result!!.outcome)
        assertEquals(TimingFeedback.PERFECT, result.feedback)
    }

    @Test
    fun `great timing yields four runs`() {
        val evaluator = ShotEvaluator(Random(42))
        val plan = DeliveryPlan(
            type = DeliveryType.IN_SWINGER,
            durationSec = 1.1f,
            startX = 0f,
            lineTargetX = 0f,
            idealHitProgress = 0.90f
        )

        val result = evaluator.evaluateSwing(ballProgress = 0.83f, plan = plan)
        assertNotNull(result)
        assertEquals(BallOutcome.FOUR, result!!.outcome)
        assertEquals(TimingFeedback.GREAT, result.feedback)
    }

    @Test
    fun `good and okay timing produce 1 to 3 runs`() {
        val evaluator = ShotEvaluator(Random(42))
        val plan = DeliveryPlan(
            type = DeliveryType.FAST_STRAIGHT,
            durationSec = 1.0f,
            startX = 0f,
            lineTargetX = 0f,
            idealHitProgress = 0.90f
        )

        val goodResult = evaluator.evaluateSwing(ballProgress = 0.78f, plan = plan)
        assertNotNull(goodResult)
        assertTrue(goodResult!!.outcome.runs in 2..3)

        val okayResult = evaluator.evaluateSwing(ballProgress = 0.73f, plan = plan)
        assertNotNull(okayResult)
        assertEquals(BallOutcome.ONE, okayResult!!.outcome)
    }

    @Test
    fun `very early swing whiffs completely`() {
        val evaluator = ShotEvaluator(Random(42))
        val plan = DeliveryPlan(
            type = DeliveryType.OFF_SPIN,
            durationSec = 1.4f,
            startX = 0f,
            lineTargetX = 0f,
            idealHitProgress = 0.90f
        )

        val result = evaluator.evaluateSwing(ballProgress = 0.40f, plan = plan)
        assertNull(result)
    }

    @Test
    fun `missed straight ball hitting stumps bowls batsman`() {
        val evaluator = ShotEvaluator(Random(42))
        val result = evaluator.evaluateBallPassingStumps(ballLateralX = 0.05f)
        assertEquals(BallOutcome.BOWLED, result.outcome)
    }

    @Test
    fun `missed wide ball outside stumps is a dot ball`() {
        val evaluator = ShotEvaluator(Random(42))
        val result = evaluator.evaluateBallPassingStumps(ballLateralX = 0.45f)
        assertEquals(BallOutcome.DOT, result.outcome)
    }

    @Test
    fun `bowling algorithm adapts to repeated early swings with slower variations`() {
        val bowler = BowlingAlgorithm(Random(7))
        bowler.recordPlayerTiming(TimingFeedback.TOO_EARLY)
        bowler.recordPlayerTiming(TimingFeedback.TOO_EARLY)

        val plan = bowler.nextDelivery(currentRuns = 20, ballsBowled = 6)
        assertTrue(
            plan.type == DeliveryType.SLOWER_YORKER || plan.type == DeliveryType.OFF_SPIN
        )
    }

    @Test
    fun `bowling trajectory bounces on pitch and stays within lateral bounds`() {
        val bowler = BowlingAlgorithm(Random(11))
        DeliveryType.entries.forEach { deliveryType ->
            val plan = DeliveryPlan(deliveryType, deliveryType.baseDurationSec, 0.1f, 0.0f)
            val atBounce = bowler.computeBallPosition(plan, deliveryType.bounceProgress)
            assertTrue(atBounce.heightY <= 0.05f)
            val atCrease = bowler.computeBallPosition(plan, plan.idealHitProgress)
            assertTrue(atCrease.lateralX in -0.95f..0.95f)
            assertTrue(atCrease.heightY > 0f)
        }
    }

    @Test
    fun `scoreboard overs run rate and strike rate format accurately`() {
        val state = MatchUiState(
            mode = GameMode.TWO_OVERS,
            runs = 24,
            wickets = 1,
            ballsBowled = 8
        )
        assertEquals("1.2", state.oversText)
        assertEquals("18.0", state.runRateText)
        assertEquals("300", state.strikeRateText)
        assertEquals(4, state.ballsRemaining)
        assertEquals(6, state.fielders.size)
    }

    @Test
    fun `day and night cycle toggles every 50 runs`() {
        assertEquals(false, MatchUiState(runs = 0).isNightTime)
        assertEquals(false, MatchUiState(runs = 49).isNightTime)
        assertEquals(true, MatchUiState(runs = 50).isNightTime)
        assertEquals(true, MatchUiState(runs = 99).isNightTime)
        assertEquals(false, MatchUiState(runs = 100).isNightTime)
        assertEquals(false, MatchUiState(runs = 149).isNightTime)
        assertEquals(true, MatchUiState(runs = 150).isNightTime)
        assertEquals(false, MatchUiState(runs = 200).isNightTime)
    }

    @Test
    fun `four and six trajectories travel past the boundary rope`() {
        val evaluator = ShotEvaluator(Random(42))
        val plan = DeliveryPlan(DeliveryType.FAST_STRAIGHT, 1.0f, 0f, 0f, 0.90f)

        val four = evaluator.evaluateSwing(ballProgress = 0.83f, plan = plan)!!
        assertEquals(BallOutcome.FOUR, four.outcome)
        assertTrue(four.hitTargetZ < -0.05f)

        val six = evaluator.evaluateSwing(ballProgress = 0.90f, plan = plan)!!
        assertEquals(BallOutcome.SIX, six.outcome)
        assertTrue(six.hitTargetZ < -0.5f)
    }

    @Test
    fun `match state defaults to unpaused and toggles pause cleanly`() {
        val state = MatchUiState(runs = 12)
        assertEquals(false, state.isPaused)
        assertEquals(true, state.copy(isPaused = true).isPaused)
    }

    @Test
    fun `crowd audio intensity and volume scale up with runs scored and wickets taken`() {
        val lowScore = CrowdDynamicsCalculator.profileFor(totalRuns = 4, wicketsTaken = 0, eventRuns = 1)
        val highScore = CrowdDynamicsCalculator.profileFor(totalRuns = 96, wicketsTaken = 0, eventRuns = 1)
        assertTrue(highScore.intensity > lowScore.intensity)
        assertTrue(highScore.volumeScale > lowScore.volumeScale)
        assertTrue(highScore.durationScale > lowScore.durationScale)

        val fourRuns = CrowdDynamicsCalculator.profileFor(totalRuns = 30, wicketsTaken = 1, eventRuns = 4)
        val sixRuns = CrowdDynamicsCalculator.profileFor(totalRuns = 30, wicketsTaken = 1, eventRuns = 6)
        assertTrue(sixRuns.intensity > fourRuns.intensity)
        assertTrue(sixRuns.volumeScale > fourRuns.volumeScale)

        val firstWicket = CrowdDynamicsCalculator.profileFor(totalRuns = 40, wicketsTaken = 1, isWicket = true)
        val thirdWicket = CrowdDynamicsCalculator.profileFor(totalRuns = 40, wicketsTaken = 3, isWicket = true)
        assertTrue(thirdWicket.intensity > firstWicket.intensity)
        assertTrue(thirdWicket.volumeScale > firstWicket.volumeScale)
    }

    @Test
    fun `sweet spot yorker triggers dhoni helicopter shot and bouncer triggers pull or cut`() {
        val evaluator = ShotEvaluator(Random(17))

        val yorkerPlan = DeliveryPlan(DeliveryType.SLOWER_YORKER, 1.38f, 0f, 0f, 0.90f)
        val helicopterSix = evaluator.evaluateSwing(ballProgress = 0.90f, plan = yorkerPlan)!!
        assertEquals(BallOutcome.SIX, helicopterSix.outcome)
        assertEquals(CricketShotType.HELICOPTER_SHOT, helicopterSix.shotType)
        assertTrue(helicopterSix.hitTargetX < 0f)

        val bouncerPlan = DeliveryPlan(DeliveryType.BOUNCER, 0.98f, 0f, 0f, 0.90f)
        val pullFour = evaluator.evaluateSwing(ballProgress = 0.83f, plan = bouncerPlan)!!
        assertEquals(CricketShotType.PULL_SHOT, pullFour.shotType)
        assertTrue(pullFour.hitTargetX < 0f)

        val cutFour = evaluator.evaluateSwing(ballProgress = 0.97f, plan = bouncerPlan)!!
        assertEquals(CricketShotType.SQUARE_CUT, cutFour.shotType)
        assertTrue(cutFour.hitTargetX > 0f)

        val spinPlan = DeliveryPlan(DeliveryType.OFF_SPIN, 1.44f, 0f, 0f, 0.90f)
        val sweepSix = evaluator.evaluateSwing(ballProgress = 0.87f, plan = spinPlan)!!
        assertEquals(CricketShotType.SWEEP_SHOT, sweepSix.shotType)
        assertTrue(sweepSix.hitTargetX < 0f)

        val fastPlan = DeliveryPlan(DeliveryType.FAST_STRAIGHT, 1.02f, 0f, 0f, 0.90f)
        val coverDriveFour = evaluator.evaluateSwing(ballProgress = 0.96f, plan = fastPlan)!!
        assertEquals(CricketShotType.COVER_DRIVE, coverDriveFour.shotType)
        assertTrue(coverDriveFour.hitTargetX > 0f)

        val straightDriveFour = evaluator.evaluateSwing(ballProgress = 0.84f, plan = fastPlan)!!
        assertEquals(CricketShotType.STRAIGHT_LOFTED_DRIVE, straightDriveFour.shotType)
    }
}
