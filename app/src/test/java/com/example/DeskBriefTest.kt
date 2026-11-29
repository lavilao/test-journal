package com.example

import com.example.semantic.BriefEntry
import com.example.semantic.DeskBriefEngine
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeskBriefTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 10): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val now = millis(2026, 11, 29, 20)

    @Test
    fun `headline counts what was written yesterday`() {
        val entries = listOf(
            BriefEntry(1, "Reunión con Ana", journalDate = millis(2026, 11, 28), updatedAt = millis(2026, 11, 28)),
            BriefEntry(2, "Compra semanal", journalDate = millis(2026, 11, 28, 21), updatedAt = millis(2026, 11, 28, 21)),
            BriefEntry(3, "Hoy", journalDate = millis(2026, 11, 29), updatedAt = millis(2026, 11, 29))
        )

        val brief = DeskBriefEngine.build(entries, openTasks = 2, now = now)

        assertEquals("Ayer escribiste 2 notas", brief.headline)
        // The most recently updated note of yesterday leads the brief.
        assertTrue(brief.lines.first().text.contains("Compra semanal"))
        assertTrue(brief.lines.first().text.contains("y 1 más"))
        assertTrue(brief.lines.any { it.text.contains("2 tareas abiertas") })
    }

    @Test
    fun `yesterday silence is named without inventing content`() {
        val entries = listOf(
            BriefEntry(1, "Nota antigua", journalDate = millis(2026, 11, 20), updatedAt = millis(2026, 11, 20))
        )

        val brief = DeskBriefEngine.build(entries, openTasks = 0, now = now)

        assertEquals("Ayer no escribiste — hoy puedes retomar", brief.headline)
        assertTrue(brief.lines.any { it.text == "Nada pendiente: buen momento para escribir." })
        assertTrue(brief.lines.any { it.text.contains("Nota antigua") })
    }

    @Test
    fun `an inbox draft surfaces as the unfinished note and can be opened`() {
        val draftDate = millis(2026, 11, 26)
        val entries = listOf(
            BriefEntry(
                entryId = 42,
                title = "Idea para el ensayo",
                body = "Falta el cierre",
                journalDate = draftDate,
                updatedAt = draftDate,
                wordCount = 5,
                status = "Inbox"
            ),
            BriefEntry(
                entryId = 43,
                title = "Nota terminada",
                journalDate = millis(2026, 11, 27),
                updatedAt = millis(2026, 11, 27),
                wordCount = 120,
                status = "Processed"
            )
        )

        val brief = DeskBriefEngine.build(entries, openTasks = 1, now = now)

        val unfinished = brief.lines.firstOrNull { it.text.startsWith("Sigue abierta") }
        assertTrue(unfinished != null)
        assertEquals(42L, unfinished?.entryId)
        assertTrue(unfinished!!.text.contains("Idea para el ensayo"))
        assertTrue(brief.lines.size <= 3)
    }

    @Test
    fun `short old notes count as unfinished when nothing is left in the inbox`() {
        val old = millis(2026, 11, 24)
        val entries = listOf(
            BriefEntry(
                entryId = 7,
                title = "Lista de la compra",
                journalDate = old,
                updatedAt = old,
                wordCount = 12,
                status = "Processed"
            )
        )

        val brief = DeskBriefEngine.build(entries, openTasks = 0, now = now)

        assertTrue(brief.lines.any { it.text.contains("Sigue abierta") && it.entryId == 7L })
    }

    @Test
    fun `empty journal gets a first brief instead of an empty card`() {
        val brief = DeskBriefEngine.build(emptyList(), openTasks = 0, now = now)

        assertEquals("Tu primer brief", brief.headline)
        assertTrue(brief.lines.any { it.text.contains("Escribe una nota") })
    }
}
