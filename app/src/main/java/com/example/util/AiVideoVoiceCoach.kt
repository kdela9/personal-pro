package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Lightweight pt-BR Voice Coach powered by native Android TextToSpeech.
 * Speaks concise biomechanical & breathing cues synchronized with AI exercise video phases.
 */
class AiVideoVoiceCoach(context: Context) {

    @Volatile
    private var isReady: Boolean = false
    private var tts: TextToSpeech? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val brLocale = Locale("pt", "BR")
                    val langResult = engine.setLanguage(brLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }
                    engine.setSpeechRate(1.06f)
                    engine.setPitch(0.98f)
                    isReady = true
                }
            }
        }
    }

    fun speakCue(text: String) {
        if (!isReady || text.isBlank()) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ai_video_cue_${System.currentTimeMillis()}")
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun release() {
        isReady = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
