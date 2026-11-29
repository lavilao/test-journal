package com.example.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.tts.kitten.KittenTtsCatalog
import com.example.tts.kitten.KittenTtsEngine
import com.example.tts.kitten.KittenTtsModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.coroutines.resume

/**
 * The inverse of Whistle: instead of listening to audio and writing text, it
 * turns a note into a real audio file attached to the entry.
 *
 * The language is detected from the note itself ([SpokenLanguageDetector]), so
 * KittenTTS uses the model and voice that match the text instead of whatever
 * language was left selected in Settings. When KittenTTS is not the selected
 * engine, not downloaded for that language, or blocked on this device, the
 * Android system voice synthesizes the same file, so the action never becomes
 * a button that silently does nothing.
 */
object NoteAudioMaker {

    data class Result(
        val file: File?,
        val language: String,
        val durationMs: Long,
        val engine: String,
        val error: String? = null
    )

    suspend fun create(context: Context, rawText: String): Result = withContext(Dispatchers.IO) {
        val text = forSpeech(rawText)
        if (text.isBlank()) {
            return@withContext Result(null, "", 0L, "", "La nota está vacía.")
        }

        val downloaded = SpokenLanguageDetector.SUPPORTED
            .filter { KittenTtsModelStore.isDownloaded(context, it) }
            .toSet()
        val plan = NoteAudioPlanner.plan(
            text = text,
            storedVoice = KittenTtsModelStore.voice(context),
            kittenSelected = KittenTtsModelStore.isKittenSelected(context),
            kittenBlocked = KittenTtsModelStore.isNativeEngineBlocked(context),
            downloadedLanguages = downloaded
        )
        val language = plan.language
        val dir = File(context.filesDir, "audio_recordings").apply { mkdirs() }
        val file = File(dir, "note_${System.currentTimeMillis()}.wav")

        if (plan.engine == NoteAudioPlanner.Engine.KITTEN) {
            val voice = plan.voiceKey
                ?: KittenTtsCatalog.voices(language).first().key
            val duration = try {
                KittenTtsEngine.synthesizeToWav(
                    context = context,
                    text = text,
                    language = language,
                    voiceKey = voice,
                    speed = KittenTtsModelStore.speed(context),
                    output = file
                )
            } catch (_: Throwable) {
                null
            }
            if (duration != null && duration > 0L && file.length() > WavWriter.HEADER_BYTES) {
                return@withContext Result(file, language, duration, "KittenTTS 2")
            }
            file.delete()
        }

        val systemOk = systemSynthesize(context, text, language, file)
        if (systemOk == true && file.length() > WavWriter.HEADER_BYTES) {
            Result(file, language, wavDurationMs(file), "voz del sistema")
        } else {
            file.delete()
            Result(null, language, 0L, "", "No hay una voz disponible para este idioma.")
        }
    }

    // ------------------------------------------------------------------
    // System TextToSpeech fallback
    // ------------------------------------------------------------------

    private suspend fun systemSynthesize(
        context: Context,
        text: String,
        language: String,
        file: File
    ): Boolean = withTimeoutOrNull(45_000L) {
        suspendCancellableCoroutine { continuation ->
            var engineRef: TextToSpeech? = null
            var finished = false

            fun finish(ok: Boolean) {
                if (finished) return
                finished = true
                try {
                    engineRef?.stop()
                    engineRef?.shutdown()
                } catch (_: Throwable) {
                }
                engineRef = null
                if (continuation.isActive) continuation.resume(ok)
            }

            val created = TextToSpeech(context.applicationContext) { status ->
                val engine = engineRef
                if (status != TextToSpeech.SUCCESS || engine == null) {
                    finish(false)
                    return@TextToSpeech
                }
                val locale = localeFor(language)
                val availability = try {
                    engine.setLanguage(locale)
                } catch (_: Throwable) {
                    TextToSpeech.LANG_NOT_SUPPORTED
                }
                if (availability == TextToSpeech.LANG_MISSING_DATA ||
                    availability == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    try {
                        engine.setLanguage(Locale.getDefault())
                    } catch (_: Throwable) {
                    }
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) = finish(true)

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = finish(false)

                    override fun onError(utteranceId: String?, errorCode: Int) = finish(false)
                })
                val utterance = text.take(TextToSpeech.getMaxSpeechInputLength())
                val result = try {
                    engine.synthesizeToFile(utterance, Bundle(), file, "note-audio")
                } catch (_: Throwable) {
                    TextToSpeech.ERROR
                }
                if (result == TextToSpeech.ERROR) finish(false)
            }
            engineRef = created
            continuation.invokeOnCancellation {
                try {
                    created.stop()
                    created.shutdown()
                } catch (_: Throwable) {
                }
            }
        }
    } ?: false

    private fun localeFor(language: String): Locale = when (language) {
        "en" -> Locale.US
        "pt" -> Locale("pt", "BR")
        "es" -> Locale("es", "ES")
        "de" -> Locale.GERMANY
        "fr" -> Locale.FRANCE
        "it" -> Locale.ITALY
        "ru" -> Locale("ru", "RU")
        "hi" -> Locale("hi", "IN")
        else -> Locale.getDefault()
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** Reads the sample rate from a PCM WAV header and derives its duration. */
    private fun wavDurationMs(file: File): Long {
        return try {
            val header = ByteArray(44)
            file.inputStream().use { it.read(header) }
            val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val channels = buffer.getShort(22).toInt().coerceAtLeast(1)
            val sampleRate = buffer.getInt(24).coerceAtLeast(1)
            val bits = buffer.getShort(34).toInt().coerceAtLeast(8)
            val dataBytes = (file.length() - 44L).coerceAtLeast(0L)
            dataBytes * 1000L / (sampleRate.toLong() * channels * (bits / 8).coerceAtLeast(1))
        } catch (_: Throwable) {
            0L
        }
    }

    /** Strips markdown so the voice reads words instead of symbols. */
    private fun forSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), " ")
            .replace(Regex("\\[\\[([^\\]]+)]]"), "$1")
            .replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
            .replace(Regex("^\\s{0,3}#{1,6}\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("^\\s*[-*+]\\s+\\[[ xX]]\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("^\\s*[-*+]\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("^\\s*>\\s?", RegexOption.MULTILINE), "")
            .replace(Regex("\\*\\*|__|~~|`|==|---"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
