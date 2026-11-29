package com.example

import com.example.tts.NoteAudioPlanner
import com.example.tts.SpokenLanguageDetector
import com.example.tts.kitten.KittenTtsCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteAudioPlannerTest {

    private val allLanguages = SpokenLanguageDetector.SUPPORTED.toSet()

    private val samples = mapOf(
        "es" to "Hoy he escrito una nota sobre la reunión de mañana y tengo que llamar a mi madre.",
        "en" to "Today I wrote a note about the meeting tomorrow and I need to call my mother.",
        "de" to "Heute habe ich eine Notiz über das Treffen morgen geschrieben und ich muss meine Mutter anrufen.",
        "fr" to "Aujourd'hui j'ai écrit une note sur la réunion de demain et je dois appeler ma mère.",
        "it" to "Oggi ho scritto una nota sulla riunione di domani e devo chiamare mia madre.",
        "pt" to "Hoje escrevi uma nota sobre a reunião de amanhã e não posso esquecer de ligar para a minha mãe.",
        "ru" to "Сегодня я написал заметку о встрече завтра.",
        "hi" to "आज मैंने कल की बैठक के बारे में एक नोट लिखा है।"
    )

    @Test
    fun `every detected language gets its own kitten model and a matching voice`() {
        assertEquals(allLanguages, samples.keys)

        samples.forEach { (expectedLanguage, text) ->
            val plan = NoteAudioPlanner.plan(
                text = text,
                storedVoice = "sofia",
                kittenSelected = true,
                kittenBlocked = false,
                downloadedLanguages = allLanguages
            )

            assertEquals(expectedLanguage, plan.language)
            assertEquals(NoteAudioPlanner.Engine.KITTEN, plan.engine)
            val voice = plan.voiceKey
            assertEquals(
                "voice of $expectedLanguage must belong to that language",
                expectedLanguage,
                KittenTtsCatalog.languageOfVoice(voice!!)
            )
        }
    }

    @Test
    fun `keeps the selected voice when it belongs to the detected language`() {
        val plan = NoteAudioPlanner.plan(
            text = samples.getValue("es"),
            storedVoice = "pablo",
            kittenSelected = true,
            kittenBlocked = false,
            downloadedLanguages = allLanguages
        )

        assertEquals(NoteAudioPlanner.Engine.KITTEN, plan.engine)
        assertEquals("es", plan.language)
        assertEquals("pablo", plan.voiceKey)
    }

    @Test
    fun `switches voice when the stored voice belongs to another language`() {
        val plan = NoteAudioPlanner.plan(
            text = samples.getValue("en"),
            storedVoice = "sofia",
            kittenSelected = true,
            kittenBlocked = false,
            downloadedLanguages = allLanguages
        )

        assertEquals("en", plan.language)
        assertEquals("eleanor", plan.voiceKey)
        assertEquals("en", KittenTtsCatalog.languageOfVoice(plan.voiceKey!!))
    }

    @Test
    fun `falls back to the system voice when kitten is not selected`() {
        val plan = NoteAudioPlanner.plan(
            text = samples.getValue("es"),
            storedVoice = "sofia",
            kittenSelected = false,
            kittenBlocked = false,
            downloadedLanguages = allLanguages
        )

        assertEquals(NoteAudioPlanner.Engine.SYSTEM, plan.engine)
        assertEquals("es", plan.language)
        assertNull(plan.voiceKey)
    }

    @Test
    fun `falls back to the system voice when the native engine is blocked`() {
        val plan = NoteAudioPlanner.plan(
            text = samples.getValue("de"),
            storedVoice = "anna",
            kittenSelected = true,
            kittenBlocked = true,
            downloadedLanguages = allLanguages
        )

        assertEquals(NoteAudioPlanner.Engine.SYSTEM, plan.engine)
        assertEquals("de", plan.language)
        assertNull(plan.voiceKey)
    }

    @Test
    fun `falls back to the system voice when the detected model is missing`() {
        val plan = NoteAudioPlanner.plan(
            text = samples.getValue("ru"),
            storedVoice = "olga",
            kittenSelected = true,
            kittenBlocked = false,
            downloadedLanguages = setOf("en", "es")
        )

        assertEquals(NoteAudioPlanner.Engine.SYSTEM, plan.engine)
        assertEquals("ru", plan.language)
        assertNull(plan.voiceKey)
    }
}
