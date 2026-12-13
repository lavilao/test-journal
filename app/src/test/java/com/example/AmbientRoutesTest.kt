package com.example

import com.example.viewmodel.MainNavTab
import com.example.wallpaper.AmbientWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * The reported bug: the sky showed on the home tab and vanished everywhere
 * else. [ambientWeightFor] is the single place that decides it now, and these
 * tests keep "off" from creeping back onto ordinary screens.
 */
class AmbientRoutesTest {

    /**
     * By default the tab being rendered is the one the destination names, which
     * is what happens in the app once navigation has settled.
     */
    private fun weight(screen: AppScreen, tab: MainNavTab = (screen as? AppScreen.Main)?.tab ?: MainNavTab.INICIO) =
        ambientWeightFor(screen, tab)

    @Test
    fun `only the camera turns the sky off`() {
        val destinations = listOf(
            AppScreen.Main(MainNavTab.INICIO),
            AppScreen.Main(MainNavTab.BUSCAR),
            AppScreen.Main(MainNavTab.NOTIFICACIONES),
            AppScreen.Main(MainNavTab.ACTIVIDAD),
            AppScreen.Main(MainNavTab.GRAPH),
            AppScreen.Main(MainNavTab.ENTITIES),
            AppScreen.Main(MainNavTab.SETTINGS),
            AppScreen.Edit(null),
            AppScreen.Detail(1L),
            AppScreen.Assistant,
            AppScreen.VoiceSettings,
            AppScreen.Routines,
            AppScreen.News
        )
        destinations.forEach { screen ->
            assertNotEquals(
                "$screen must keep the sky",
                AmbientWeight.NONE,
                weight(screen)
            )
        }
        assertEquals(AmbientWeight.NONE, weight(AppScreen.Lens))
    }

    @Test
    fun `the notes home keeps a hint of sky`() {
        assertEquals(AmbientWeight.QUIET, weight(AppScreen.Main(MainNavTab.INICIO)))
        assertEquals(
            "the legacy TIMELINE route is the same home",
            AmbientWeight.QUIET,
            weight(AppScreen.Main(MainNavTab.TIMELINE))
        )
    }

    @Test
    fun `card screens show the sky at full strength`() {
        assertEquals(AmbientWeight.FULL, weight(AppScreen.Main(MainNavTab.ACTIVIDAD)))
        assertEquals(AmbientWeight.FULL, weight(AppScreen.Main(MainNavTab.NOTIFICACIONES)))
    }

    @Test
    fun `readers and tools sit in between`() {
        listOf(
            AppScreen.Detail(1L),
            AppScreen.Assistant,
            AppScreen.Routines,
            AppScreen.News,
            AppScreen.VoiceSettings
        ).forEach { screen ->
            assertEquals("$screen", AmbientWeight.SUBTLE, weight(screen))
        }
    }

    @Test
    fun `the editor is as quiet as the home so ink stays crisp`() {
        assertEquals(AmbientWeight.QUIET, weight(AppScreen.Edit(null)))
        assertEquals(AmbientWeight.QUIET, weight(AppScreen.Edit(42L)))
    }

    @Test
    fun `the live tab wins over the tab saved in the destination`() {
        // A deep link builds Main with whichever tab was requested, but the
        // screen renders currentTab; the weight must follow what is drawn.
        val screen = AppScreen.Main(MainNavTab.INICIO)
        assertEquals(
            AmbientWeight.FULL,
            ambientWeightFor(screen, MainNavTab.ACTIVIDAD)
        )
    }
}
