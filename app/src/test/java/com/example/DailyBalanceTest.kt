package com.example

import com.example.sync.DailyBalancePolicy
import com.example.sync.DailyBalanceRunner
import com.example.sync.DailyBalanceStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DailyBalanceTest {

    private class FakeStore(
        private val entries: List<DailyBalancePolicy.Entry> = emptyList(),
        private val reminders: List<String> = emptyList()
    ) : DailyBalanceStore {

        data class Saved(val title: String, val body: String, val now: Long)

        val saved = mutableListOf<Saved>()

        override suspend fun entriesOfDay(
            startMillis: Long,
            endMillis: Long
        ): List<DailyBalancePolicy.Entry> = entries

        override suspend fun openReminders(limit: Int): List<String> =
            reminders.take(limit)

        override suspend fun save(title: String, body: String, now: Long): Long? {
            saved.add(Saved(title, body, now))
            return 42L
        }
    }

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

    private fun notes(now: Long) = listOf(
        DailyBalancePolicy.Entry(
            title = "Reunión de equipo",
            body = "Acuerdos del día.\n- [ ] Llamar al dentista\n- [x] Enviar informe",
            wordCount = 60,
            mood = "Calma",
            updatedAt = now - 1_000
        ),
        DailyBalancePolicy.Entry(
            title = "Cena con Ana",
            body = "Hablamos del viaje.",
            wordCount = 60,
            mood = "Calma",
            updatedAt = now - 2_000
        )
    )

    @Test
    fun `does nothing before twenty`() = runBlocking {
        val now = at(2026, 11, 29, 19, 59)
        val store = FakeStore(entries = notes(now), reminders = listOf("Pagar la luz"))

        val outcome = DailyBalanceRunner.execute(now, lastDayKey = null, store = store)

        assertFalse(outcome.wrote)
        assertNull(outcome.dayKey)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun `writes once after twenty with the real day content`() = runBlocking {
        val now = at(2026, 11, 29, 20, 5)
        val store = FakeStore(entries = notes(now), reminders = listOf("Pagar la luz"))

        val outcome = DailyBalanceRunner.execute(now, lastDayKey = null, store = store)

        assertTrue(outcome.wrote)
        assertEquals(42L, outcome.id ?: -1L)
        assertEquals(DailyBalancePolicy.dayKey(now), outcome.dayKey)
        assertEquals("exactly one note", 1, store.saved.size)

        val saved = store.saved.first()
        assertTrue(saved.title.startsWith("Balance del día"))
        assertEquals(now, saved.now)
        assertTrue(saved.body.contains("- 2 notas · 120 palabras"))
        assertTrue(saved.body.contains("- Ánimo predominante: Calma"))
        assertTrue(saved.body.contains("- Reunión de equipo"))
        assertTrue(saved.body.contains("- Cena con Ana"))
        assertTrue(saved.body.contains("## Pendiente para mañana"))
        assertTrue(saved.body.contains("- Pagar la luz"))
        assertTrue(saved.body.contains("- [ ] Llamar al dentista"))
        assertFalse(saved.body.contains("Enviar informe"))
    }

    @Test
    fun `a second sync on the same day writes nothing`() = runBlocking {
        val now = at(2026, 11, 29, 20, 5)
        val store = FakeStore(entries = notes(now), reminders = listOf("Pagar la luz"))

        val first = DailyBalanceRunner.execute(now, lastDayKey = null, store = store)
        val second = DailyBalanceRunner.execute(
            now = at(2026, 11, 29, 23, 55),
            lastDayKey = first.dayKey,
            store = store
        )

        assertTrue(first.wrote)
        assertFalse(second.wrote)
        assertEquals(first.dayKey, second.dayKey)
        assertEquals(1, store.saved.size)
    }

    @Test
    fun `does not duplicate a balance already written that day`() = runBlocking {
        val now = at(2026, 11, 29, 21, 30)
        val existing = DailyBalancePolicy.Entry(
            title = "Balance del día · 29 nov",
            body = "Cierre escrito a mano.",
            wordCount = 20,
            mood = null,
            updatedAt = now - 500
        )
        val store = FakeStore(entries = listOf(existing))

        val outcome = DailyBalanceRunner.execute(now, lastDayKey = null, store = store)

        assertFalse(outcome.wrote)
        assertTrue(store.saved.isEmpty())
        assertEquals(DailyBalancePolicy.dayKey(now), outcome.dayKey)
    }

    @Test
    fun `an empty day still gets an honest note without a pending section`() = runBlocking {
        val now = at(2026, 11, 29, 20, 0)
        val store = FakeStore()

        val outcome = DailyBalanceRunner.execute(now, lastDayKey = null, store = store)

        assertTrue(outcome.wrote)
        val body = store.saved.single().body
        assertTrue(body.contains("- No escribiste notas hoy."))
        assertFalse(body.contains("## Pendiente para mañana"))
    }

    @Test
    fun `the next day writes a new balance`() = runBlocking {
        val yesterday = at(2026, 11, 28, 21, 0)
        val today = at(2026, 11, 29, 20, 30)
        val store = FakeStore(entries = notes(today))

        val outcome = DailyBalanceRunner.execute(
            now = today,
            lastDayKey = DailyBalancePolicy.dayKey(yesterday),
            store = store
        )

        assertTrue(outcome.wrote)
        assertEquals(1, store.saved.size)
        assertEquals(DailyBalancePolicy.dayKey(today), outcome.dayKey)
    }

    @Test
    fun `checklist extraction is unique, ordered and bounded`() {
        val entries = listOf(
            DailyBalancePolicy.Entry(
                title = "A",
                body = "- [ ] Uno\n- [ ] Dos\n- [x] Hecho\n- [ ] Uno",
                wordCount = 1
            ),
            DailyBalancePolicy.Entry(
                title = "B",
                body = "* [ ] Tres\n- [ ] Cuatro",
                wordCount = 1
            )
        )

        assertEquals(
            listOf("Uno", "Dos", "Tres", "Cuatro"),
            DailyBalancePolicy.checklistItems(entries)
        )
        assertEquals(
            listOf("Uno", "Dos"),
            DailyBalancePolicy.checklistItems(entries, maxItems = 2)
        )
    }
}
