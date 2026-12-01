package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural sound synthesizer for bat hits, loud stadium crowd roars/shouts on 4s & 6s,
 * running footsteps between wickets, stump clatters, and air whiffs.
 */
class CricketSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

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
     * Loud stadium audience roar + celebratory fanfare shout for a MAXIMUM 6!
     */
    fun playSixCheer() {
        if (!enabled) return
        scope.launch {
            val durationMs = 1150
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            var lowPassA = 0.0
            var lowPassB = 0.0
            val chord = listOf(523.25, 659.25, 783.99, 1046.50)

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val attack = (1.0 - exp(-t * 18.0))
                val decay = exp(-t * 1.65)
                val roarEnvelope = attack * decay

                // Warm smoothed crowd noise roar + pulsing stadium wave
                val white = Random.nextDouble() * 2.0 - 1.0
                lowPassA = lowPassA * 0.72 + white * 0.28
                lowPassB = lowPassB * 0.90 + lowPassA * 0.10
                val crowdNoise = (lowPassA - lowPassB * 0.45) * (0.85 + 0.15 * sin(2.0 * PI * 9.0 * t))

                // Crowd shout formant swell ("WOOOOO / YEAAAH!")
                val shoutFreq = 260.0 + 210.0 * (1.0 - exp(-t * 5.0))
                val shoutVoice = (sin(2.0 * PI * shoutFreq * t) * 0.5 +
                    sin(2.0 * PI * shoutFreq * 1.5 * t) * 0.3 +
                    sin(2.0 * PI * shoutFreq * 2.02 * t) * 0.2) * 0.42

                // Energetic rising stadium fanfare notes
                val noteIdx = ((t / 0.12).toInt()).coerceAtMost(chord.size - 1)
                val noteLocalT = t - noteIdx * 0.12
                val fanfare = sin(2.0 * PI * chord[noteIdx] * t) *
                    exp(-noteLocalT * 4.5) * 0.34

                val mix = (crowdNoise * 1.15 + shoutVoice + fanfare) * roarEnvelope
                samples[i] = (mix * 25000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Loud audience shout + rhythmic boundary applause for a FOUR!
     */
    fun playFourClap() {
        if (!enabled) return
        scope.launch {
            val durationMs = 880
            val count = sampleRate * durationMs / 1000
            val samples = ShortArray(count)

            var lowPass = 0.0
            val notes = listOf(440.0, 554.37, 659.25)

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-t * 22.0)) * exp(-t * 2.2)

                // Crowd roar + rapid clap bursts every ~140ms
                val white = Random.nextDouble() * 2.0 - 1.0
                lowPass = lowPass * 0.74 + white * 0.26
                val clapPulse = 0.65 + 0.55 * sin(2.0 * PI * 7.2 * t).let { if (it > 0) it else 0.0 }
                val crowdShout = lowPass * clapPulse

                // Audience "HEY / FOUR!" vocal swell
                val voiceFreq = 240.0 + 130.0 * exp(-t * 4.0)
                val voice = (sin(2.0 * PI * voiceFreq * t) + 0.45 * sin(2.0 * PI * voiceFreq * 1.98 * t)) * 0.26

                val noteIdx = ((t / 0.11).toInt()).coerceAtMost(notes.size - 1)
                val chime = sin(2.0 * PI * notes[noteIdx] * t) * exp(-(t - noteIdx * 0.11) * 6.0) * 0.30

                val mix = (crowdShout * 1.05 + voice + chime) * env
                samples[i] = (mix * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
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

            // Add a crisp rising "RUN!" whistle/call chirp at the start of the dash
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
        try {
            val bufferSize = samples.size * 2
            val track = AudioTrack.Builder()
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

            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / sampleRate) + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safe no-op in headless/test environments without audio hardware
        }
    }
}
