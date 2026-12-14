package com.example

import com.example.data.DeskShortcuts
import com.example.viewmodel.MainNavTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The desk home was removed: "todas las notas" is the app home now. Those
 * destinations used to hang off the desk, so they must hang off the notes
 * screen header instead; legacy tab aliases restore to canonical destinations.
 */
class NotesHomeTest {

    @Test
    fun `header shortcuts only cover destinations without a permanent control`() {
        val ids = DeskShortcuts.homeHeader.map { it.id }.toSet()

        assertTrue("routines must stay reachable", DeskShortcuts.ROUTINES in ids)
        assertTrue("news already has its own feed and must not be repeated", DeskShortcuts.NEWS !in ids)
        // A chip for these duplicated an always-visible control: the search
        // bar microphone and the top bar settings avatar.
        assertTrue("the assistant chip duplicated the search microphone", DeskShortcuts.ASSISTANT !in ids)
        assertTrue("the settings chip duplicated the settings avatar", DeskShortcuts.SETTINGS !in ids)
    }

    @Test
    fun `header shortcuts are real shortcuts, never blanks`() {
        assertEquals(1, DeskShortcuts.homeHeader.size)
        DeskShortcuts.homeHeader.forEach { shortcut ->
            assertEquals(shortcut, DeskShortcuts.byId(shortcut.id))
            assertTrue(shortcut.label.isNotBlank())
        }
    }

    @Test
    fun `the notes home is the first nav tab`() {
        assertEquals(MainNavTab.INICIO, MainNavTab.entries.first())
    }
}
