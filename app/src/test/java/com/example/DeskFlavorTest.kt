package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeskFlavor
import com.example.data.DeskModePreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The home is picked from three flavors. These tests pin the contract that
 * matters for the redesign: the notebook is the default home, and a device
 * that already answered the old boolean switch keeps the home it chose.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeskFlavorTest {

    private lateinit var context: Context

    private fun prefs() =
        context.getSharedPreferences("desk_mode_prefs", Context.MODE_PRIVATE)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs().edit().clear().commit()
        // The preferences object is a process-wide singleton; reset it so no
        // test can inherit a flavor chosen by the previous one.
        DeskModePreferences.reload(context)
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
        DeskModePreferences.reload(context)
    }

    @Test
    fun `a fresh install opens the notebook`() {
        DeskModePreferences.reload(context)
        assertEquals(DeskFlavor.NOTEBOOK, DeskModePreferences.flavor(context))
    }

    @Test
    fun `an old install that had the artefact desk keeps it`() {
        prefs().edit().putBoolean("artefact_desk_enabled", true).commit()
        DeskModePreferences.reload(context)
        assertEquals(DeskFlavor.ARTEFACT, DeskModePreferences.flavor(context))
        assertTrue(DeskModePreferences.isArtefact(context))
    }

    @Test
    fun `an old install that had the classic home keeps it`() {
        prefs().edit().putBoolean("artefact_desk_enabled", false).commit()
        DeskModePreferences.reload(context)
        assertEquals(DeskFlavor.CLASSIC, DeskModePreferences.flavor(context))
        assertFalse(DeskModePreferences.isArtefact(context))
    }

    @Test
    fun `picking a flavor persists it and survives a reload`() {
        DeskModePreferences.setFlavor(context, DeskFlavor.ARTEFACT)
        DeskModePreferences.reload(context)
        assertEquals(DeskFlavor.ARTEFACT, DeskModePreferences.flavor(context))
    }

    @Test
    fun `setEnabled maps true to artefact and false to classic, and persists`() {
        DeskModePreferences.setEnabled(context, true)
        DeskModePreferences.reload(context)
        assertEquals(DeskFlavor.ARTEFACT, DeskModePreferences.flavor(context))

        DeskModePreferences.setEnabled(context, false)
        DeskModePreferences.reload(context)
        assertEquals(DeskFlavor.CLASSIC, DeskModePreferences.flavor(context))
    }

    @Test
    fun `every flavor has a round trip through storage`() {
        DeskFlavor.entries.forEach { flavor ->
            DeskModePreferences.setFlavor(context, flavor)
            DeskModePreferences.reload(context)
            assertEquals(flavor, DeskModePreferences.flavor(context))
        }
    }
}
