package com.example.sync

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.model.JournalEntry
import com.example.repository.JournalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * The daily balance note, written by the app instead of by a routine that had
 * to be created by hand and only fired if the app happened to be awake at
 * 21:30.
 *
 * It runs from the background sync after [CUTOFF_HOUR]: once per day it writes
 * a real note with what was written, the dominant mood and what is still open
 * (reminders and unchecked checklist lines), so the "Balance del día" exists
 * even when no routine was configured. A SharedPreferences day key keeps it
 * idempotent, so the 5-minute tick can never create duplicates.
 */
object DailyBalance {

    private const val PREFS = "daily_balance_prefs"
    private const val KEY_LAST_DAY = "last_balance_day"

    /** Only close the day from this hour onwards. */
    private const val CUTOFF_HOUR = 20

    private const val DAY_MS = 24 * 60 * 60 * 1000L

    private val CHECKLIST = Regex("^\\s*[-*+]\\s+\\[ ]\\s+(.+)$")

    suspend fun maybeWrite(
        context: Context,
        now: Long = System.currentTimeMillis()
    ): Long? = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        if (cal.get(Calendar.HOUR_OF_DAY) < CUTOFF_HOUR) return@withContext null

        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = dayKey(now)
        if (prefs.getString(KEY_LAST_DAY, null) == today) return@withContext null

        val database = AppDatabase.getInstance(app)
        val dao = database.journalDao()

        val start = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + DAY_MS - 1

        val todays = runCatching {
            dao.getEntriesInRange(start, end).filter { !it.isArchived }
        }.getOrDefault(emptyList())

        // A hand-made closing note (the old routine chip) already closes the
        // day: never add a second balance on top of it.
        if (todays.any { it.title.startsWith("Balance del día") }) {
            prefs.edit().putString(KEY_LAST_DAY, today).apply()
            return@withContext null
        }

        val openReminders = runCatching {
            database.localReminderDao().getActiveRemindersSnapshot(5)
        }.getOrDefault(emptyList())

        val checklist = todays
            .flatMap { entry ->
                entry.body.lineSequence()
                    .mapNotNull { line -> CHECKLIST.find(line)?.groupValues?.get(1)?.trim() }
                    .filter { it.isNotBlank() }
                    .toList()
            }
            .distinct()
            .take(5)

        val words = todays.sumOf { it.wordCount }
        val moods = todays.mapNotNull { it.mood?.trim()?.takeIf { mood -> mood.isNotEmpty() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }

        val body = buildString {
            append("Cierre del ")
            append(SimpleDateFormat("EEEE d 'de' MMMM", Locale.getDefault()).format(Date(now)))
            append(".\n\n")

            append("## Hoy en tu diario\n")
            if (todays.isEmpty()) {
                append("- No escribiste notas hoy.\n")
            } else {
                append("- ")
                append(if (todays.size == 1) "1 nota" else "${todays.size} notas")
                if (words > 0) append(" · $words palabras")
                append('\n')
                moods.firstOrNull()?.let { append("- Ánimo predominante: ${it.key}\n") }
                todays.sortedByDescending { it.updatedAt }.take(5).forEach { entry ->
                    append("- ").append(entry.title.ifBlank { "Sin título" }).append('\n')
                }
            }

            if (openReminders.isNotEmpty() || checklist.isNotEmpty()) {
                append("\n## Pendiente para mañana\n")
                openReminders.forEach { reminder ->
                    append("- ").append(reminder.title).append('\n')
                }
                checklist.forEach { item ->
                    append("- [ ] ").append(item).append('\n')
                }
            }
        }.trim()

        val title = "Balance del día · " +
            SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(now))

        val id = runCatching {
            JournalRepository(app).saveEntry(
                JournalEntry(
                    title = title,
                    body = body,
                    journalDate = now,
                    iconEmoji = "🌙",
                    status = "Daily"
                ),
                manualTags = listOf("balance")
            )
        }.getOrNull() ?: return@withContext null

        prefs.edit().putString(KEY_LAST_DAY, today).apply()
        id
    }

    private fun dayKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
