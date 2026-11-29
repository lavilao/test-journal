package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** One line of the desk's task card. */
data class DeskTaskItem(
    val entryId: Long,
    val lineIndex: Int,
    val text: String,
    val sourceTitle: String,
    /** Set when it is a reminder created by Needle/the assistant. */
    val reminderId: Long? = null,
    val dueMillis: Long? = null
)

/** What tapping the circle of a task must complete. */
sealed interface DeskTaskCompletion {
    data class Reminder(val reminderId: Long) : DeskTaskCompletion
    data class Checklist(val entryId: Long, val lineIndex: Int) : DeskTaskCompletion
}

/**
 * The desk task card used to scan only `- [ ]` lines, so tasks that Needle
 * detected in a note and stored as reminders never appeared. This merges both
 * sources — reminders first, each with its due time — and drops checklists
 * that are just the same task written twice.
 *
 * Pure Kotlin so the merge, the due labels and the completion routing are
 * verified on the JVM.
 */
object DeskTaskBoard {

    private val CHECKLIST = Regex("^\\s*[-*+]\\s+\\[ ]\\s+(.+)$")

    data class NoteSource(val entryId: Long, val title: String, val body: String)
    data class ReminderSource(
        val id: Long,
        val title: String,
        val category: String,
        val dueMillis: Long
    )

    fun checklistTasks(notes: List<NoteSource>, maxItems: Int = 18): List<DeskTaskItem> {
        val out = mutableListOf<DeskTaskItem>()
        notes.forEach { note ->
            if (out.size >= maxItems) return out
            note.body.lineSequence().forEachIndexed { index, line ->
                val match = CHECKLIST.find(line)
                if (match != null && out.size < maxItems) {
                    out.add(
                        DeskTaskItem(
                            entryId = note.entryId,
                            lineIndex = index,
                            text = match.groupValues[1].trim(),
                            sourceTitle = note.title
                        )
                    )
                }
            }
        }
        return out
    }

    fun merge(
        reminders: List<ReminderSource>,
        checklists: List<DeskTaskItem>
    ): List<DeskTaskItem> {
        val reminderTasks = reminders.map { reminder ->
            DeskTaskItem(
                entryId = 0L,
                lineIndex = -1,
                text = reminder.title,
                sourceTitle = reminder.category,
                reminderId = reminder.id,
                dueMillis = reminder.dueMillis
            )
        }
        val seen = reminderTasks.mapTo(mutableSetOf()) { normalized(it.text) }
        val uniqueChecklists = checklists.filter { task ->
            if (task.entryId <= 0L || task.text.isBlank()) return@filter false
            val key = normalized(task.text)
            if (key.isBlank() || !seen.add(key)) return@filter false
            true
        }
        return reminderTasks + uniqueChecklists
    }

    fun completionFor(task: DeskTaskItem): DeskTaskCompletion =
        task.reminderId?.let { DeskTaskCompletion.Reminder(it) }
            ?: DeskTaskCompletion.Checklist(task.entryId, task.lineIndex)

    /** "vencida · 10:00", "hoy · 18:00" or "3 dic · 09:30". */
    fun dueLabel(dueMillis: Long, now: Long): String {
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(dueMillis))
        if (dueMillis < now - 60_000L) return "vencida · $time"
        val due = Calendar.getInstance().apply { timeInMillis = dueMillis }
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val sameDay = due.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            due.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        return if (sameDay) {
            "hoy · $time"
        } else {
            SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()).format(Date(dueMillis))
        }
    }

    private fun normalized(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
}
