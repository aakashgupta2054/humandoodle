package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class CrowdAudioProfile(
    val intensity: Float,
    val volumeScale: Float,
    val durationScale: Float
)

/**
 * Computes dynamic crowd volume & intensity scaling from match score, wickets taken,
 * batting streak, and the current ball's outcome.
 */
object CrowdDynamicsCalculator {
    fun profileFor(
        totalRuns: Int,
        wicketsTaken: Int,
        streak: Int = 0,
        eventRuns: Int = 0,
        isWicket: Boolean = false,
        isMilestone: Boolean = false
    ): CrowdAudioProfile {
        val runsMomentum = (totalRuns.coerceAtLeast(0) / 120f).coerceIn(0f, 1f) * 0.32f
        val wicketTension = (wicketsTaken.coerceAtLeast(0) / 3f).coerceIn(0f, 1f) * 0.32f
        val streakHeat = (streak.coerceAtLeast(0) / 4f).coerceIn(0f, 1f) * 0.16f

        val eventBoost = when {
            isMilestone -> 0.40f
            isWicket -> 0.26f + (wicketsTaken.coerceAtLeast(1) * 0.06f).coerceAtMost(0.20f)
            eventRuns >= 6 -> 0.34f
            eventRuns == 4 -> 0.24f
            eventRuns in 1..3 -> 0.06f + eventRuns * 0.04f
            else -> 0.0f
        }

        val intensity = (0.14f + runsMomentum + wicketTension + streakHeat + eventBoost)
            .coerceIn(0.14f, 1.0f)
        val volumeScale = (0.38f + intensity * 0.92f).coerceIn(0.38f, 1.30f)
        val durationScale = (0.80f + intensity * 0.58f).coerceIn(0.80f, 1.38f)

        return CrowdAudioProfile(
            intensity = intensity,
            volumeScale = volumeScale,
            durationScale = durationScale
        )
    }
}

/**
 * Procedural sound synthesizer for bat hits, dynamic stadium crowd reactions that scale
 * in volume & intensity with runs scored and wickets taken, footsteps, stump clatters, and whiffs.
 */
class CricketSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    private val activeTracks = CopyOnWriteArrayList<AudioTrack>()

    @Volatile
    var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                stopAll()
            }
        }

    fun stopAll() {
        val snapshot = activeTracks.toList()
        activeTracks.clear()
        snapshot.forEach { track ->
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        }
    }

    fun playBatHit(isBigHit: Boolean) {
        if (!enabled) return
        scope.launch {
            val durationMs = if (isBigHit) 150 else 100
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)
            val baseFreq = if (isBigHit) 230.0 else 185.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * if (isBigHit) 26.0 else 36.0)
                val knock = sin(2.0 * PI * baseFreq * t) * 0.68 +
                    sin(2.0 * PI * (baseFreq * 2.4) * t) * 0.28 +
                    (Random.nextDouble() * 2.0 - 1.0) * 0.35 * exp(-t * 95.0)
                samples[i] = (knock * env * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Loud stadium audience roar + celebratory fanfare shout for a SIX,
     * scaling dynamically with match score, streak, and wickets tension.
     */
    fun playSixCheer(totalRuns: Int = 0, wicketsTaken: Int = 0, streak: Int = 0) {
        if (!enabled) return
        val profile = CrowdDynamicsCalculator.profileFor(
            totalRuns = totalRuns,
            wicketsTaken = wicketsTaken,
            streak = streak,
            eventRuns = 6
        )
        scope.launch {
            val durationMs = (1120 * profile.durationScale).toInt().coerceIn(920, 1620)
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            var lowPassA = 0.0
            var lowPassB = 0.0
            val chord = listOf(523.25, 659.25, 783.99, 1046.50)
            val decayRate = 1.85 - profile.intensity * 0.45

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val attack = (1.0 - exp(-t * (16.0 + profile.intensity * 8.0)))
                val decay = exp(-t * decayRate)
                val roarEnvelope = attack * decay

                val white = Random.nextDouble() * 2.0 - 1.0
                lowPassA = lowPassA * 0.70 + white * 0.30
                lowPassB = lowPassB * 0.90 + lowPassA * 0.10
                val wavePulse = 0.82 + (0.18 + 0.12 * profile.intensity) * sin(2.0 * PI * (8.5 + profile.intensity * 3.0) * t)
                val crowdNoise = (lowPassA - lowPassB * 0.40) * wavePulse

                // Crowd shout formant swell ("WOOOOO / YEAAAH!")
                val shoutFreq = 255.0 + (190.0 + 60.0 * profile.intensity) * (1.0 - exp(-t * 5.0))
                val shoutVoice = (sin(2.0 * PI * shoutFreq * t) * 0.5 +
                    sin(2.0 * PI * shoutFreq * 1.5 * t) * 0.3 +
                    sin(2.0 * PI * shoutFreq * 2.02 * t) * 0.2) * (0.34 + 0.18 * profile.intensity)

                val noteIdx = ((t / 0.12).toInt()).coerceAtMost(chord.size - 1)
                val noteLocalT = t - noteIdx * 0.12
                val fanfare = sin(2.0 * PI * chord[noteIdx] * t) *
                    exp(-noteLocalT * 4.2) * (0.26 + 0.14 * profile.intensity)

                val mix = (crowdNoise * (1.05 + 0.35 * profile.intensity) + shoutVoice + fanfare) * roarEnvelope
                val amp = 22500.0 * profile.volumeScale
                samples[i] = (mix * amp).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Rhythmic boundary applause + audience shout for a FOUR, scaling with match intensity.
     */
    fun playFourClap(totalRuns: Int = 0, wicketsTaken: Int = 0, streak: Int = 0) {
        if (!enabled) return
        val profile = CrowdDynamicsCalculator.profileFor(
            totalRuns = totalRuns,
            wicketsTaken = wicketsTaken,
            streak = streak,
            eventRuns = 4
        )
        scope.launch {
            val durationMs = (860 * profile.durationScale).toInt().coerceIn(720, 1260)
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            var lowPass = 0.0
            val notes = listOf(440.0, 554.37, 659.25)
            val clapHz = 6.8 + profile.intensity * 3.4
            val decayRate = 2.4 - profile.intensity * 0.55

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-t * 22.0)) * exp(-t * decayRate)

                val white = Random.nextDouble() * 2.0 - 1.0
                lowPass = lowPass * 0.72 + white * 0.28
                val clapPulse = 0.60 + (0.45 + 0.25 * profile.intensity) *
                    sin(2.0 * PI * clapHz * t).let { if (it > 0) it else 0.0 }
                val crowdShout = lowPass * clapPulse

                val voiceFreq = 235.0 + (110.0 + 45.0 * profile.intensity) * exp(-t * 4.0)
                val voice = (sin(2.0 * PI * voiceFreq * t) + 0.45 * sin(2.0 * PI * voiceFreq * 1.98 * t)) *
                    (0.20 + 0.14 * profile.intensity)

                val noteIdx = ((t / 0.11).toInt()).coerceAtMost(notes.size - 1)
                val chime = sin(2.0 * PI * notes[noteIdx] * t) * exp(-(t - noteIdx * 0.11) * 5.8) * 0.28

                val mix = (crowdShout * (0.95 + 0.30 * profile.intensity) + voice + chime) * env
                val amp = 20500.0 * profile.volumeScale
                samples[i] = (mix * amp).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Gentle-to-energetic stadium applause for 1, 2, or 3 runs scored between wickets.
     */
    fun playRunCrowdApplause(
        eventRuns: Int,
        totalRuns: Int = 0,
        wicketsTaken: Int = 0,
        streak: Int = 0
    ) {
        if (!enabled || eventRuns <= 0) return
        val profile = CrowdDynamicsCalculator.profileFor(
            totalRuns = totalRuns,
            wicketsTaken = wicketsTaken,
            streak = streak,
            eventRuns = eventRuns
        )
        scope.launch {
            val durationMs = ((420 + eventRuns * 105) * profile.durationScale).toInt().coerceIn(380, 950)
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            var lowPass = 0.0
            val clapHz = 5.5 + eventRuns * 1.2 + profile.intensity * 2.2
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-t * 16.0)) * exp(-t * (2.8 - profile.intensity * 0.6))
                val white = Random.nextDouble() * 2.0 - 1.0
                lowPass = lowPass * 0.76 + white * 0.24
                val clapPulse = 0.55 + 0.45 * sin(2.0 * PI * clapHz * t).let { if (it > 0) it else 0.0 }
                val amp = (9500.0 + eventRuns * 1800.0) * profile.volumeScale
                samples[i] = (lowPass * clapPulse * env * amp).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Dramatic stadium crowd reaction on a wicket (collective gasp + surging crowd roar/applause)
     * that intensifies as more wickets fall and reaches peak intensity on the final wicket.
     */
    fun playWicketCrowdReaction(
        wicketsTaken: Int,
        totalRuns: Int = 0,
        isAllOut: Boolean = false
    ) {
        if (!enabled) return
        val profile = CrowdDynamicsCalculator.profileFor(
            totalRuns = totalRuns,
            wicketsTaken = wicketsTaken,
            isWicket = true,
            isMilestone = isAllOut
        )
        scope.launch {
            val durationMs = (950 * profile.durationScale).toInt().coerceIn(800, 1450)
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            var lowPass = 0.0
            var lowPassSlow = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-t * 20.0)) * exp(-t * (2.1 - profile.intensity * 0.45))

                // Collective crowd "OHHH!" downward pitch gasp
                val gaspFreq = 390.0 - 210.0 * (1.0 - exp(-t * 4.2))
                val gasp = (sin(2.0 * PI * gaspFreq * t) * 0.55 +
                    sin(2.0 * PI * gaspFreq * 1.48 * t) * 0.25) * exp(-t * 2.8)

                // Stadium crowd murmur/roar swell after impact
                val white = Random.nextDouble() * 2.0 - 1.0
                lowPass = lowPass * 0.72 + white * 0.28
                lowPassSlow = lowPassSlow * 0.91 + lowPass * 0.09
                val roarSwell = (lowPass - lowPassSlow * 0.35) *
                    (0.75 + 0.35 * profile.intensity) *
                    (0.85 + 0.15 * sin(2.0 * PI * 7.5 * t))

                val mix = (roarSwell + gasp * (0.35 + 0.20 * profile.intensity)) * env
                val amp = 20500.0 * profile.volumeScale
                samples[i] = (mix * amp).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Massive standing-ovation stadium roar for 50 / 100+ run milestones.
     */
    fun playMilestoneOvation(isCentury: Boolean, totalRuns: Int, wicketsTaken: Int) {
        if (!enabled) return
        val profile = CrowdDynamicsCalculator.profileFor(
            totalRuns = totalRuns,
            wicketsTaken = wicketsTaken,
            isMilestone = true
        )
        scope.launch {
            val baseMs = if (isCentury) 1450 else 1150
            val durationMs = (baseMs * profile.durationScale).toInt().coerceIn(1100, 1800)
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            var lpA = 0.0
            var lpB = 0.0
            val chord = listOf(523.25, 659.25, 783.99, 1046.50, 1318.51)

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-t * 14.0)) * exp(-t * if (isCentury) 1.25 else 1.55)

                val white = Random.nextDouble() * 2.0 - 1.0
                lpA = lpA * 0.68 + white * 0.32
                lpB = lpB * 0.90 + lpA * 0.10
                val applausePulse = 0.78 + 0.28 * sin(2.0 * PI * 9.5 * t)
                val crowdRoar = (lpA - lpB * 0.35) * applausePulse

                val noteIdx = ((t / 0.14).toInt()).coerceAtMost(chord.size - 1)
                val noteT = t - noteIdx * 0.14
                val brass = sin(2.0 * PI * chord[noteIdx] * t) * exp(-noteT * 3.2) * 0.30

                val mix = (crowdRoar * 1.28 + brass) * env
                val amp = 25000.0 * profile.volumeScale
                samples[i] = (mix * amp).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Subtle background crowd anticipation claps/buzz as the bowler runs up,
     * scaling gently as match score or wickets rise.
     */
    fun playCrowdAnticipation(totalRuns: Int, wicketsTaken: Int) {
        if (!enabled || (totalRuns < 10 && wicketsTaken < 1)) return
        val profile = CrowdDynamicsCalculator.profileFor(
            totalRuns = totalRuns,
            wicketsTaken = wicketsTaken
        )
        scope.launch {
            val durationMs = 460
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)
            var lp = 0.0
            val clapHz = 4.5 + profile.intensity * 3.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = sin(PI * i / count)
                val white = Random.nextDouble() * 2.0 - 1.0
                lp = lp * 0.80 + white * 0.20
                val rhythmic = 0.65 + 0.35 * sin(2.0 * PI * clapHz * t).let { if (it > 0) it else 0.0 }
                val amp = 6200.0 * profile.volumeScale
                samples[i] = (lp * rhythmic * env * amp).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Rhythmic sprinting footsteps + quick crease callout chirp for 1, 2, or 3 runs between wickets.
     */
    fun playRunFootsteps(runs: Int) {
        if (!enabled || runs <= 0) return
        scope.launch {
            val stepCount = (runs * 3).coerceIn(3, 9)
            val stepIntervalMs = 115
            val durationMs = stepCount * stepIntervalMs + 90
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            for (step in 0 until stepCount) {
                val startSample = (step * stepIntervalMs * sampleRate) / 1000
                val stepLen = (65 * sampleRate) / 1000
                for (j in 0 until stepLen) {
                    val idx = startSample + j
                    if (idx >= count) break
                    val lt = j.toDouble() / sampleRate
                    val env = exp(-lt * 52.0) * (1.0 - exp(-lt * 400.0))
                    val thud = sin(2.0 * PI * (115.0 + (step % 2) * 18.0) * lt) * 0.65 +
                        (Random.nextDouble() * 2.0 - 1.0) * 0.45 * exp(-lt * 80.0)
                    val valInt = samples[idx] + (thud * env * 18500.0).toInt()
                    samples[idx] = valInt.coerceIn(-32767, 32767).toShort()
                }
            }

            val chirpSamples = (95 * sampleRate) / 1000
            for (i in 0 until chirpSamples.coerceAtMost(count)) {
                val t = i.toDouble() / sampleRate
                val env = sin(PI * i / chirpSamples)
                val freq = 620.0 + 260.0 * (i.toDouble() / chirpSamples)
                val chirp = sin(2.0 * PI * freq * t) * 0.25 * env
                samples[i] = (samples[i] + (chirp * 14000.0).toInt()).coerceIn(-32767, 32767).toShort()
            }

            playPcm(samples)
        }
    }

    fun playWicketClatter() {
        if (!enabled) return
        scope.launch {
            val durationMs = 280
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 10.5)
                val freq = 350.0 - 215.0 * (i.toDouble() / count)
                val rattle = sin(2.0 * PI * freq * t) * 0.52 +
                    sin(2.0 * PI * (freq * 1.47) * t) * 0.32 +
                    (Random.nextDouble() * 2.0 - 1.0) * 0.45 * exp(-t * 16.0)
                samples[i] = (rattle * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    fun playWhiff() {
        if (!enabled) return
        scope.launch {
            val durationMs = 85
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = sin(PI * i / count)
                val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.25
                samples[i] = (noise * env * 9000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    private fun playPcm(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val bufferSize = samples.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            activeTracks.add(track)
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / sampleRate) + 40L
            Thread.sleep(sleepMs)
        } catch (_: Throwable) {
            // Safe no-op in headless/test environments without audio hardware
        } finally {
            if (track != null) {
                activeTracks.remove(track)
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
            }
        }
    }
}
