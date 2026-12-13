package com.example.semantic

import com.example.telemetry.RealWeatherData
import com.example.wallpaper.SunCycle
import java.util.Locale

/**
 * One honest, time-stamped account of what the app knows about *right now*.
 *
 * This isn't a second weather service: it is a pure projection of the current
 * real weather cache plus the locally-computed solar phase. The app backdrop,
 * daily brief and widgets can render the same words and the same weather
 * category instead of each reinterpreting an integer weather code.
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
    val briefLine: String?
) {
    val hasRealWeather: Boolean
        get() = temperatureCelsius != null && weatherCode != null

    companion object {
        fun create(
            weather: RealWeatherData,
            nowMillis: Long,
            latitude: Double? = null,
            longitude: Double? = null,
            locale: Locale = Locale.getDefault()
        ): GlanceSnapshot {
            val daylight = SunCycle.daylightFor(nowMillis, latitude, longitude)
            val phase = SunCycle.phaseAt(nowMillis, daylight)
            val solarLabel = phaseLabel(phase)
            val condition = weather.conditionText?.takeIf { weather.temperature != null }
            val place = weather.locationName?.takeIf { it.isNotBlank() }
            val weatherLabel = when {
                weather.temperature == null -> "Clima sin configurar"
                condition == null -> "${weather.temperature}°"
                else -> "${condition.replaceFirstChar { it.titlecase(locale) }} · ${weather.temperature}°"
            }
            val briefLine = if (weather.temperature == null) null else buildString {
                append(condition?.lowercase(locale) ?: "clima actual")
                append(", ").append(weather.temperature).append(" grados")
                if (place != null) append(" en ").append(place)
            }
            return GlanceSnapshot(
                generatedAtMillis = nowMillis,
                weatherCode = weather.weatherCode,
                temperatureCelsius = weather.temperature,
                weatherCondition = condition,
                locationName = place,
                solarPhase = phase,
                solarLabel = solarLabel,
                weatherLabel = weatherLabel,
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

/** Human-friendly, local-time phrase used by the brief and glance surfaces. */
fun GlanceSnapshot.morningBriefLine(): String? = briefLine

/** Stable label with local phase first, then real weather if available. */
fun GlanceSnapshot.summaryLine(): String = when {
    hasRealWeather -> "$solarLabel · $weatherLabel"
    else -> solarLabel
}
