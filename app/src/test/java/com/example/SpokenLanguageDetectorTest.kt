package com.example

import com.example.tts.SpokenLanguageDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenLanguageDetectorTest {

    @Test
    fun detectsSpanish() {
        assertEquals(
            "es",
            SpokenLanguageDetector.detect(
                "Hoy he escrito una nota sobre la reunión de mañana y tengo que llamar a mi madre."
            )
        )
    }

    @Test
    fun detectsEnglish() {
        assertEquals(
            "en",
            SpokenLanguageDetector.detect(
                "Today I wrote a note about the meeting tomorrow and I need to call my mother."
            )
        )
    }

    @Test
    fun detectsGerman() {
        assertEquals(
            "de",
            SpokenLanguageDetector.detect(
                "Heute habe ich eine Notiz über das Treffen morgen geschrieben und ich muss meine Mutter anrufen."
            )
        )
    }

    @Test
    fun detectsFrench() {
        assertEquals(
            "fr",
            SpokenLanguageDetector.detect(
                "Aujourd'hui j'ai écrit une note sur la réunion de demain et je dois appeler ma mère."
            )
        )
    }

    @Test
    fun detectsPortuguese() {
        assertEquals(
            "pt",
            SpokenLanguageDetector.detect(
                "Hoje escrevi uma nota sobre a reunião de amanhã e não posso esquecer de ligar para a minha mãe."
            )
        )
    }

    @Test
    fun detectsItalian() {
        assertEquals(
            "it",
            SpokenLanguageDetector.detect(
                "Oggi ho scritto una nota sulla riunione di domani e devo chiamare mia madre."
            )
        )
    }

    @Test
    fun detectsRussianByScript() {
        assertEquals(
            "ru",
            SpokenLanguageDetector.detect("Сегодня я написал заметку о встрече завтра.")
        )
    }

    @Test
    fun detectsHindiByScript() {
        assertEquals(
            "hi",
            SpokenLanguageDetector.detect("आज मैंने कल की बैठक के बारे में एक नोट लिखा है।")
        )
    }

    @Test
    fun shortTextFallsBackToSpanish() {
        assertEquals("es", SpokenLanguageDetector.detect("ok"))
        assertEquals("es", SpokenLanguageDetector.detect(""))
    }
}
