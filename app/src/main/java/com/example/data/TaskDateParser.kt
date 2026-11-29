package com.example.data

import java.util.Calendar
import java.util.Locale

/**
 * Finds a due date written in a task line — "mañana", "el viernes", "en 3
 * días", "lunes a las 9", "12 de diciembre", "18:30" — so desk tasks can be
 * grouped by when they are due and turned into a real system reminder.
 *
 * Pure Kotlin and deterministic for a given [now]; tasks without a date cue
 * return null and stay in the "Sin fecha" group.
 */
object TaskDateParser {

    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private const val DEFAULT_HOUR = 9

    private val WEEKDAYS = mapOf(
        "lunes" to Calendar.MONDAY,
        "martes" to Calendar.TUESDAY,
        "miercoles" to Calendar.WEDNESDAY,
        "jueves" to Calendar.THURSDAY,
        "viernes" to Calendar.FRIDAY,
        "sabado" to Calendar.SATURDAY,
        "domingo" to Calendar.SUNDAY
    )

    private val MONTHS = mapOf(
        "enero" to Calendar.JANUARY,
        "febrero" to Calendar.FEBRUARY,
        "marzo" to Calendar.MARCH,
        "abril" to Calendar.APRIL,
        "mayo" to Calendar.MAY,
        "junio" to Calendar.JUNE,
        "julio" to Calendar.JULY,
        "agosto" to Calendar.AUGUST,
        "septiembre" to Calendar.SEPTEMBER,
        "setiembre" to Calendar.SEPTEMBER,
        "octubre" to Calendar.OCTOBER,
        "noviembre" to Calendar.NOVEMBER,
        "diciembre" to Calendar.DECEMBER
    )

    fun parse(text: String, now: Long = System.currentTimeMillis()): Long? {
        val lower = text.lowercase(Locale.ROOT)
        val normalized = lower
            .replace('ñ', 'n')
            .replace('á', 'a')
            .replace('é', 'e')
            .replace('í', 'i')
            .replace('ó', 'o')
            .replace('ú', 'u')

        relativeHours(normalized, now)?.let { return it }
        relativeMinutes(normalized, now)?.let { return it }

        val explicitTime = parseTime(normalized)
        val special = specialHour(normalized)
        val dayStart = resolveDayStart(normalized, now)
        val relativeDays = relativeDays(normalized, now)

        if (explicitTime == null && special == null && dayStart == null && relativeDays == null) {
            return null
        }

        val baseDay = dayStart ?: relativeDays ?: startOfDay(now)
        val hour = explicitTime?.first ?: special ?: DEFAULT_HOUR
        val minute = explicitTime?.second ?: 0

        val cal = Calendar.getInstance().apply {
            timeInMillis = baseDay
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // A bare time ("18:30") means the next time it happens.
        if (dayStart == null && relativeDays == null && cal.timeInMillis <= now) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    /** Whether the text carries any date/time cue at all. */
    fun hasDueDate(text: String): Boolean = parse(text) != null

    private fun relativeHours(text: String, now: Long): Long? {
        val match = Regex("""\ben\s+(\d{1,3})\s*(?:horas?|h)\b""").find(text) ?: return null
        val hours = match.groupValues[1].toIntOrNull() ?: return null
        return now + hours * 60L * 60L * 1000L
    }

    private fun relativeMinutes(text: String, now: Long): Long? {
        val match = Regex("""\ben\s+(\d{1,3})\s*(?:minutos?|min)\b""").find(text) ?: return null
        val minutes = match.groupValues[1].toIntOrNull() ?: return null
        return now + minutes * 60L * 1000L
    }

    /** "en 3 días" / "en 2 semanas" anchored at the default hour. */
    private fun relativeDays(text: String, now: Long): Long? {
        val days = Regex("""\ben\s+(\d{1,2})\s*(?:dias?|d)\b""").find(text)
            ?.groupValues?.get(1)?.toIntOrNull()
        val weeks = Regex("""\ben\s+(\d{1,2})\s*semanas?\b""").find(text)
            ?.groupValues?.get(1)?.toIntOrNull()
        val offset = when {
            days != null -> days
            weeks != null -> weeks * 7
            else -> return null
        }
        return startOfDay(now) + offset * DAY_MS
    }

    private fun specialHour(text: String): Int? = when {
        text.contains("esta tarde") || text.contains("por la tarde") -> 17
        text.contains("esta noche") || text.contains("por la noche") -> 21
        text.contains("esta manana") || text.contains("por la manana") -> 9
        else -> null
    }

    private fun parseTime(text: String): Pair<Int, Int>? {
        Regex("""a\s+las\s+(\d{1,2})(?::(\d{2}))?""").find(text)?.let { match ->
            validTime(match.groupValues[1], match.groupValues.getOrNull(2).orEmpty())
                ?.let { return it }
        }
        Regex("""\b(\d{1,2}):(\d{2})\b""").find(text)?.let { match ->
            validTime(match.groupValues[1], match.groupValues[2])?.let { return it }
        }
        Regex("""\b(\d{1,2})\s*h\b""").find(text)?.let { match ->
            validTime(match.groupValues[1], "")?.let { return it }
        }
        return null
    }

    private fun validTime(hour: String, minute: String): Pair<Int, Int>? {
        val h = hour.toIntOrNull() ?: return null
        val m = minute.toIntOrNull() ?: 0
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    private fun resolveDayStart(text: String, now: Long): Long? {
        val today = startOfDay(now)
        val todayPhrase = listOf(
            "esta manana", "por la manana", "esta tarde", "por la tarde",
            "esta noche", "por la noche"
        ).any { text.contains(it) }
        if (text.contains("pasado manana")) return today + 2 * DAY_MS
        if (text.contains("anteayer")) return today - 2 * DAY_MS
        if (Regex("""\bayer\b""").containsMatchIn(text)) return today - DAY_MS
        if (todayPhrase) return today
        if (Regex("""\bmanana\b""").containsMatchIn(text)) return today + DAY_MS
        if (Regex("""\bhoy\b""").containsMatchIn(text)) return today
        if (text.contains("la semana que viene") || text.contains("proxima semana")) {
            return today + 7 * DAY_MS
        }

        WEEKDAYS.forEach { (name, dayOfWeek) ->
            if (Regex("""\b$name\b""").containsMatchIn(text)) {
                val todayDow = Calendar.getInstance().apply { timeInMillis = now }
                    .get(Calendar.DAY_OF_WEEK)
                var ahead = (dayOfWeek - todayDow + 7) % 7
                if (ahead == 0) ahead = 7
                return today + ahead * DAY_MS
            }
        }

        monthDay(text, now)?.let { return it }
        numericDate(text, now)?.let { return it }
        return null
    }

    private fun monthDay(text: String, now: Long): Long? {
        val match = Regex("""\b(\d{1,2})\s+de\s+([a-z]+)\b""").find(text) ?: return null
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val month = MONTHS[match.groupValues[2]] ?: return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 28))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis < startOfDay(now)) cal.add(Calendar.YEAR, 1)
        return cal.timeInMillis
    }

    private fun numericDate(text: String, now: Long): Long? {
        val match = Regex("""\b(\d{1,2})[/](\d{1,2})\b""").find(text) ?: return null
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val month = (match.groupValues[2].toIntOrNull() ?: return null) - 1
        if (month !in 0..11) return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 28))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis < startOfDay(now)) cal.add(Calendar.YEAR, 1)
        return cal.timeInMillis
    }

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
