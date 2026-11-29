package com.example.sync

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.model.JournalEntry
import com.example.repository.JournalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The daily balance note, written by the app after [DailyBalancePolicy.CUTOFF_HOUR]
 * instead of by a routine that had to be created by hand and only fired if the
 * app happened to be awake at 21:30.
 *
 * It runs from the background sync: once per day it writes a real note with
 * what was written, the dominant mood and what is still open. A
 * SharedPreferences day key (and the existence of a "Balance del día" note)
 * keeps it idempotent, so the 5-minute tick can never create duplicates.
 */
object DailyBalance {

    private const val PREFS = "daily_balance_prefs"
    private const val KEY_LAST_DAY = "last_balance_day"

    suspend fun maybeWrite(
        context: Context,
        now: Long = System.currentTimeMillis()
    ): Long? = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val outcome = DailyBalanceRunner.execute(
            now = now,
            lastDayKey = prefs.getString(KEY_LAST_DAY, null),
            store = RoomBalanceStore(app)
        )
        outcome.dayKey?.let { key ->
            prefs.edit().putString(KEY_LAST_DAY, key).apply()
        }
        if (outcome.wrote) outcome.id else null
    }

    private class RoomBalanceStore(private val app: Context) : DailyBalanceStore {

        override suspend fun entriesOfDay(
            startMillis: Long,
            endMillis: Long
        ): List<DailyBalancePolicy.Entry> {
            val dao = AppDatabase.getInstance(app).journalDao()
            return runCatching {
                dao.getEntriesInRange(startMillis, endMillis)
                    .filter { !it.isArchived }
                    .map { entry ->
                        DailyBalancePolicy.Entry(
                            title = entry.title,
                            body = entry.body,
                            wordCount = entry.wordCount,
                            mood = entry.mood,
                            updatedAt = entry.updatedAt
                        )
                    }
            }.getOrDefault(emptyList())
        }

        override suspend fun openReminders(limit: Int): List<String> =
            runCatching {
                AppDatabase.getInstance(app).localReminderDao()
                    .getActiveRemindersSnapshot(limit)
                    .map { it.title }
            }.getOrDefault(emptyList())

        override suspend fun save(title: String, body: String, now: Long): Long? =
            runCatching {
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
            }.getOrNull()
    }
}
