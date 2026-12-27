package com.example

import com.example.wallpaper.headerScrim
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The header sits on the sky, and the ink sitting on the sky comes from the
 * theme. These tests pin the pairing that was wrong on the device: a light
 * theme put a *dark* wash over a dark sky, so the date and the temperature
 * were dark-on-dark.
 */
class HeaderScrimTest {

    private fun luminance(color: Int): Double {
        fun channel(v: Int): Double {
            val c = v / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        val r = (color shr 16 and 0xFF).toInt()
        val g = (color shr 8 and 0xFF).toInt()
        val b = (color and 0xFF).toInt()
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    @Test
    fun `light theme washes the header with paper so dark ink stays readable`() {
        listOf(true, false).forEach { darkSky ->
            val scrim = headerScrim(darkTheme = false, darkSky = darkSky)
            assertTrue(
                "light theme must use a light wash (darkSky=$darkSky)",
                luminance(scrim.color.toInt()) > 0.8
            )
        }
    }

    @Test
    fun `dark theme washes the header dark so light ink stays readable`() {
        listOf(true, false).forEach { darkSky ->
            val scrim = headerScrim(darkTheme = true, darkSky = darkSky)
            assertTrue(luminance(scrim.color.toInt()) < 0.05)
        }
    }

    @Test
    fun `a dark sky asks for more paper than a bright one`() {
        val darkSky = headerScrim(darkTheme = false, darkSky = true)
        val brightSky = headerScrim(darkTheme = false, darkSky = false)
        assertEquals(0.72f, darkSky.peak, 0.001f)
        assertEquals(0.44f, brightSky.peak, 0.001f)
        assertTrue(darkSky.peak > brightSky.peak)
    }
}
