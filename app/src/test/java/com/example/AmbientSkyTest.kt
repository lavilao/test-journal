package com.example

import com.example.wallpaper.AmbientSurfaceSpec
import com.example.wallpaper.AmbientWeight
import com.example.wallpaper.SunCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The atmospheric backdrop used to be a property of the home tab: navigate to
 * Tareas and it vanished. These tests pin the contract that fixed it — the sky
 * belongs to the app and every screen only picks how strongly it shows.
 */
class AmbientSkyTest {

    private val dynamic = SunCycle.AppSurfaceMode.DYNAMIC_LOW_POWER

    @Test
    fun `every screen weight draws the sky except the camera`() {
        AmbientWeight.entries.forEach { weight ->
            val spec = AmbientSurfaceSpec.of(dynamic, weight)
            assertEquals(
                "weight $weight must draw the sky unless it is NONE",
                weight != AmbientWeight.NONE,
                spec.drawSky
            )
        }
    }

    @Test
    fun `no screen turns the sky off the way the old home-only flag did`() {
        // This is the regression: Inicio used to be the only tab allowed to
        // draw. Now the weakest working screen still paints something.
        val quiet = AmbientSurfaceSpec.of(dynamic, AmbientWeight.QUIET)
        val subtle = AmbientSurfaceSpec.of(dynamic, AmbientWeight.SUBTLE)
        assertTrue(quiet.drawSky)
        assertTrue(subtle.drawSky)
        assertTrue(quiet.skyAlpha > 0f)
        assertTrue(subtle.skyAlpha > quiet.skyAlpha)
    }

    @Test
    fun `weight maps to opacity`() {
        assertEquals(1f, AmbientSurfaceSpec.of(dynamic, AmbientWeight.FULL).skyAlpha)
        assertEquals(0.6f, AmbientSurfaceSpec.of(dynamic, AmbientWeight.SUBTLE).skyAlpha)
        assertEquals(0.3f, AmbientSurfaceSpec.of(dynamic, AmbientWeight.QUIET).skyAlpha)
        assertEquals(0f, AmbientSurfaceSpec.of(dynamic, AmbientWeight.NONE).skyAlpha)
    }

    @Test
    fun `particles only run where the sky is bright enough to see them`() {
        assertTrue(AmbientSurfaceSpec.of(dynamic, AmbientWeight.FULL).animateParticles)
        assertTrue(AmbientSurfaceSpec.of(dynamic, AmbientWeight.SUBTLE).animateParticles)
        assertFalse(AmbientSurfaceSpec.of(dynamic, AmbientWeight.QUIET).animateParticles)
        assertFalse(AmbientSurfaceSpec.of(dynamic, AmbientWeight.NONE).animateParticles)
    }

    @Test
    fun `a flat surface mode never draws a sky, whatever the weight`() {
        val flat = SunCycle.AppSurfaceMode.STATIC_NOTION
        AmbientWeight.entries.forEach { weight ->
            assertFalse(AmbientSurfaceSpec.of(flat, weight).drawSky)
            assertEquals(0f, AmbientSurfaceSpec.of(flat, weight).skyAlpha)
        }
    }

    @Test
    fun `legibility rises as the sky fades`() {
        val full = AmbientSurfaceSpec.legibilityFloorFor(AmbientWeight.FULL)
        val subtle = AmbientSurfaceSpec.legibilityFloorFor(AmbientWeight.SUBTLE)
        val quiet = AmbientSurfaceSpec.legibilityFloorFor(AmbientWeight.QUIET)
        assertTrue("quiet needs the most paper for dark ink", quiet > subtle)
        assertTrue(subtle > full)
        assertEquals(0f, full)
    }
}
