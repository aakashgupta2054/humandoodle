package com.example.game

enum class GameMode(
    val label: String,
    val shortLabel: String,
    val maxBalls: Int?,
    val maxWickets: Int
) {
    ENDLESS("Endless", "Endless", null, 3),
    TWO_OVERS("2 Overs", "2 Ov", 12, 3),
    FIVE_OVERS("5 Overs", "5 Ov", 30, 5)
}

enum class DeliveryType(
    val displayName: String,
    val baseDurationSec: Float,
    val bounceProgress: Float,
    val bouncePeakHeight: Float,
    val swingAmount: Float,
    val spinTurnAmount: Float
) {
    FAST_STRAIGHT(
        displayName = "Fast Seam",
        baseDurationSec = 1.02f,
        bounceProgress = 0.66f,
        bouncePeakHeight = 0.24f,
        swingAmount = 0.0f,
        spinTurnAmount = 0.0f
    ),
    IN_SWINGER(
        displayName = "In-Swing",
        baseDurationSec = 1.12f,
        bounceProgress = 0.68f,
        bouncePeakHeight = 0.22f,
        swingAmount = 0.24f,
        spinTurnAmount = 0.0f
    ),
    BOUNCER(
        displayName = "Bouncer",
        baseDurationSec = 0.98f,
        bounceProgress = 0.48f,
        bouncePeakHeight = 0.42f,
        swingAmount = -0.05f,
        spinTurnAmount = 0.0f
    ),
    SLOWER_YORKER(
        displayName = "Slow Yorker",
        baseDurationSec = 1.38f,
        bounceProgress = 0.84f,
        bouncePeakHeight = 0.12f,
        swingAmount = 0.08f,
        spinTurnAmount = 0.0f
    ),
    OFF_SPIN(
        displayName = "Off Spin",
        baseDurationSec = 1.44f,
        bounceProgress = 0.72f,
        bouncePeakHeight = 0.28f,
        swingAmount = -0.10f,
        spinTurnAmount = 0.26f
    )
}

data class DeliveryPlan(
    val type: DeliveryType,
    val durationSec: Float,
    val startX: Float,
    val lineTargetX: Float, // 0f is dead center on middle stump
    val idealHitProgress: Float = 0.90f
)

enum class BallOutcome(
    val callout: String,
    val runs: Int,
    val isWicket: Boolean,
    val pipSymbol: String
) {
    SIX("6", 6, false, "6"),
    FOUR("4", 4, false, "4"),
    THREE("3", 3, false, "3"),
    TWO("2", 2, false, "2"),
    ONE("1", 1, false, "1"),
    DOT("0", 0, false, "•"),
    BOWLED("BOWLED!", 0, true, "W"),
    CAUGHT("CAUGHT OUT!", 0, true, "W")
}

enum class TimingFeedback(val label: String) {
    NONE(""),
    PERFECT("PERFECT TIMING!"),
    GREAT("GREAT SHOT!"),
    GOOD("NICE TIMING!"),
    OKAY("TIMED IT!"),
    TOO_EARLY("TOO EARLY!"),
    TOO_LATE("TOO LATE!"),
    MISSED("CLEAN BOWLED!")
}

enum class CricketShotType {
    HELICOPTER_SHOT,
    COVER_DRIVE,
    STRAIGHT_LOFTED_DRIVE,
    PULL_SHOT,
    SQUARE_CUT,
    SWEEP_SHOT
}

enum class PlayPhase {
    READY_TO_START,
    BOWLER_RUN_UP,
    BALL_IN_FLIGHT,
    BALL_HIT_FLYING,
    WICKET_SHATTER,
    BALL_RESULT_PAUSE,
    INNINGS_OVER
}

data class BallRenderState(
    val isVisible: Boolean = false,
    val progress: Float = 0f, // 0f = bowler hand, 0.90f = batting crease, 1.05f = stumps
    val lateralX: Float = 0f, // -1f..1f across pitch width
    val heightY: Float = 0.35f, // elevation above pitch surface
    val spinRotationDeg: Float = 0f,
    val inHitZone: Boolean = false,
    val sweetSpotProximity: Float = 0f // 0f..1f (1f = dead center sweet spot)
)

enum class FielderActionPose {
    IDLE,
    CHASING,
    CATCHING_READY,
    CAUGHT_BALL,
    PICKING_UP,
    HOLDING_BALL,
    THROWING_TO_BOWLER
}

data class ReturnThrowState(
    val active: Boolean = false,
    val fromFielderId: Int = -1,
    val progress: Float = 0f, // 0f = leaving fielder's hand, 1f = caught by bowler
    val fromEndX: Float = 0f,
    val fromEndZ: Float = 0.4f
)

