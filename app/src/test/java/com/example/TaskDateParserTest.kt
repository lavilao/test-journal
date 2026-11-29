package com.example

import com.example.data.DeskTaskBoard
import com.example.data.TaskBucket
import com.example.data.TaskDateParser
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskDateParserTest {

    /** Friday 27 November 2026, 10:00. */
    private val now = Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.NOVEMBER)
        set(Calendar.DAY_OF_MONTH, 27)
        set(Calendar.HOUR_OF_DAY, 10)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun at(due: Long): String =
        Calendar.getInstance().apply { timeInMillis = due }.let { cal ->
            "%04d-%02d-%02d %02d:%02d".format(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            )
        }

    @Test
    fun `tomorrow uses the default morning hour`() {
        assertEquals("2026-11-28 09:00", at(TaskDateParser.parse("Llamar al dentista mañana", now)!!))
    }

    @Test
    fun `pasado manana jumps two days`() {
        assertEquals("2026-11-29 09:00", at(TaskDateParser.parse("Entregar informe pasado mañana", now)!!))
    }

    @Test
    fun `weekdays resolve to the next occurrence`() {
        // Friday -> Monday, not today.
        assertEquals("2026-11-30 09:00", at(TaskDateParser.parse("Enviar factura el lunes", now)!!))
        assertEquals("2026-12-04 09:00", at(TaskDateParser.parse("Revisar propuesta el viernes", now)!!))
    }

    @Test
    fun `explicit times are respected`() {
        assertEquals("2026-11-28 18:30", at(TaskDateParser.parse("Cena con Marta mañana a las 18:30", now)!!))
        assertEquals("2026-11-27 17:00", at(TaskDateParser.parse("Gimnasio esta tarde", now)!!))
        // A bare time still ahead today stays today; one already past moves to tomorrow.
        assertEquals("2026-11-27 18:30", at(TaskDateParser.parse("Llamar a las 18:30", now)!!))
        assertEquals("2026-11-28 09:30", at(TaskDateParser.parse("Llamar a las 09:30", now)!!))
    }

    @Test
    fun `relative offsets keep the clock`() {
        assertEquals("2026-11-27 13:00", at(TaskDateParser.parse("Repasar en 3 horas", now)!!))
        assertEquals("2026-11-30 09:00", at(TaskDateParser.parse("Pagar en 3 días", now)!!))
    }

    @Test
    fun `calendar dates and numeric dates resolve forward`() {
        assertEquals("2026-12-12 09:00", at(TaskDateParser.parse("Cumpleaños el 12 de diciembre", now)!!))
        assertEquals("2026-12-05 09:00", at(TaskDateParser.parse("Reservar 05/12", now)!!))
    }

    @Test
    fun `text without a date cue stays undated`() {
        assertNull(TaskDateParser.parse("Comprar pilas", now))
        assertNull(TaskDateParser.parse("Terminar el borrador del capítulo dos", now))
    }

    @Test
    fun `checklist tasks get their due date and are grouped`() {
        val notes = listOf(
            DeskTaskBoard.NoteSource(
                entryId = 5,
                title = "Pendientes",
                body = """
                    - [ ] Pagar la luz ayer
                    - [ ] Revisar correo esta tarde
                    - [ ] Llamar al dentista mañana
                    - [ ] Enviar factura el lunes
                    - [ ] Comprar pilas
                """.trimIndent()
            )
        )

        val tasks = DeskTaskBoard.checklistTasks(notes, now = now)
        assertEquals(5, tasks.size)
        assertEquals("2026-11-28 09:00", at(tasks[2].dueMillis!!))

        val groups = DeskTaskBoard.group(tasks, now)
        assertEquals(
            listOf(TaskBucket.OVERDUE, TaskBucket.TODAY, TaskBucket.SOON, TaskBucket.NONE),
            groups.map { it.bucket }
        )
        assertTrue(groups.first().tasks.any { it.text.contains("Pagar la luz") })
        assertEquals("Comprar pilas", groups.last().tasks.single().text)
    }
}
