package com.chinesedictionary.app.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

enum class SpeechLanguage {
    CANTONESE,
    MANDARIN,
}

sealed interface SpeechResult {
    data object Spoken : SpeechResult
    data object NotReady : SpeechResult
    data class LanguageUnavailable(val language: SpeechLanguage) : SpeechResult
}

/**
 * Lifecycle-aware Text-to-Speech helper supporting Cantonese (yue-HK / zh-HK)
 * and Mandarin (zh-CN) with clean shutdown to prevent service leaks.
 */
class TtsManager(context: Context) {

    private var tts: TextToSpeech? = null

    @Volatile
    private var isInitialized = false

    init {
        val appContext = context.applicationContext
        tts = TextToSpeech(appContext) { status ->
            isInitialized = (status == TextToSpeech.SUCCESS)
            if (isInitialized) {
                tts?.setSpeechRate(DEFAULT_SPEECH_RATE)
            }
        }
    }

    fun speak(text: String, language: SpeechLanguage): SpeechResult {
        val engine = tts
        if (!isInitialized || engine == null) return SpeechResult.NotReady
        if (text.isBlank()) return SpeechResult.Spoken

        val locales = when (language) {
            SpeechLanguage.CANTONESE -> listOf(
                Locale.forLanguageTag("yue-HK"),
                Locale.forLanguageTag("zh-HK"),
            )
            SpeechLanguage.MANDARIN -> listOf(
                Locale.SIMPLIFIED_CHINESE,
                Locale.TRADITIONAL_CHINESE,
            )
        }

        val supportedLocale = locales.firstOrNull { locale ->
            val result = engine.setLanguage(locale)
            result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        } ?: return SpeechResult.LanguageUnavailable(language)

        engine.setLanguage(supportedLocale)
        engine.setSpeechRate(DEFAULT_SPEECH_RATE)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dict_${System.currentTimeMillis()}")
        return SpeechResult.Spoken
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }

    companion object {
        private const val DEFAULT_SPEECH_RATE = 0.75f
    }
}
