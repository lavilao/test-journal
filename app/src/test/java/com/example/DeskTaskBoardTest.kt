package com.example

import com.example.data.DeskTaskBoard
import com.example.data.DeskTaskCompletion
import com.example.data.DeskTaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DeskTaskBoardTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `checklist parsing keeps the real line indexes and skips done items`() {
        val notes = listOf(
            DeskTaskBoard.NoteSource(
                entryId = 7L,
                title = "Viaje",
                body = "Intro\n- [ ] Comprar billetes\n  - [x] Reservar hotel\n* [ ] Hacer maleta"
            )
        )

        val tasks = DeskTaskBoard.checklistTasks(notes)

        assertEquals(2, tasks.size)
        assertEquals("Comprar billetes", tasks[0].text)
        assertEquals(1, tasks[0].lineIndex)
        assertEquals("Hacer maleta", tasks[1].text)
        assertEquals(3, tasks[1].lineIndex)
        assertEquals(7L, tasks[0].entryId)
        assertEquals("Viaje", tasks[0].sourceTitle)
        assertNull(tasks[0].reminderId)
    }

    @Test
    fun `checklist parsing is bounded`() {
        val notes = listOf(
            DeskTaskBoard.NoteSource(
                entryId = 1L,
                title = "Nota",
                body = "- [ ] Uno\n- [ ] Dos\n- [ ] Tres\n- [ ] Cuatro"
            )
        )

        assertEquals(2, DeskTaskBoard.checklistTasks(notes, maxItems = 2).size)
    }

    @Test
    fun `merge shows needle reminders first with their due time`() {
        val due = at(2026, 11, 29, 18, 0)
        val merged = DeskTaskBoard.merge(
            reminders = listOf(
                DeskTaskBoard.ReminderSource(3L, "Llamar al dentista", "Tarea", due)
            ),
            checklists = listOf(
                DeskTaskItem(1L, 0, "Comprar pan", "Compra")
            )
        )

        assertEquals(2, merged.size)
        assertEquals(3L, merged[0].reminderId)
        assertEquals("Llamar al dentista", merged[0].text)
        assertEquals(due, merged[0].dueMillis)
        assertEquals("Comprar pan", merged[1].text)
        assertNull(merged[1].reminderId)
    }

    @Test
    fun `a checklist line that repeats a reminder is dropped`() {
        val merged = DeskTaskBoard.merge(
            reminders = listOf(
                DeskTaskBoard.ReminderSource(
                    3L, "Llamar al dentista", "Tarea", at(2026, 11, 29, 18, 0)
                )
            ),
            checklists = listOf(
                DeskTaskItem(1L, 0, "llamar al DENTISTA.", "Nota"),
                DeskTaskItem(1L, 1, "Comprar pan", "Nota")
            )
        )

        assertEquals(2, merged.size)
        assertEquals(3L, merged[0].reminderId)
        assertEquals("Comprar pan", merged[1].text)
    }

    @Test
    fun `the same checklist task in two notes appears once`() {
        val merged = DeskTaskBoard.merge(
            reminders = emptyList(),
            checklists = listOf(
                DeskTaskItem(1L, 0, "Comprar pan", "Nota A"),
                DeskTaskItem(2L, 4, "comprar pan", "Nota B")
            )
        )

        assertEquals(1, merged.size)
        assertEquals(1L, merged[0].entryId)
    }

    @Test
    fun `completion routes to the reminder or to the checklist line`() {
        val reminderTask = DeskTaskItem(
            entryId = 0L, lineIndex = -1, text = "Pagar la luz",
            sourceTitle = "Tarea", reminderId = 9L, dueMillis = 0L
        )
        val checklistTask = DeskTaskItem(5L, 2, "Comprar pan", "Nota")

        assertEquals(
            DeskTaskCompletion.Reminder(9L),
            DeskTaskBoard.completionFor(reminderTask)
        )
        assertEquals(
            DeskTaskCompletion.Checklist(5L, 2),
            DeskTaskBoard.completionFor(checklistTask)
        )
    }

    @Test
    fun `due labels distinguish overdue, today and another day`() {
        val now = at(2026, 11, 29, 18, 0)

        assertEquals(
            "vencida · 10:00",
            DeskTaskBoard.dueLabel(at(2026, 11, 29, 10, 0), now)
        )
        assertEquals(
            "hoy · 18:00",
            DeskTaskBoard.dueLabel(at(2026, 11, 29, 18, 0), now)
        )
        val tomorrow = DeskTaskBoard.dueLabel(at(2026, 11, 30, 9, 30), now)
        assertTrue(tomorrow.endsWith("09:30"))
        assertTrue(!tomorrow.startsWith("hoy"))
        assertTrue(tomorrow.contains("30"))
    }
}
