package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

data class CommentaryLine(
    val hindiText: String,
    val hinglishText: String,
    val bubbleText: String,
    val pitch: Float = 1.08f,
    val rate: Float = 1.06f
)

/**
 * Comedy cricket commentary engine powered by Android's on-device TextToSpeech,
 * delivering energetic Bollywood-comedy banter (Babu Bhaiya & Raju style) on 4s, 6s, and milestones.
 */
class ComedyCommentaryEngine(context: Context) {

    @Volatile
    var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                stop()
            }
        }

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var useHindiVoice = false
    private var sixIndex = 0
    private var fourIndex = 0
    private var outIndex = 0

    private val sixLines = listOf(
        CommentaryLine(
            hindiText = "अरे बाबू भैया! मैंने बोला था ना ये जीत जाएगा! क्या छक्का मारा रे!",
            hinglishText = "Arre Babu Bhaiya! Maine bola tha na ye jeet jayega! Kya chhakka maara re!",
            bubbleText = "Babu Bhaiya: Maine bola tha na ye jeetega! SIX!",
            pitch = 0.96f,
            rate = 1.12f
        ),
        CommentaryLine(
            hindiText = "उठा ले रे बाबा! बॉल स्टेडियम के बाहर गई रे, मस्त छक्का!",
            hinglishText = "Utha le re baba! Ball stadium ke bahar gayi re, mast chhakka!",
            bubbleText = "Utha le re baba! Stadium ke bahar SIX!!",
            pitch = 0.93f,
            rate = 1.10f
        ),
        CommentaryLine(
            hindiText = "बाबू भैया देखा? ये खिलाड़ी पच्चीस दिन में स्कोर डबल कर देगा! सिक्स!",
            hinglishText = "Babu Bhaiya dekha? Ye khiladi 25 din mein score double kar dega! Six!",
            bubbleText = "25 din mein score double! Raju SIX!!",
            pitch = 0.98f,
            rate = 1.13f
        ),
        CommentaryLine(
            hindiText = "पैसा ही पैसा होगा! राजू ने घुमा के छक्का ठोक दिया रे!",
            hinglishText = "Paisa hi paisa hoga! Raju ne ghumake chhakka thok diya re!",
            bubbleText = "Paisa hi paisa hoga! Kadak SIX!!",
            pitch = 0.95f,
            rate = 1.11f
        ),
        CommentaryLine(
            hindiText = "ऐ राजू, खोपड़ी तोड़ दिया बॉलर का! क्या जबरदस्त छक्का!",
            hinglishText = "Aye Raju, khopdi tod diya bowler ka! Kya jabardast chhakka!",
            bubbleText = "Khopdi tod shot! Jabardast SIX!!",
            pitch = 0.94f,
            rate = 1.10f
        )
    )

    private val fourLines = listOf(
        CommentaryLine(
            hindiText = "बाबू भैया मैंने बोला था ना, ये लड़का पक्का जिताएगा! मस्त चौका!",
            hinglishText = "Babu Bhaiya maine bola tha na, ye ladka pakka jeetayega! Mast chauka!",
            bubbleText = "Babu Bhaiya: Ye pakka jeetayega! FOUR!",
            pitch = 0.96f,
            rate = 1.11f
        ),
        CommentaryLine(
            hindiText = "अरे श्याम देख! गोलमाल नहीं, सीधा बाउंड्री पार चौका मारा रे!",
            hinglishText = "Arre Shyam dekh! Golmaal nahi, seedha boundary paar chauka maara re!",
            bubbleText = "Seedha boundary paar! Mast FOUR!",
            pitch = 0.98f,
            rate = 1.12f
        ),
        CommentaryLine(
            hindiText = "ये राजू की स्टाइल है बाबू भैया! एकदम कड़क चौका!",
            hinglishText = "Ye Raju ki style hai Babu Bhaiya! Ekdum kadak chauka!",
            bubbleText = "Ye Raju ka style hai Babu Bhaiya! FOUR!",
            pitch = 0.94f,
            rate = 1.10f
        ),
        CommentaryLine(
            hindiText = "देवा रे देवा! बॉलर को चकमा देकर क्या चौका निकाला रे!",
            hinglishText = "Deva re deva! Bowler ko chakma dekar kya chauka nikala re!",
            bubbleText = "Deva re deva! Kya chauka nikala!",
            pitch = 0.95f,
            rate = 1.11f
        )
    )

    private val fiftyLine = CommentaryLine(
        hindiText = "अरे बाबू भैया! मैंने बोला था ना पचास मार के मैच जीत जाएगा!",
        hinglishText = "Arre Babu Bhaiya! Maine bola tha na 50 maar ke match jeet jayega!",
        bubbleText = "50! Babu Bhaiya: Maine bola tha na!!",
        pitch = 0.97f,
        rate = 1.11f
    )

    private val centuryLine = CommentaryLine(
        hindiText = "उठा ले रे बाबा! सेंचुरी ठोक दी, अब तो पार्टी होगी बाबू भैया!",
        hinglishText = "Utha le re baba! Century thok di, ab toh party hogi Babu Bhaiya!",
        bubbleText = "100! Utha le re baba, CENTURY!!",
        pitch = 0.98f,
        rate = 1.10f
    )

    private val outBowledLines = listOf(
        CommentaryLine(
            hindiText = "अरे बाबू भैया! ये तो क्लीन बोल्ड हो गया रे! डंडा उड़ गया!",
            hinglishText = "Arre Babu Bhaiya! Ye toh clean bowled ho gaya re! Danda ud gaya!",
            bubbleText = "Babu Bhaiya: Clean bowled ho gaya re!",
            pitch = 0.93f,
            rate = 1.08f
        ),
        CommentaryLine(
            hindiText = "उठा ले रे बाबा! राजू की गिल्लियां बिखर गईं रे!",
            hinglishText = "Utha le re baba! Raju ki gilliyan bikhar gayi re!",
            bubbleText = "Utha le re baba! Stumps ud gaye!",
            pitch = 0.92f,
            rate = 1.07f
        ),
        CommentaryLine(
            hindiText = "अरे देवा रे देवा! अब क्या होगा बाबू भैया, आउट हो गया!",
            hinglishText = "Arre deva re deva! Ab kya hoga Babu Bhaiya, out ho gaya!",
            bubbleText = "Deva re deva! Clean BOWLED out!",
            pitch = 0.95f,
            rate = 1.08f
        )
    )

    private val outCaughtLines = listOf(
        CommentaryLine(
            hindiText = "अरे देवा रे देवा! सीधा फील्डर के हाथ में कैच दे दिया रे!",
            hinglishText = "Arre deva re deva! Seedha fielder ke haath mein catch de diya re!",
            bubbleText = "Arre deva! Seedha haath mein CATCH!",
            pitch = 0.94f,
            rate = 1.09f
        ),
        CommentaryLine(
            hindiText = "बाबू भैया गड़बड़ हो गई! फील्डर ने आसान कैच पकड़ लिया रे!",
            hinglishText = "Babu Bhaiya gadbad ho gayi! Fielder ne aasaan catch pakad liya re!",
            bubbleText = "Gadbad ho gayi! Aasaan CATCH out!",
            pitch = 0.93f,
            rate = 1.07f
        ),
        CommentaryLine(
            hindiText = "अरे राजू ये क्या कर दिया! आउट होकर वापस जा रहा है रे!",
            hinglishText = "Arre Raju ye kya kar diya! Out hokar wapas ja raha hai re!",
            bubbleText = "Babu Bhaiya: Catch out ho gaya re!",
            pitch = 0.95f,
            rate = 1.08f
        )
    )

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    configureBestIndianLocale()
                }
            }
        } catch (_: Throwable) {
            tts = null
            isReady = false
        }
    }

    private fun configureBestIndianLocale() {
        val engine = tts ?: return
        try {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val hiLocale = Locale.forLanguageTag("hi-IN")
            val hiSupport = engine.isLanguageAvailable(hiLocale)
            if (hiSupport >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = hiLocale
                selectMaleVoiceIfAvailable(engine, "hi")
                useHindiVoice = true
                isReady = true
                return
            }

            val enInLocale = Locale.forLanguageTag("en-IN")
            val enInSupport = engine.isLanguageAvailable(enInLocale)
            if (enInSupport >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = enInLocale
                selectMaleVoiceIfAvailable(engine, "en")
                useHindiVoice = false
                isReady = true
                return
            }

            engine.language = Locale.getDefault()
            useHindiVoice = false
            isReady = true
        } catch (_: Throwable) {
            isReady = false
        }
    }

    private fun selectMaleVoiceIfAvailable(engine: TextToSpeech, langPrefix: String) {
        try {
            val voices = engine.voices ?: return
            val candidates = voices.filter { v ->
                v.locale?.language.equals(langPrefix, ignoreCase = true)
            }
            val maleVoice = candidates
                .sortedWith(
                    compareByDescending<Voice> { isLikelyMaleVoice(it.name) }
                        .thenBy { it.isNetworkConnectionRequired }
                        .thenByDescending { it.quality }
                )
                .firstOrNull { isLikelyMaleVoice(it.name) }

            if (maleVoice != null) {
                engine.voice = maleVoice
            }
        } catch (_: Throwable) {
            // Keep default engine voice if listing voices is unsupported
        }
    }

    private fun isLikelyMaleVoice(voiceName: String): Boolean {
        val name = voiceName.lowercase(Locale.ROOT)
        if (name.contains("female") || name.contains("woman")) return false
        return name.contains("male") ||
            name.contains("-hid-") ||
            name.contains("-hie-") ||
            name.contains("-him-") ||
            name.contains("-end-") ||
            name.contains("-ene-")
    }

    fun speakSixCommentary(): String {
        val line = sixLines[sixIndex % sixLines.size]
        sixIndex++
        speakLine(line)
        return line.bubbleText
    }

    fun speakFourCommentary(): String {
        val line = fourLines[fourIndex % fourLines.size]
        fourIndex++
        speakLine(line)
        return line.bubbleText
    }

    fun speakMilestoneCommentary(isCentury: Boolean): String {
        val line = if (isCentury) centuryLine else fiftyLine
        speakLine(line)
        return line.bubbleText
    }

    fun speakOutCommentary(isCaught: Boolean): String {
        val pool = if (isCaught) outCaughtLines else outBowledLines
        val line = pool[outIndex % pool.size]
        outIndex++
        speakLine(line)
        return line.bubbleText
    }

    private fun speakLine(line: CommentaryLine) {
        if (!enabled || !isReady) return
        val engine = tts ?: return
        try {
            engine.setPitch(line.pitch)
            engine.setSpeechRate(line.rate)
            val text = if (useHindiVoice) line.hindiText else line.hinglishText
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            engine.speak(
                text,
                TextToSpeech.QUEUE_FLUSH,
                params,
                "doodle_commentary_${System.nanoTime()}"
            )
        } catch (_: Throwable) {
            // Safe no-op in headless/test environments without TTS service
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
            // Ignore in test environments
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
            isReady = false
        } catch (_: Throwable) {
            // Ignore in test environments
        }
    }
}
