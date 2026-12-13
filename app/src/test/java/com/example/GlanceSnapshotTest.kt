package com.example

import com.example.semantic.GlanceSnapshot
import com.example.semantic.GlanceEvent
import com.example.semantic.morningBriefLine
import com.example.semantic.summaryLine
import com.example.telemetry.RealWeatherData
import com.example.wallpaper.SunCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Shared sky/brief projection: deterministic weather labels, no invented data. */
class GlanceSnapshotTest {

    private fun at(hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.MAY)
        set(Calendar.DAY_OF_MONTH, 14)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun `snapshot projects the same real weather as a brief line`() {
        val snapshot = GlanceSnapshot.create(
            weather = RealWeatherData(
                temperature = 18,
                weatherCode = 3,
                conditionText = "Nublado",
                locationName = "Madrid"
            ),
            nowMillis = at(9),
            nextEvent = GlanceEvent("Revisión semanal", at(11), "Oficina"),
            locale = Locale.forLanguageTag("es")
        )

        assertEquals(18, snapshot.temperatureCelsius)
        assertEquals("Madrid", snapshot.locationName)
        assertTrue(snapshot.hasRealWeather)
        assertEquals(
            "Mañana. nublado, 18 grados en Madrid. Hoy: «Revisión semanal» a las 11:00 en Oficina.",
            snapshot.morningBriefLine()
        )
        assertEquals("Mañana · Nublado · 18°", snapshot.summaryLine())
        assertEquals("Revisión semanal", snapshot.nextEvent?.title)
    }

    @Test
    fun `no weather remains honest and does not invent a brief line`() {
        val snapshot = GlanceSnapshot.create(
            weather = RealWeatherData(),
            nowMillis = at(12)
        )
        assertFalse(snapshot.hasRealWeather)
        assertNull(snapshot.morningBriefLine())
        assertEquals("Clima sin configurar", snapshot.weatherLabel)
        assertTrue(snapshot.summaryLine().isNotBlank()) // solar phase is still useful
    }

    @Test
    fun `solar phase follows local daylight even without coordinates`() {
        val morning = GlanceSnapshot.create(RealWeatherData(), nowMillis = at(9))
        val night = GlanceSnapshot.create(RealWeatherData(), nowMillis = at(23))
        assertEquals(SunCycle.Phase.MORNING, morning.solarPhase)
        assertEquals("Mañana", morning.solarLabel)
        assertEquals("Mañana", morning.morningBriefLine())
        assertEquals(SunCycle.Phase.NIGHT, night.solarPhase)
        assertEquals("Noche", night.solarLabel)
    }

    @Test
    fun `weather code may be absent when a real cached temperature exists`() {
        val cachedTemp = GlanceSnapshot.create(
            weather = RealWeatherData(temperature = 17, locationName = "Quito"),
            nowMillis = at(10)
        )
        assertTrue(cachedTemp.hasRealWeather)
        assertEquals("clima actual, 17 grados en Quito", cachedTemp.morningBriefLine())
    }

    @Test
    fun `weather text is only included when temperature is real`() {
        val noTemp = GlanceSnapshot.create(
            weather = RealWeatherData(weatherCode = 61, conditionText = "Lluvia"),
            nowMillis = at(15)
        )
        assertFalse(noTemp.hasRealWeather)
        assertNull(noTemp.morningBriefLine())
        assertEquals("Clima sin configurar", noTemp.weatherLabel)
    }
}
