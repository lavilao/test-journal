package com.example

import com.example.semantic.GlanceEvent
import com.example.semantic.GlanceSnapshot
import com.example.semantic.summaryLine
import com.example.semantic.widgetWeatherText
import com.example.telemetry.RealWeatherData
import com.example.wallpaper.SunCycle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Shared sky/brief projection: deterministic weather labels, no invented data. */
class GlanceSnapshotTest {

    private lateinit var previousTimeZone: TimeZone

    @Before
    fun useUtc() {
        previousTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(previousTimeZone)
    }

    private fun at(hour: Int, minute: Int = 0): Long = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.MAY)
        set(Calendar.DAY_OF_MONTH, 14)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun `snapshot projects real weather and next event into a shared brief line`() {
        val snapshot = GlanceSnapshot.create(
            weather = RealWeatherData(
                temperature = 18,
                weatherCode = 3,
                conditionText = "Nublado",
                locationName = "Madrid",
                lastUpdated = at(8, 59)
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
            snapshot.briefLine
        )
        assertEquals("Mañana · Nublado · 18°", snapshot.summaryLine())
        assertEquals("Revisión semanal", snapshot.nextEvent?.title)
    }

    @Test
    fun `event within the next hour is phrased as imminent`() {
        val now = at(9)
        val snapshot = GlanceSnapshot.create(
            weather = RealWeatherData(),
            nowMillis = now,
            nextEvent = GlanceEvent("Llamada", at(9, 20)),
            locale = Locale.forLanguageTag("es")
        )
        assertTrue(snapshot.briefLine!!.contains("En 20 min: «Llamada»"))
    }

    @Test
    fun `missing weather does not invent a condition or temperature`() {
        val snapshot = GlanceSnapshot.create(
            weather = RealWeatherData(),
            nowMillis = at(12)
        )
        assertFalse(snapshot.hasRealWeather)
        assertEquals("Clima sin configurar", snapshot.weatherLabel)
        assertEquals("Mediodía.", snapshot.briefLine)
        assertEquals("Mediodía", snapshot.summaryLine())
    }

    @Test
    fun `solar phase follows local daylight even without coordinates`() {
        val morning = GlanceSnapshot.create(RealWeatherData(), nowMillis = at(9))
        val night = GlanceSnapshot.create(RealWeatherData(), nowMillis = at(23))
        assertEquals(SunCycle.Phase.MORNING, morning.solarPhase)
        assertEquals("Mañana", morning.solarLabel)
        assertEquals("Mañana.", morning.briefLine)
        assertEquals(SunCycle.Phase.NIGHT, night.solarPhase)
        assertEquals("Noche", night.solarLabel)
    }

    @Test
    fun `temperature can be used even if the weather code was not cached`() {
        val cachedTemp = GlanceSnapshot.create(
            weather = RealWeatherData(temperature = 17, locationName = "Quito", lastUpdated = at(9, 59)),
            nowMillis = at(10)
        )
        assertTrue(cachedTemp.hasRealWeather)
        assertEquals("Mañana. clima actual, 17 grados en Quito.", cachedTemp.briefLine)
    }

    @Test
    fun `widget weather toggle hides weather but phase remains separate context`() {
        val snapshot = GlanceSnapshot.create(
            weather = RealWeatherData(temperature = 18, weatherCode = 0, conditionText = "Despejado", lastUpdated = at(8, 59)),
            nowMillis = at(9),
            locale = Locale.forLanguageTag("es")
        )
        assertEquals("Despejado · 18°", snapshot.widgetWeatherText(showWeather = true))
        assertEquals("", snapshot.widgetWeatherText(showWeather = false))
        assertEquals("Mañana", snapshot.solarLabel)
    }

    @Test
    fun `stale and future weather readings are omitted`() {
        val stale = GlanceSnapshot.create(
            weather = RealWeatherData(
                temperature = 30,
                weatherCode = 0,
                conditionText = "Despejado",
                lastUpdated = at(1)
            ),
            nowMillis = at(10)
        )
        assertFalse(stale.hasRealWeather)
        assertEquals("Clima sin configurar", stale.weatherLabel)

        val future = GlanceSnapshot.create(
            weather = RealWeatherData(
                temperature = 30,
                weatherCode = 0,
                conditionText = "Despejado",
                lastUpdated = at(11)
            ),
            nowMillis = at(10)
        )
        assertFalse(future.hasRealWeather)
    }

    @Test
    fun `weather expires at the freshness boundary`() {
        val now = at(10)
        val fresh = GlanceSnapshot.create(
            weather = RealWeatherData(
                temperature = 17,
                weatherCode = 2,
                conditionText = "Parcialmente nublado",
                lastUpdated = now - GlanceSnapshot.WEATHER_MAX_AGE_MILLIS + 1
            ),
            nowMillis = now
        )
        val expired = GlanceSnapshot.create(
            weather = RealWeatherData(
                temperature = 17,
                weatherCode = 2,
                conditionText = "Parcialmente nublado",
                lastUpdated = now - GlanceSnapshot.WEATHER_MAX_AGE_MILLIS
            ),
            nowMillis = now
        )
        assertTrue(fresh.hasRealWeather)
        assertFalse(expired.hasRealWeather)
    }

    @Test
    fun `weather condition without a real temperature is not surfaced`() {
        val noTemp = GlanceSnapshot.create(
            weather = RealWeatherData(weatherCode = 61, conditionText = "Lluvia"),
            nowMillis = at(15)
        )
        assertFalse(noTemp.hasRealWeather)
        assertEquals("Clima sin configurar", noTemp.weatherLabel)
        assertTrue(noTemp.briefLine!!.startsWith("Tarde."))
        assertFalse(noTemp.briefLine!!.contains("Lluvia"))
    }
}
