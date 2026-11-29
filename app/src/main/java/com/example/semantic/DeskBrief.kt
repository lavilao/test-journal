package com.example.semantic

import java.util.Calendar

/** The minimum a brief needs from a note; keeps it testable on the JVM. */
data class BriefEntry(
    val entryId: Long,
    val title: String,
    val body: String = "",
    val journalDate: Long = 0L,
    val updatedAt: Long = 0L,
    val wordCount: Int = 0,
    val status: String = "Inbox"
)

data class BriefLine(
    val emoji: String,
    val text: String,
    /** Note the line talks about, so tapping it can open the memory. */
    val entryId: Long? = null
)

data class DeskBrief(
    val headline: String,
    val lines: List<BriefLine>
)

/**
 * The desk's smart brief, generated on the phone from what is already stored:
 * what was written yesterday, what is still open, and which note was left
 * unfinished. No model download, no network, no rotating canned prompt.
 */
object DeskBriefEngine {

    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private const val SHORT_NOTE_WORDS = 30

    fun build(
        entries: List<BriefEntry>,
        openTasks: Int,
        now: Long = System.currentTimeMillis()
    ): DeskBrief {
        if (entries.isEmpty()) {
            return DeskBrief(
                headline = "Tu primer brief",
                lines = listOf(
                    BriefLine("✍️", "Escribe una nota y mañana te cuento cómo fue."),
                    if (openTasks > 0) {
                        BriefLine("✅", tasksLine(openTasks))
                    } else {
                        BriefLine("✅", "Nada pendiente todavía.")
                    }
                )
            )
        }

        val yesterday = entries.filter { dayKey(it.journalDate) == dayKey(now - DAY_MS) }
            .sortedByDescending { it.updatedAt }
        val startOfToday = startOfDay(now)

        val headline = when (yesterday.size) {
            0 -> "Ayer no escribiste — hoy puedes retomar"
            1 -> "Ayer escribiste 1 nota"
            else -> "Ayer escribiste ${yesterday.size} notas"
        }

        val lines = mutableListOf<BriefLine>()
        val yesterdayLead = yesterday.firstOrNull()
        if (yesterdayLead != null) {
            val extra = yesterday.size - 1
            lines.add(
                BriefLine(
                    emoji = "🌙",
                    text = buildString {
                        append("Ayer: «").append(yesterdayLead.title.ifBlank { "Sin título" }).append("»")
                        if (extra > 0) append(" y $extra más")
                    },
                    entryId = yesterdayLead.entryId
                )
            )
        } else {
            val lastBeforeToday = entries
                .filter { it.journalDate < startOfToday }
                .maxByOrNull { it.updatedAt }
            if (lastBeforeToday != null) {
                lines.add(
                    BriefLine(
                        emoji = "🕘",
                        text = "Tu última nota: «${lastBeforeToday.title.ifBlank { "Sin título" }}»",
                        entryId = lastBeforeToday.entryId
                    )
                )
            }
        }

        lines.add(
            BriefLine(
                emoji = "✅",
                text = if (openTasks > 0) tasksLine(openTasks) else "Nada pendiente: buen momento para escribir."
            )
        )

        unfinishedNote(entries, startOfToday, now)?.let { note ->
            lines.add(
                BriefLine(
                    emoji = "✍️",
                    text = "Sigue abierta: «${note.title.ifBlank { "Sin título" }}»",
                    entryId = note.entryId
                )
            )
        }

        return DeskBrief(headline = headline, lines = lines.take(3))
    }

    private fun tasksLine(count: Int): String =
        if (count == 1) "1 tarea abierta" else "$count tareas abiertas"

    /**
     * A draft left in Inbox, or a very short note from before today. Fresh
     * notes are not "unfinished": they may just be starting.
     */
    private fun unfinishedNote(
        entries: List<BriefEntry>,
        startOfToday: Long,
        now: Long
    ): BriefEntry? {
        val fromInbox = entries
            .filter { it.status.equals("Inbox", ignoreCase = true) && it.updatedAt < startOfToday }
            .maxByOrNull { it.updatedAt }
        if (fromInbox != null) return fromInbox

        return entries
            .filter {
                it.updatedAt < startOfToday &&
                    it.wordCount in 1..SHORT_NOTE_WORDS &&
                    it.journalDate < now - DAY_MS
            }
            .maxByOrNull { it.updatedAt }
    }

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun dayKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
