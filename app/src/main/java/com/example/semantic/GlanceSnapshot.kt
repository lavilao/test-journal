package com.example.semantic

import com.example.telemetry.RealWeatherData
import com.example.wallpaper.SunCycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One honest, time-stamped account of what the app knows about *right now*.
 *
 * This is a pure projection, not another data source: it combines the real
 * weather cache, the local solar phase and an optional already-authorized
 * calendar event. The app sky, widget and morning brief render the same
 * snapshot instead of reinterpreting each input independently.
 */
data class GlanceSnapshot(
    val generatedAtMillis: Long,
    val weatherCode: Int?,
    val temperatureCelsius: Int?,
    val weatherCondition: String?,
    val locationName: String?,
    val solarPhase: SunCycle.Phase,
    val solarLabel: String,
    val weatherLabel: String,
    val nextEvent: GlanceEvent?,
    val briefLine: String?
) {
    val hasRealWeather: Boolean
        get() = temperatureCelsius != null

    companion object {
        const val WEATHER_MAX_AGE_MILLIS = 6 * 60 * 60_000L

        fun create(
            weather: RealWeatherData,
            nowMillis: Long,
            latitude: Double? = null,
            longitude: Double? = null,
            nextEvent: GlanceEvent? = null,
            locale: Locale = Locale.getDefault()
        ): GlanceSnapshot {
            val daylight = SunCycle.daylightFor(nowMillis, latitude, longitude)
            val phase = SunCycle.phaseAt(nowMillis, daylight)
            val solarLabel = phaseLabel(phase)
            // Weather cache has a real observation timestamp; expire it after
            // 6 hours rather than presenting yesterday's temperature as now.
            val weatherIsFresh = weather.temperature != null &&
                weather.lastUpdated?.let { age ->
                    age <= nowMillis && nowMillis - age < WEATHER_MAX_AGE_MILLIS
                } == true
            val condition = weather.conditionText?.takeIf { weatherIsFresh }
            val place = weather.locationName?.takeIf { weatherIsFresh && it.isNotBlank() }
            val temperature = weather.temperature.takeIf { weatherIsFresh }
            val weatherLabel = when {
                temperature == null -> "Clima sin configurar"
                condition == null -> "${temperature}°"
                else -> "${condition.replaceFirstChar { it.titlecase(locale) }} · ${temperature}°"
            }
            val weatherLine = if (temperature == null) null else buildString {
                append(condition?.lowercase(locale) ?: "clima actual")
                append(", ").append(temperature).append(" grados")
                if (place != null) append(" en ").append(place)
            }
            val briefLine = listOfNotNull(
                "$solarLabel.",
                weatherLine?.let { "$it." },
                nextEvent?.briefLine(nowMillis, locale)
            ).joinToString(" ")
            return GlanceSnapshot(
                generatedAtMillis = nowMillis,
                weatherCode = weather.weatherCode,
                temperatureCelsius = temperature,
                weatherCondition = condition,
                locationName = place,
                solarPhase = phase,
                solarLabel = solarLabel,
                weatherLabel = weatherLabel,
                nextEvent = nextEvent,
                briefLine = briefLine
            )
        }

        private fun phaseLabel(phase: SunCycle.Phase): String = when (phase) {
            SunCycle.Phase.NIGHT -> "Noche"
            SunCycle.Phase.DAWN -> "Amanecer"
            SunCycle.Phase.MORNING -> "Mañana"
            SunCycle.Phase.MIDDAY -> "Mediodía"
            SunCycle.Phase.AFTERNOON -> "Tarde"
            SunCycle.Phase.DUSK -> "Atardecer"
        }
    }
}

/** Calendar fact already filtered to a future event. */
data class GlanceEvent(
    val title: String,
    val startMillis: Long,
    val location: String? = null
) {
    fun briefLine(nowMillis: Long, locale: Locale = Locale.getDefault()): String {
        val date = Date(startMillis)
        val time = SimpleDateFormat("HH:mm", locale).format(date)
        val today = SimpleDateFormat("yyyyMMdd", locale).format(Date(nowMillis)) ==
            SimpleDateFormat("yyyyMMdd", locale).format(date)
        val minutesUntil = ((startMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
        val whenText = when {
            minutesUntil < 60L -> "En $minutesUntil min"
            today -> "Hoy"
            else -> "Próximo"
        }
        return buildString {
            append(whenText)
            append(": «").append(title).append("» a las ").append(time)
            location?.takeIf { it.isNotBlank() }?.let { append(" en ").append(it) }
            append('.')
        }
    }
}

/** Stable label with local phase first, then real weather if available. */
fun GlanceSnapshot.summaryLine(): String = when {
    hasRealWeather -> "$solarLabel · $weatherLabel"
    else -> solarLabel
}

/** Weather text follows its existing toggle; phase remains ambient context. */
fun GlanceSnapshot.widgetWeatherText(showWeather: Boolean): String =
    if (showWeather && hasRealWeather) weatherLabel else ""
