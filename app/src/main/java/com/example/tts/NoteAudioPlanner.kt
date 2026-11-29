package com.example.tts

import com.example.tts.kitten.KittenTtsCatalog

/**
 * Decides HOW a note becomes audio, without touching the device.
 *
 * The detected language picks the KittenTTS model, and a voice can only come
 * from its own language (KittenML's rule). If Kitten is not the chosen engine,
 * is blocked on this device, or the detected language was never downloaded,
 * the plan falls back to the system voice — never to a silent button.
 */
object NoteAudioPlanner {

    enum class Engine { KITTEN, SYSTEM }

    data class Plan(
        val engine: Engine,
        val language: String,
        val voiceKey: String?
    )

    val DEFAULT_LANGUAGE = "es"

    /** The language of [text], coerced to one the app has voices for. */
    fun detectLanguage(text: String): String =
        SpokenLanguageDetector.detect(text).takeIf { it in SpokenLanguageDetector.SUPPORTED }
            ?: DEFAULT_LANGUAGE

    fun plan(
        text: String,
        storedVoice: String?,
        kittenSelected: Boolean,
        kittenBlocked: Boolean,
        downloadedLanguages: Set<String>
    ): Plan {
        val language = detectLanguage(text)
        val canUseKitten = kittenSelected &&
            !kittenBlocked &&
            language in downloadedLanguages
        if (!canUseKitten) {
            return Plan(Engine.SYSTEM, language, null)
        }

        val voice = storedVoice
            ?.takeIf { KittenTtsCatalog.languageOfVoice(it) == language }
            ?: KittenTtsCatalog.voices(language).first().key
        return Plan(Engine.KITTEN, language, voice)
    }
}
