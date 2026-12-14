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
    fun `the notes home keeps the removed home's destinations one tap away`() {
        val ids = DeskShortcuts.homeHeader.map { it.id }.toSet()

        assertTrue("RSS news must stay reachable", DeskShortcuts.NEWS in ids)
        assertTrue("routines must stay reachable", DeskShortcuts.ROUTINES in ids)
        assertTrue("the assistant must stay reachable", DeskShortcuts.ASSISTANT in ids)
        assertTrue("settings must stay reachable", DeskShortcuts.SETTINGS in ids)
    }

    @Test
    fun `header shortcuts are real shortcuts, never blanks`() {
        assertEquals(4, DeskShortcuts.homeHeader.size)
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
