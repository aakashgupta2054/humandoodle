package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ComedyCommentaryEngine
import com.example.audio.CricketSoundEngine
import com.example.data.CricketPreferences
import com.example.data.CricketPreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class CricketGameViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val preferencesRepository = CricketPreferencesRepository(application)
    private val soundEngine = CricketSoundEngine()
    private val commentaryEngine = ComedyCommentaryEngine(application)
    private val bowlingAlgorithm = BowlingAlgorithm()
    private val shotEvaluator = ShotEvaluator()

    private val _uiState = MutableStateFlow(MatchUiState())
    val uiState: StateFlow<MatchUiState> = _uiState.asStateFlow()

    private var cachedPreferences = CricketPreferences()
    private var gameLoopJob: Job? = null

    private var phaseElapsedSec = 0f
    private var hitCheckCooldownSec = 0f
    private var pendingOutcome: ShotEvaluationResult? = null
    private var particleIdCounter = 0
    private var shadowSwingCounter = 0

    // Active fielder chase target in normalized screen coordinates
    private var chasingFielderId: Int? = null
    private var chaseTargetX = 0.5f
    private var chaseTargetY = 0.5f

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                cachedPreferences = prefs
                soundEngine.enabled = prefs.soundEnabled
                commentaryEngine.enabled = prefs.commentaryEnabled
                _uiState.update { state ->
                    state.copy(
                        soundEnabled = prefs.soundEnabled,
                        commentaryEnabled = prefs.commentaryEnabled,
                        bestScore = maxOf(prefs.bestFor(state.mode), state.runs)
                    )
                }
            }
        }
    }

    fun selectMode(mode: GameMode) {
        val current = _uiState.value
        if (current.phase == PlayPhase.READY_TO_START || current.phase == PlayPhase.INNINGS_OVER) {
            _uiState.update {
                it.copy(
                    mode = mode,
                    bestScore = cachedPreferences.bestFor(mode)
                )
            }
        }
    }

    fun startNewMatch(mode: GameMode = _uiState.value.mode) {
        bowlingAlgorithm.reset()
        hitCheckCooldownSec = 0f
        pendingOutcome = null
        chasingFielderId = null
        phaseElapsedSec = 0f

        _uiState.value = MatchUiState(
            mode = mode,
            phase = PlayPhase.BOWLER_RUN_UP,
            bestScore = cachedPreferences.bestFor(mode),
            soundEnabled = cachedPreferences.soundEnabled,
            commentaryEnabled = cachedPreferences.commentaryEnabled,
            fielders = MatchUiState.defaultFielders(),
            calloutBanner = "PLAY GAME!"
        )
        ensureGameLoopRunning()
    }

    fun returnToModeSelect() {
        gameLoopJob?.cancel()
        gameLoopJob = null
        chasingFielderId = null
        soundEngine.stopAll()
        commentaryEngine.stop()
        _uiState.update {
            MatchUiState(
                mode = it.mode,
                phase = PlayPhase.READY_TO_START,
                bestScore = cachedPreferences.bestFor(it.mode),
                soundEnabled = cachedPreferences.soundEnabled,
                commentaryEnabled = cachedPreferences.commentaryEnabled,
                fielders = MatchUiState.defaultFielders()
            )
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEngine.enabled = enabled
        _uiState.update { it.copy(soundEnabled = enabled) }
        viewModelScope.launch {
            preferencesRepository.setSoundEnabled(enabled)
        }
    }

    fun setCommentaryEnabled(enabled: Boolean) {
        commentaryEngine.enabled = enabled
        _uiState.update { it.copy(commentaryEnabled = enabled) }
        viewModelScope.launch {
            preferencesRepository.setCommentaryEnabled(enabled)
        }
    }

    fun setAllAudioEnabled(enabled: Boolean) {
        soundEngine.enabled = enabled
        commentaryEngine.enabled = enabled
        _uiState.update {
            it.copy(
                soundEnabled = enabled,
                commentaryEnabled = enabled
            )
        }
        viewModelScope.launch {
            preferencesRepository.setSoundEnabled(enabled)
            preferencesRepository.setCommentaryEnabled(enabled)
        }
    }

    fun pauseMatch() {
        val current = _uiState.value
        if (current.phase != PlayPhase.READY_TO_START &&
            current.phase != PlayPhase.INNINGS_OVER &&
            !current.isPaused
        ) {
            soundEngine.stopAll()
            commentaryEngine.stop()
            _uiState.update { it.copy(isPaused = true) }
        }
    }

    fun resumeMatch() {
        if (_uiState.value.isPaused) {
            _uiState.update { it.copy(isPaused = false) }
        }
    }

    fun swingBat() {
        val state = _uiState.value
        if (state.isPaused) return

        // Allow tapping pitch on READY_TO_START to immediately jump into the match
        if (state.phase == PlayPhase.READY_TO_START) {
            startNewMatch(state.mode)
            return
        }

        // Practice / dry swing during bowler run-up or between balls: cycle through real cricket shots!
        if (state.phase == PlayPhase.BOWLER_RUN_UP || state.phase == PlayPhase.BALL_RESULT_PAUSE) {
            soundEngine.playWhiff()
            val shadowShot = shotEvaluator.selectShadowShotForDelivery(
                plan = state.currentDelivery,
                swingIndex = shadowSwingCounter++
            )
            _uiState.update {
                it.copy(
                    isSwinging = true,
                    batSwingProgress = 0.01f,
                    activeShotType = shadowShot
                )
            }
            return
        }

        if (state.phase != PlayPhase.BALL_IN_FLIGHT) {
            return
        }

        val plan = state.currentDelivery ?: return

        // Always swing the bat on every tap; gate only contact checks with a short 0.18s cooldown
        if (hitCheckCooldownSec > 0f) {
            _uiState.update {
                it.copy(
                    isSwinging = true,
                    batSwingProgress = 0.01f
                )
            }
            return
        }
        hitCheckCooldownSec = 0.18f

        val eval = shotEvaluator.evaluateSwing(state.ball.progress, plan)
        if (eval != null) {
            bowlingAlgorithm.recordPlayerTiming(eval.feedback)
            when (eval.outcome) {
                BallOutcome.SIX -> {
                    soundEngine.playBatHit(isBigHit = true)
                    soundEngine.playSixCheer(
                        totalRuns = state.runs + 6,
                        wicketsTaken = state.wickets,
                        streak = state.partnershipStreak + 1
                    )
                }
                BallOutcome.FOUR -> {
                    soundEngine.playBatHit(isBigHit = true)
                    soundEngine.playFourClap(
                        totalRuns = state.runs + 4,
                        wicketsTaken = state.wickets,
                        streak = state.partnershipStreak + 1
                    )
                }
                BallOutcome.ONE, BallOutcome.TWO, BallOutcome.THREE -> {
                    soundEngine.playBatHit(isBigHit = false)
                    soundEngine.playRunFootsteps(eval.outcome.runs)
                    soundEngine.playRunCrowdApplause(
                        eventRuns = eval.outcome.runs,
                        totalRuns = state.runs + eval.outcome.runs,
                        wicketsTaken = state.wickets,
                        streak = state.partnershipStreak
                    )
                }
                BallOutcome.CAUGHT -> {
                    soundEngine.playBatHit(isBigHit = false)
                }
                else -> {
                    soundEngine.playBatHit(isBigHit = false)
                }
            }
            launchHitBall(eval, state.ball.lateralX, state.ball.progress)
        } else {
            // Whiffed! Animate matching cricket shot swing, record early/late feedback, let ball continue
            soundEngine.playWhiff()
            val feedback = if (state.ball.progress < plan.idealHitProgress) {
                TimingFeedback.TOO_EARLY
            } else {
                TimingFeedback.TOO_LATE
            }
            val whiffShot = shotEvaluator.selectShadowShotForDelivery(
                plan = plan,
                swingIndex = shadowSwingCounter++
            )
            bowlingAlgorithm.recordPlayerTiming(feedback)
            _uiState.update {
                it.copy(
                    isSwinging = true,
                    batSwingProgress = 0.01f,
                    activeShotType = whiffShot,
                    timingFeedback = feedback,
                    calloutBanner = ""
                )
            }
        }
    }

    private fun launchHitBall(
        eval: ShotEvaluationResult,
        startX: Float,
        startZ: Float
    ) {
        pendingOutcome = eval
        phaseElapsedSec = 0f

        // Project target ball spot into normalized screen coords for nearest fielder chase
        val targetNorm = projectNormalizedScreen(eval.hitTargetX, eval.hitTargetZ)
        val clampedTargetX = targetNorm.first.coerceIn(0.06f, 0.94f)
        val clampedTargetY = targetNorm.second.coerceIn(0.30f, 0.84f)

        val currentFielders = _uiState.value.fielders
        val nearestFielder = currentFielders.minByOrNull { f ->
            hypot(f.homeX - clampedTargetX, f.homeY - clampedTargetY)
        }
        chasingFielderId = if (eval.outcome != BallOutcome.SIX) nearestFielder?.id else null
        chaseTargetX = clampedTargetX
        chaseTargetY = clampedTargetY

        val skyFireworks = when (eval.outcome) {
            BallOutcome.SIX -> createSkyFireworkBursts(
                centers = listOf(
                    0.16f to 0.18f,
                    0.84f to 0.18f,
                    0.27f to 0.23f,
                    0.73f to 0.23f
                ),
                particlesPerBurst = 18,
                spread = 0.34f
            )
            BallOutcome.FOUR -> createSkyFireworkBursts(
                centers = listOf(
                    0.18f to 0.20f,
                    0.82f to 0.20f
                ),
                particlesPerBurst = 16,
                spread = 0.28f
            )
            else -> emptyList()
        }

        val crowdCheerDuration = when (eval.outcome) {
            BallOutcome.SIX -> 2.60f
            BallOutcome.FOUR -> 2.15f
            else -> 0f
        }
        when (eval.outcome) {
            BallOutcome.SIX -> commentaryEngine.speakSixCommentary()
            BallOutcome.FOUR -> commentaryEngine.speakFourCommentary()
            else -> Unit
        }

        val runsToSprint = if (!eval.outcome.isWicket && eval.outcome.runs in 1..3) {
            eval.outcome.runs
        } else {
            0
        }

        val isCaughtShot = eval.outcome == BallOutcome.CAUGHT
        val isFieldedShot = !eval.outcome.isWicket && eval.outcome.runs in 1..3

        _uiState.update {
            it.copy(
                phase = PlayPhase.BALL_HIT_FLYING,
                isSwinging = true,
                batSwingProgress = 0.01f,
                activeShotType = eval.shotType,
                timingFeedback = eval.feedback,
                calloutBanner = eval.outcome.callout,
                crowdCheerTimer = crowdCheerDuration,
                commentaryTimer = 0f,
                crowdShoutText = "",
                ball = it.ball.copy(isVisible = false),
                hitTrajectory = HitTrajectoryState(
                    active = true,
                    startX = startX,
                    startZ = startZ.coerceIn(0.70f, 0.96f),
                    endX = eval.hitTargetX,
                    endZ = eval.hitTargetZ,
                    peakHeight = eval.peakHeight,
                    progress = 0f,
                    isSix = eval.outcome == BallOutcome.SIX,
                    isFour = eval.outcome == BallOutcome.FOUR,
                    isCaught = isCaughtShot,
                    isFielded = isFieldedShot
                ),
                runningState = RunningBetweenWicketsState(
                    active = runsToSprint > 0,
                    totalRuns = runsToSprint,
                    progress = 0f,
                    strikerZ = 0.90f,
                    nonStrikerZ = 0.06f
                ),
                fielders = it.fielders.map { f ->
                    val isChaser = f.id == chasingFielderId
                    f.copy(
                        isChasing = isChaser,
                        isCelebrating = false,
                        actionPose = if (isChaser) FielderActionPose.CHASING else FielderActionPose.IDLE,
                        hasBallInHand = false,
                        chaseProgress = 0f
                    )
                },
                particles = skyFireworks
            )
        }
    }

    private fun projectNormalizedScreen(lateralX: Float, z: Float): Pair<Float, Float> {
        val clampedZ = z.coerceIn(-0.2f, 1.15f)
        val py = 0.38f + (0.78f - 0.38f) * clampedZ
        val halfWidthAtZ = 0.09f + (0.27f - 0.09f) * clampedZ.coerceAtLeast(0.05f)
        val px = 0.5f + lateralX * halfWidthAtZ
        return px to py
    }

    private fun ensureGameLoopRunning() {
        if (gameLoopJob?.isActive == true) return
        gameLoopJob = viewModelScope.launch {
            var lastNanos = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                tick(dt)
                delay(16L)
            }
        }
    }

    private fun tick(dt: Float) {
        val state = _uiState.value
        if (state.isPaused) return
        if (state.phase == PlayPhase.READY_TO_START || state.phase == PlayPhase.INNINGS_OVER) {
            if (state.wicketShakeTimer > 0f || state.crowdCheerTimer > 0f || state.commentaryTimer > 0f || state.particles.isNotEmpty()) {
                val settleParticles = advanceSkyParticles(state.particles, dt)
                val settleCheer = (state.crowdCheerTimer - dt).coerceAtLeast(0f)
                val settleCommentary = (state.commentaryTimer - dt).coerceAtLeast(0f)
                _uiState.update {
                    it.copy(
                        wicketShakeTimer = (it.wicketShakeTimer - dt).coerceAtLeast(0f),
                        crowdCheerTimer = settleCheer,
                        commentaryTimer = settleCommentary,
                        crowdShoutText = if (settleCheer > 0f || settleCommentary > 0f) it.crowdShoutText else "",
                        particles = settleParticles
                    )
                }
            }
            return
        }

        phaseElapsedSec += dt
        if (hitCheckCooldownSec > 0f) {
            hitCheckCooldownSec = (hitCheckCooldownSec - dt).coerceAtLeast(0f)
        }

        // Advance bat swing animation independently whenever active
        var nextSwinging = state.isSwinging
        var nextBatProgress = state.batSwingProgress
        if (nextSwinging) {
            val swingRate = if (state.activeShotType == CricketShotType.HELICOPTER_SHOT) 2.55f else 3.45f
            nextBatProgress += dt * swingRate
            if (nextBatProgress >= 1f) {
                nextBatProgress = 0f
                nextSwinging = false
            }
        }

        // Advance sky firework sparkles
        val nextParticles = advanceSkyParticles(state.particles, dt)

        // Countdown crowd shout cheer, commentary bubble & wicket timers
        val nextCheerTimer = (state.crowdCheerTimer - dt).coerceAtLeast(0f)
        val nextCommentaryTimer = (state.commentaryTimer - dt).coerceAtLeast(0f)
        val nextShoutText = if (nextCheerTimer > 0f || nextCommentaryTimer > 0f) state.crowdShoutText else ""
        val nextShakeTimer = (state.wicketShakeTimer - dt).coerceAtLeast(0f)

        // Animate fielders chasing during BALL_HIT_FLYING, or jogging back to positions during run-up
        val updatedFielders = updateFielders(state.fielders, state.phase, dt)

        // Advance running between wickets (for 1, 2, or 3 runs)
        val updatedRunning = updateRunningBetweenWickets(state.runningState, dt)

        when (state.phase) {
            PlayPhase.BOWLER_RUN_UP -> {
                val runUpDuration = 0.72f
                val runProgress = (phaseElapsedSec / runUpDuration).coerceIn(0f, 1f)
                if (runProgress >= 1f) {
                    val plan = bowlingAlgorithm.nextDelivery(state.runs, state.ballsBowled)
                    soundEngine.playCrowdAnticipation(
                        totalRuns = state.runs,
                        wicketsTaken = state.wickets
                    )
                    hitCheckCooldownSec = 0f
                    pendingOutcome = null
                    chasingFielderId = null
                    phaseElapsedSec = 0f
                    val initPos = bowlingAlgorithm.computeBallPosition(plan, 0f)
                    _uiState.update {
                        it.copy(
                            phase = PlayPhase.BALL_IN_FLIGHT,
                            bowlerRunUpProgress = 1f,
                            isSwinging = nextSwinging,
                            batSwingProgress = nextBatProgress,
                            currentDelivery = plan,
                            timingFeedback = TimingFeedback.NONE,
                            calloutBanner = "",
                            crowdCheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            crowdShoutText = nextShoutText,
                            wicketShakeTimer = nextShakeTimer,
                            fielders = updatedFielders,
                            runningState = RunningBetweenWicketsState(),
                            particles = nextParticles,
                            ball = BallRenderState(
                                isVisible = true,
                                progress = 0f,
                                lateralX = initPos.lateralX,
                                heightY = initPos.heightY,
                                spinRotationDeg = 0f,
                                inHitZone = false,
                                sweetSpotProximity = 0f
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            bowlerRunUpProgress = runProgress,
                            isSwinging = nextSwinging,
                            batSwingProgress = nextBatProgress,
                            crowdCheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            crowdShoutText = nextShoutText,
                            wicketShakeTimer = nextShakeTimer,
                            fielders = updatedFielders,
                            runningState = RunningBetweenWicketsState(),
                            particles = nextParticles
                        )
                    }
                }
            }

            PlayPhase.BALL_IN_FLIGHT -> {
                val plan = state.currentDelivery ?: return
                val ballProgress = phaseElapsedSec / plan.durationSec
                val pos = bowlingAlgorithm.computeBallPosition(plan, ballProgress)

                val distToSweet = abs(ballProgress - plan.idealHitProgress)
                val inHitZone = distToSweet <= 0.17f
                val proximity = (1f - (distToSweet / 0.17f)).coerceIn(0f, 1f)

                if (ballProgress >= 1.03f) {
                    val passEval = shotEvaluator.evaluateBallPassingStumps(pos.lateralX)
                    if (passEval.outcome == BallOutcome.BOWLED) {
                        soundEngine.playWicketClatter()
                        soundEngine.playWicketCrowdReaction(
                            wicketsTaken = state.wickets + 1,
                            totalRuns = state.runs,
                            isAllOut = (state.wickets + 1) >= state.mode.maxWickets
                        )
                        commentaryEngine.speakOutCommentary(isCaught = false)
                        pendingOutcome = passEval
                        phaseElapsedSec = 0f
                        _uiState.update {
                            it.copy(
                                phase = PlayPhase.WICKET_SHATTER,
                                stumpShatterProgress = 0.01f,
                                wicketShakeTimer = 0.68f,
                                isSwinging = nextSwinging,
                                batSwingProgress = nextBatProgress,
                                timingFeedback = TimingFeedback.MISSED,
                                calloutBanner = "BOWLED!",
                                crowdCheerTimer = 0f,
                                commentaryTimer = 0f,
                                crowdShoutText = "",
                                fielders = updatedFielders,
                                particles = emptyList(),
                                ball = it.ball.copy(isVisible = false)
                            )
                        }
                    } else {
                        commitBallOutcome(
                            eval = passEval,
                            isSwinging = nextSwinging,
                            batProgress = nextBatProgress,
                            particles = nextParticles,
                            fielders = updatedFielders,
                            runningState = updatedRunning,
                            cheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            shoutText = nextShoutText,
                            shakeTimer = nextShakeTimer
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSwinging = nextSwinging,
                            batSwingProgress = nextBatProgress,
                            crowdCheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            crowdShoutText = nextShoutText,
                            wicketShakeTimer = nextShakeTimer,
                            fielders = updatedFielders,
                            particles = nextParticles,
                            ball = BallRenderState(
                                isVisible = true,
                                progress = ballProgress,
                                lateralX = pos.lateralX,
                                heightY = pos.heightY,
                                spinRotationDeg = ballProgress * 960f,
                                inHitZone = inHitZone,
                                sweetSpotProximity = proximity
                            )
                        )
                    }
                }
            }

            PlayPhase.BALL_HIT_FLYING -> {
                val runsCount = pendingOutcome?.outcome?.runs ?: 0
                val flightDuration = when {
                    state.hitTrajectory.isSix -> 1.06f
                    state.hitTrajectory.isFour -> 0.88f
                    runsCount >= 3 -> 1.15f
                    runsCount == 2 -> 0.95f
                    runsCount == 1 -> 0.78f
                    else -> 0.76f
                }
                val t = (phaseElapsedSec / flightDuration).coerceIn(0f, 1f)
                if (t >= 1f) {
                    val outcome = pendingOutcome
                    pendingOutcome = null
                    if (outcome != null) {
                        val isCaughtWicket = outcome.outcome == BallOutcome.CAUGHT
                        val isGroundPickup = !outcome.outcome.isWicket && outcome.outcome.runs in 1..3
                        val finalFielders = if (isCaughtWicket) {
                            soundEngine.playWicketClatter()
                            soundEngine.playWicketCrowdReaction(
                                wicketsTaken = state.wickets + 1,
                                totalRuns = state.runs,
                                isAllOut = (state.wickets + 1) >= state.mode.maxWickets
                            )
                            updatedFielders.map { f ->
                                if (f.id == chasingFielderId) {
                                    f.copy(
                                        isCelebrating = true,
                                        isChasing = false,
                                        actionPose = FielderActionPose.CAUGHT_BALL,
                                        hasBallInHand = true,
                                        chaseProgress = 1f
                                    )
                                } else {
                                    f.copy(
                                        isCelebrating = false,
                                        isChasing = false,
                                        actionPose = FielderActionPose.IDLE,
                                        hasBallInHand = false
                                    )
                                }
                            }
                        } else if (isGroundPickup) {
                            updatedFielders.map { f ->
                                if (f.id == chasingFielderId) {
                                    f.copy(
                                        isChasing = false,
                                        isCelebrating = false,
                                        actionPose = FielderActionPose.HOLDING_BALL,
                                        hasBallInHand = true,
                                        chaseProgress = 1f
                                    )
                                } else {
                                    f.copy(
                                        isChasing = false,
                                        actionPose = FielderActionPose.IDLE,
                                        hasBallInHand = false
                                    )
                                }
                            }
                        } else {
                            updatedFielders.map {
                                it.copy(
                                    isChasing = false,
                                    actionPose = FielderActionPose.IDLE,
                                    hasBallInHand = false,
                                    chaseProgress = 0f
                                )
                            }
                        }
                        if (isCaughtWicket) {
                            commentaryEngine.speakOutCommentary(isCaught = true)
                        }
                        commitBallOutcome(
                            eval = outcome,
                            isSwinging = nextSwinging,
                            batProgress = nextBatProgress,
                            particles = if (isCaughtWicket) emptyList() else nextParticles,
                            fielders = finalFielders,
                            runningState = RunningBetweenWicketsState(),
                            cheerTimer = if (isCaughtWicket) 0f else nextCheerTimer,
                            commentaryTimer = 0f,
                            shoutText = "",
                            shakeTimer = if (isCaughtWicket) 0.55f else nextShakeTimer,
                            preserveHitTarget = isCaughtWicket || isGroundPickup
                        )
                    }
                } else {
                    val flyingFielders = updatedFielders.map { f ->
                        if (f.id == chasingFielderId) {
                            val chaseP = (t / 0.86f).coerceIn(0f, 1f)
                            val pose = when {
                                state.hitTrajectory.isCaught && t >= 0.62f -> FielderActionPose.CATCHING_READY
                                state.hitTrajectory.isFielded && t >= 0.70f -> FielderActionPose.PICKING_UP
                                else -> FielderActionPose.CHASING
                            }
                            f.copy(
                                isChasing = true,
                                actionPose = pose,
                                hasBallInHand = false,
                                chaseProgress = chaseP
                            )
                        } else {
                            f
                        }
                    }
                    _uiState.update {
                        it.copy(
                            isSwinging = nextSwinging,
                            batSwingProgress = nextBatProgress,
                            crowdCheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            crowdShoutText = nextShoutText,
                            wicketShakeTimer = nextShakeTimer,
                            fielders = flyingFielders,
                            runningState = updatedRunning,
                            particles = nextParticles,
                            hitTrajectory = it.hitTrajectory.copy(progress = t)
                        )
                    }
                }
            }

            PlayPhase.WICKET_SHATTER -> {
                val shatterDuration = 0.88f
                val t = (phaseElapsedSec / shatterDuration).coerceIn(0f, 1f)
                if (t >= 1f) {
                    val outcome = pendingOutcome ?: ShotEvaluationResult(
                        outcome = BallOutcome.BOWLED,
                        feedback = TimingFeedback.MISSED,
                        hitTargetX = 0f,
                        hitTargetZ = 1.05f,
                        peakHeight = 0.1f
                    )
                    pendingOutcome = null
                    commitBallOutcome(
                        eval = outcome,
                        isSwinging = nextSwinging,
                        batProgress = nextBatProgress,
                        particles = nextParticles,
                        fielders = updatedFielders,
                        runningState = RunningBetweenWicketsState(),
                        cheerTimer = nextCheerTimer,
                        commentaryTimer = nextCommentaryTimer,
                        shoutText = nextShoutText,
                        shakeTimer = nextShakeTimer
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            stumpShatterProgress = t,
                            wicketShakeTimer = nextShakeTimer,
                            isSwinging = nextSwinging,
                            batSwingProgress = nextBatProgress,
                            crowdCheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            crowdShoutText = nextShoutText,
                            fielders = updatedFielders,
                            particles = nextParticles
                        )
                    }
                }
            }

            PlayPhase.BALL_RESULT_PAUSE -> {
                val showCatchOrPickup = state.lastOutcome == BallOutcome.CAUGHT || (state.lastOutcome?.runs in 1..3)
                val pauseDuration = when {
                    showCatchOrPickup -> 1.28f
                    state.crowdCheerTimer > 0f -> 0.85f
                    else -> 0.65f
                }
                if (phaseElapsedSec >= pauseDuration) {
                    phaseElapsedSec = 0f
                    chasingFielderId = null
                    _uiState.update {
                        it.copy(
                            phase = PlayPhase.BOWLER_RUN_UP,
                            bowlerRunUpProgress = 0f,
                            stumpShatterProgress = 0f,
                            wicketShakeTimer = nextShakeTimer,
                            hitTrajectory = HitTrajectoryState(),
                            returnThrow = ReturnThrowState(),
                            isSwinging = false,
                            batSwingProgress = 0f,
                            crowdCheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            crowdShoutText = nextShoutText,
                            fielders = updatedFielders.map { f ->
                                f.copy(
                                    isChasing = false,
                                    isCelebrating = false,
                                    actionPose = FielderActionPose.IDLE,
                                    hasBallInHand = false,
                                    chaseProgress = 0f
                                )
                            },
                            runningState = RunningBetweenWicketsState(),
                            particles = nextParticles
                        )
                    }
                } else {
                    val holdEndSec = 0.45f
                    val throwEndSec = 1.12f
                    val throwActive = showCatchOrPickup && phaseElapsedSec >= holdEndSec
                    val throwProgress = if (throwActive) {
                        ((phaseElapsedSec - holdEndSec) / (throwEndSec - holdEndSec)).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val throwFielders = if (throwActive) {
                        updatedFielders.map { f ->
                            if (f.id == chasingFielderId) {
                                f.copy(
                                    isCelebrating = false,
                                    hasBallInHand = false,
                                    actionPose = FielderActionPose.THROWING_TO_BOWLER,
                                    chaseProgress = 1f
                                )
                            } else {
                                f
                            }
                        }
                    } else {
                        updatedFielders
                    }
                    _uiState.update {
                        it.copy(
                            isSwinging = nextSwinging,
                            batSwingProgress = nextBatProgress,
                            crowdCheerTimer = nextCheerTimer,
                            commentaryTimer = nextCommentaryTimer,
                            crowdShoutText = nextShoutText,
                            wicketShakeTimer = nextShakeTimer,
                            returnThrow = if (throwActive) {
                                ReturnThrowState(
                                    active = true,
                                    fromFielderId = chasingFielderId ?: -1,
                                    progress = throwProgress,
                                    fromEndX = state.hitTrajectory.endX,
                                    fromEndZ = state.hitTrajectory.endZ
                                )
                            } else {
                                ReturnThrowState()
                            },
                            fielders = throwFielders,
                            particles = nextParticles
                        )
                    }
                }
            }

            PlayPhase.READY_TO_START, PlayPhase.INNINGS_OVER -> Unit
        }
    }

    private fun updateFielders(
        fielders: List<FielderState>,
        phase: PlayPhase,
        dt: Float
    ): List<FielderState> {
        return fielders.map { fielder ->
            if (phase == PlayPhase.BALL_RESULT_PAUSE &&
                (fielder.hasBallInHand || fielder.actionPose == FielderActionPose.THROWING_TO_BOWLER)
            ) {
                return@map fielder
            }
            val (tx, ty, speed) = if (phase == PlayPhase.BALL_HIT_FLYING && fielder.id == chasingFielderId) {
                Triple(chaseTargetX, chaseTargetY, 0.85f)
            } else {
                Triple(fielder.homeX, fielder.homeY, 0.35f)
            }
            val dx = tx - fielder.currentX
            val dy = ty - fielder.currentY
            val dist = hypot(dx, dy)
            if (dist < 0.005f) {
                fielder.copy(currentX = tx, currentY = ty)
            } else {
                val step = (speed * dt).coerceAtMost(dist)
                fielder.copy(
                    currentX = fielder.currentX + (dx / dist) * step,
                    currentY = fielder.currentY + (dy / dist) * step
                )
            }
        }
    }

    private fun updateRunningBetweenWickets(
        running: RunningBetweenWicketsState,
        dt: Float
    ): RunningBetweenWicketsState {
        if (!running.active || running.totalRuns <= 0) return running
        val totalDuration = when (running.totalRuns) {
            1 -> 0.72f
            2 -> 0.90f
            else -> 1.10f
        }
        val nextProgress = (running.progress + dt / totalDuration).coerceIn(0f, 1f)
        val totalDistance = running.totalRuns.toFloat() * nextProgress
        val completedLegs = totalDistance.toInt()
        val legFrac = totalDistance - completedLegs

        // Alternate direction on each completed run shuttle (0.90 <-> 0.06)
        val strikerGoingUp = (completedLegs % 2 == 0)
        val strikerZ = if (strikerGoingUp) {
            0.90f - legFrac * (0.90f - 0.06f)
        } else {
            0.06f + legFrac * (0.90f - 0.06f)
        }
        val nonStrikerZ = if (strikerGoingUp) {
            0.06f + legFrac * (0.90f - 0.06f)
        } else {
            0.90f - legFrac * (0.90f - 0.06f)
        }

        return running.copy(
            progress = nextProgress,
            strikerZ = strikerZ,
            nonStrikerZ = nonStrikerZ
        )
    }

    private fun commitBallOutcome(
        eval: ShotEvaluationResult,
        isSwinging: Boolean,
        batProgress: Float,
        particles: List<ConfettiParticle>,
        fielders: List<FielderState>,
        runningState: RunningBetweenWicketsState,
        cheerTimer: Float,
        commentaryTimer: Float,
        shoutText: String,
        shakeTimer: Float,
        preserveHitTarget: Boolean = false
    ) {
        val state = _uiState.value
        val outcome = eval.outcome
        val newRuns = state.runs + outcome.runs
        val newWickets = state.wickets + if (outcome.isWicket) 1 else 0
        val newBalls = state.ballsBowled + 1
        val newSixes = state.sixes + if (outcome == BallOutcome.SIX) 1 else 0
        val newFours = state.fours + if (outcome == BallOutcome.FOUR) 1 else 0
        val newDots = state.dots + if (outcome == BallOutcome.DOT) 1 else 0
        val newStreak = if (outcome.runs >= 4) state.partnershipStreak + 1 else if (outcome.isWicket) 0 else state.partnershipStreak

        val newPip = OverBallPip(
            symbol = outcome.pipSymbol,
            runs = outcome.runs,
            isWicket = outcome.isWicket
        )
        val baseOver = if (state.currentOverPips.size >= 6) emptyList() else state.currentOverPips
        val updatedOverPips = baseOver + newPip

        val reachedMaxWickets = newWickets >= state.mode.maxWickets
        val reachedMaxBalls = state.mode.maxBalls != null && newBalls >= state.mode.maxBalls
        val isInningsOver = reachedMaxWickets || reachedMaxBalls

        val previousBest = cachedPreferences.bestFor(state.mode)
        val isNewBest = newRuns > previousBest && newRuns > 0
        val displayBest = maxOf(previousBest, state.bestScore, newRuns)

        if (newRuns > previousBest) {
            viewModelScope.launch {
                preferencesRepository.updateBestScoreIfHigher(state.mode, newRuns)
            }
        }

        // Check Half-Century (50, 150...) & Century (100, 200...) sky fireworks milestones!
        val crossedCentury = !outcome.isWicket && (newRuns / 100) > (state.runs / 100)
        val crossedFifty = !outcome.isWicket && !crossedCentury && (newRuns / 50) > (state.runs / 50)

        val finalParticles: List<ConfettiParticle>
        val finalCheerTimer: Float
        val finalCommentaryTimer: Float
        val finalShoutText: String
        val finalCallout: String

        when {
            crossedCentury -> {
                val centuryRuns = (newRuns / 100) * 100
                soundEngine.playMilestoneOvation(
                    isCentury = true,
                    totalRuns = newRuns,
                    wicketsTaken = newWickets
                )
                commentaryEngine.speakMilestoneCommentary(isCentury = true)
                finalParticles = particles + createSkyFireworkBursts(
                    centers = listOf(
                        0.14f to 0.17f,
                        0.27f to 0.23f,
                        0.50f to 0.17f,
                        0.73f to 0.23f,
                        0.86f to 0.17f
                    ),
                    particlesPerBurst = 22,
                    spread = 0.38f
                )
                finalCheerTimer = maxOf(cheerTimer, 3.2f)
                finalCommentaryTimer = 0f
                finalShoutText = ""
                finalCallout = "$centuryRuns"
            }
            crossedFifty -> {
                val fiftyRuns = (newRuns / 50) * 50
                soundEngine.playMilestoneOvation(
                    isCentury = false,
                    totalRuns = newRuns,
                    wicketsTaken = newWickets
                )
                commentaryEngine.speakMilestoneCommentary(isCentury = false)
                finalParticles = particles + createSkyFireworkBursts(
                    centers = listOf(
                        0.16f to 0.18f,
                        0.28f to 0.23f,
                        0.72f to 0.23f,
                        0.84f to 0.18f
                    ),
                    particlesPerBurst = 20,
                    spread = 0.34f
                )
                finalCheerTimer = maxOf(cheerTimer, 2.7f)
                finalCommentaryTimer = 0f
                finalShoutText = ""
                finalCallout = "$fiftyRuns"
            }
            else -> {
                finalParticles = particles
                finalCheerTimer = cheerTimer
                finalCommentaryTimer = commentaryTimer
                finalShoutText = shoutText
                finalCallout = outcome.callout
            }
        }

        phaseElapsedSec = 0f
        _uiState.update {
            it.copy(
                phase = if (isInningsOver) PlayPhase.INNINGS_OVER else PlayPhase.BALL_RESULT_PAUSE,
                runs = newRuns,
                wickets = newWickets,
                ballsBowled = newBalls,
                sixes = newSixes,
                fours = newFours,
                dots = newDots,
                bestScore = displayBest,
                isNewBest = it.isNewBest || isNewBest,
                isSwinging = isSwinging,
                batSwingProgress = batProgress,
                ball = BallRenderState(isVisible = false),
                hitTrajectory = if (preserveHitTarget) {
                    it.hitTrajectory.copy(active = false, progress = 1f)
                } else {
                    HitTrajectoryState(active = false)
                },
                returnThrow = ReturnThrowState(),
                fielders = fielders,
                runningState = runningState,
                crowdCheerTimer = finalCheerTimer,
                commentaryTimer = finalCommentaryTimer,
                crowdShoutText = finalShoutText,
                wicketShakeTimer = shakeTimer,
                lastOutcome = outcome,
                timingFeedback = eval.feedback,
                calloutBanner = finalCallout,
                currentOverPips = updatedOverPips,
                particles = finalParticles,
                partnershipStreak = newStreak
            )
        }
    }

    private fun advanceSkyParticles(
        particles: List<ConfettiParticle>,
        dt: Float
    ): List<ConfettiParticle> {
        if (particles.isEmpty()) return emptyList()
        val drag = (1f - 1.10f * dt).coerceIn(0.85f, 0.99f)
        return particles.mapNotNull { p ->
            val nx = p.x + p.vx * dt
            val ny = p.y + p.vy * dt
            val nvx = p.vx * drag
            val nvy = (p.vy + 0.16f * dt) * drag
            if (ny > 0.36f || ny < -0.04f || nx < -0.05f || nx > 1.05f || (hypot(nvx, nvy) < 0.018f && ny > 0.25f)) {
                null
            } else {
                p.copy(x = nx, y = ny, vx = nvx, vy = nvy)
            }
        }
    }

    private fun createSkyFireworkBursts(
        centers: List<Pair<Float, Float>>,
        particlesPerBurst: Int,
        spread: Float
    ): List<ConfettiParticle> {
        val result = ArrayList<ConfettiParticle>(centers.size * particlesPerBurst)
        centers.forEach { (cx, cy) ->
            repeat(particlesPerBurst) { i ->
                val baseAngle = (i.toFloat() / particlesPerBurst.toFloat()) * Math.PI.toFloat() * 2f
                val angle = baseAngle + (Random.nextFloat() - 0.5f) * 0.28f
                val speed = (0.35f + Random.nextFloat() * 0.65f) * spread
                result.add(
                    ConfettiParticle(
                        id = ++particleIdCounter,
                        x = cx,
                        y = cy,
                        vx = cos(angle) * speed,
                        vy = sin(angle) * speed * 0.55f - 0.04f,
                        colorIndex = Random.nextInt(5),
                        sizeDp = 5f + Random.nextFloat() * 5f
                    )
                )
            }
        }
        return result
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        soundEngine.stopAll()
        commentaryEngine.shutdown()
    }
}