data class HitTrajectoryState(
    val active: Boolean = false,
    val startX: Float = 0f,
    val startZ: Float = 0.90f,
    val endX: Float = 0f,
    val endZ: Float = -0.3f,
    val peakHeight: Float = 0.4f,
    val progress: Float = 0f,
    val isSix: Boolean = false,
    val isFour: Boolean = false,
    val isCaught: Boolean = false,
    val isFielded: Boolean = false
)

/**
 * Represents a cricketer fielder positioned on the outfield (screen-normalized x: 0..1, y: 0.28..0.86).
 */
data class FielderState(
    val id: Int,
    val homeX: Float,
    val homeY: Float,
    val currentX: Float = homeX,
    val currentY: Float = homeY,
    val isChasing: Boolean = false,
    val isCelebrating: Boolean = false,
    val actionPose: FielderActionPose = FielderActionPose.IDLE,
    val hasBallInHand: Boolean = false,
    val chaseProgress: Float = 0f
)

/**
 * Tracks striker & non-striker sprinting between creases for 1, 2, or 3 runs.
 */
data class RunningBetweenWicketsState(
    val active: Boolean = false,
    val totalRuns: Int = 0,
    val progress: Float = 0f, // 0f..1f across the full run sequence
    val strikerZ: Float = 0.90f,
    val nonStrikerZ: Float = 0.06f
)

data class OverBallPip(
    val symbol: String,
    val runs: Int,
    val isWicket: Boolean
)

data class ConfettiParticle(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorIndex: Int,
    val sizeDp: Float
)

data class MatchUiState(
    val mode: GameMode = GameMode.ENDLESS,
    val phase: PlayPhase = PlayPhase.READY_TO_START,
    val runs: Int = 0,
    val wickets: Int = 0,
    val ballsBowled: Int = 0,
    val sixes: Int = 0,
    val fours: Int = 0,
    val dots: Int = 0,
    val bestScore: Int = 0,
    val isNewBest: Boolean = false,
    val soundEnabled: Boolean = true,
    val commentaryEnabled: Boolean = true,
    val isPaused: Boolean = false,
    val bowlerRunUpProgress: Float = 0f,
    val batSwingProgress: Float = 0f, // 0f = ready stance, 0f..1f = swinging arc
    val isSwinging: Boolean = false,
    val activeShotType: CricketShotType = CricketShotType.COVER_DRIVE,
    val stumpShatterProgress: Float = 0f,
    val currentDelivery: DeliveryPlan? = null,
    val ball: BallRenderState = BallRenderState(),
    val hitTrajectory: HitTrajectoryState = HitTrajectoryState(),
    val returnThrow: ReturnThrowState = ReturnThrowState(),
    val fielders: List<FielderState> = defaultFielders(),
    val runningState: RunningBetweenWicketsState = RunningBetweenWicketsState(),
    val crowdCheerTimer: Float = 0f,
    val commentaryTimer: Float = 0f,
    val crowdShoutText: String = "",
    val wicketShakeTimer: Float = 0f,
    val lastOutcome: BallOutcome? = null,
    val timingFeedback: TimingFeedback = TimingFeedback.NONE,
    val calloutBanner: String = "",
    val currentOverPips: List<OverBallPip> = emptyList(),
    val particles: List<ConfettiParticle> = emptyList(),
    val partnershipStreak: Int = 0
) {
    val oversText: String
        get() = "${ballsBowled / 6}.${ballsBowled % 6}"

    val runRateText: String
        get() {
            if (ballsBowled == 0) return "0.0"
            val rr = (runs.toFloat() / ballsBowled.toFloat()) * 6f
            return String.format("%.1f", rr)
        }

    val strikeRateText: String
        get() {
            if (ballsBowled == 0) return "0"
            val sr = (runs.toFloat() / ballsBowled.toFloat()) * 100f
            return String.format("%.0f", sr)
        }

    val ballsRemaining: Int?
        get() = mode.maxBalls?.let { (it - ballsBowled).coerceAtLeast(0) }

    val isNightTime: Boolean
        get() = (runs / 50) % 2 == 1

    companion object {
        fun defaultFielders(): List<FielderState> = listOf(
            FielderState(id = 0, homeX = 0.14f, homeY = 0.46f), // Deep Cover / Mid-Off
            FielderState(id = 1, homeX = 0.86f, homeY = 0.46f), // Deep Mid-On / Long-On
            FielderState(id = 2, homeX = 0.12f, homeY = 0.61f), // Point / Extra Cover
            FielderState(id = 3, homeX = 0.88f, homeY = 0.61f), // Square Leg / Mid-Wicket
            FielderState(id = 4, homeX = 0.24f, homeY = 0.74f), // Third Man / Slip
            FielderState(id = 5, homeX = 0.76f, homeY = 0.74f)  // Fine Leg
        )
    }
}
