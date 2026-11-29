package com.example.sync

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure rules of the end-of-day note: when it may be written, whether it was
 * already written or already exists, and what it says. Keeping this free of
 * Android lets the trigger, the content and the idempotency be tested on the
 * JVM with injected dates.
 */
object DailyBalancePolicy {

    const val CUTOFF_HOUR = 20
    const val TITLE_PREFIX = "Balance del día"

    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private val CHECKLIST = Regex("^\\s*[-*+]\\s+\\[ ]\\s+(.+)$")

    /** Minimal shape of a note, so tests do not need Room. */
    data class Entry(
        val title: String,
        val body: String = "",
        val wordCount: Int = 0,
        val mood: String? = null,
        val updatedAt: Long = 0L
    )

    data class Content(val title: String, val body: String)

    fun dayKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun isAfterCutoff(millis: Long): Boolean {
        val hour = Calendar.getInstance().apply { timeInMillis = millis }
            .get(Calendar.HOUR_OF_DAY)
        return hour >= CUTOFF_HOUR
    }

    fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun endOfDay(millis: Long): Long = startOfDay(millis) + DAY_MS - 1

    fun hasBalance(entries: List<Entry>): Boolean =
        entries.any { it.title.startsWith(TITLE_PREFIX) }

    /** A balance may run: evening, not done today, none written by hand today. */
    fun shouldWrite(millis: Long, lastDayKey: String?, entries: List<Entry>): Boolean =
        isAfterCutoff(millis) && lastDayKey != dayKey(millis) && !hasBalance(entries)

    fun checklistItems(entries: List<Entry>, maxItems: Int = 5): List<String> =
        entries
            .flatMap { entry ->
                entry.body.lineSequence()
                    .mapNotNull { line -> CHECKLIST.find(line)?.groupValues?.get(1)?.trim() }
                    .filter { it.isNotBlank() }
                    .toList()
            }
            .distinct()
            .take(maxItems)

    fun build(
        now: Long,
        entries: List<Entry>,
        openReminders: List<String>
    ): Content {
        val words = entries.sumOf { it.wordCount }
        val moods = entries
            .mapNotNull { it.mood?.trim()?.takeIf { mood -> mood.isNotEmpty() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
        val checklist = checklistItems(entries)

        val body = buildString {
            append("Cierre del ")
            append(SimpleDateFormat("EEEE d 'de' MMMM", Locale.getDefault()).format(Date(now)))
            append(".\n\n")

            append("## Hoy en tu diario\n")
            if (entries.isEmpty()) {
                append("- No escribiste notas hoy.\n")
            } else {
                append("- ")
                append(if (entries.size == 1) "1 nota" else "${entries.size} notas")
                if (words > 0) append(" · $words palabras")
                append('\n')
                moods.firstOrNull()?.let { append("- Ánimo predominante: ${it.key}\n") }
                entries.sortedByDescending { it.updatedAt }.take(5).forEach { entry ->
                    append("- ").append(entry.title.ifBlank { "Sin título" }).append('\n')
                }
            }

            if (openReminders.isNotEmpty() || checklist.isNotEmpty()) {
                append("\n## Pendiente para mañana\n")
                openReminders.forEach { append("- ").append(it).append('\n') }
                checklist.forEach { append("- [ ] ").append(it).append('\n') }
            }
        }.trim()

        val title = "$TITLE_PREFIX · " +
            SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(now))
        return Content(title, body)
    }
}

/** Data the balance needs; [DailyBalance] backs it with Room, tests with fakes. */
interface DailyBalanceStore {
    suspend fun entriesOfDay(startMillis: Long, endMillis: Long): List<DailyBalancePolicy.Entry>
    suspend fun openReminders(limit: Int): List<String>
    suspend fun save(title: String, body: String, now: Long): Long?
}

/**
 * One balance attempt for [now]. Returns the day key it covered when it either
 * wrote the note or found one already there, and null when it must not run —
 * the caller persists that key so a later sync the same day is a no-op.
 */
object DailyBalanceRunner {

    data class Outcome(
        val wrote: Boolean,
        val id: Long?,
        val dayKey: String?
    )

    suspend fun execute(
        now: Long,
        lastDayKey: String?,
        store: DailyBalanceStore
    ): Outcome {
        if (!DailyBalancePolicy.isAfterCutoff(now)) return Outcome(false, null, null)
        val key = DailyBalancePolicy.dayKey(now)
        if (lastDayKey == key) return Outcome(false, null, key)

        val entries = store.entriesOfDay(
            DailyBalancePolicy.startOfDay(now),
            DailyBalancePolicy.endOfDay(now)
        )
        if (DailyBalancePolicy.hasBalance(entries)) {
            return Outcome(false, null, key)
        }

        val content = DailyBalancePolicy.build(
            now = now,
            entries = entries,
            openReminders = store.openReminders(5)
        )
        val id = store.save(content.title, content.body, now)
            ?: return Outcome(false, null, null)
        return Outcome(true, id, key)
    }
}
