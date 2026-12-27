package com.example

import com.example.data.DeskShortcuts
import com.example.viewmodel.MainNavTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesHomeTest {
    @Test
    fun `notes today and explore are the only dock destinations`() {
        assertEquals(listOf(MainNavTab.INICIO, MainNavTab.NOTIFICACIONES, MainNavTab.EXPLORAR), dockTabs)
    }

    @Test
    fun `secondary screens return to the corresponding dock tab`() {
        assertEquals(MainNavTab.INICIO, MainNavTab.BUSCAR.parentTab())
        assertEquals(MainNavTab.NOTIFICACIONES, MainNavTab.ACTIVIDAD.parentTab())
        assertEquals(MainNavTab.EXPLORAR, MainNavTab.GRAPH.parentTab())
        assertEquals(MainNavTab.EXPLORAR, MainNavTab.ENTITIES.parentTab())
    }
}
