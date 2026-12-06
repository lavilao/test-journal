package com.example

import com.example.data.DeskCardCatalog
import com.example.data.DeskLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeskLayoutTest {

    @Test
    fun `default layout shows every card in catalog order`() {
        val layout = DeskLayout()
        assertEquals(DeskCardCatalog.defaultOrder, layout.visibleIds())
        assertEquals(9, layout.visibleIds().size)
    }

    @Test
    fun `the feature parity shortcuts card is available and survives old layouts`() {
        assertTrue(DeskCardCatalog.isKnown("shortcuts"))
        assertTrue(DeskCardCatalog.defaultOrder.contains("shortcuts"))

        val legacy = DeskLayout(order = listOf("tasks", "brief"))
        assertTrue(legacy.sanitized().order.contains("shortcuts"))
    }

    @Test
    fun `moving a card changes the order and is reversible`() {
        val moved = DeskLayout().move("tasks", -1)
        assertEquals(
            listOf("brief", "tasks", "recent", "voice", "people", "onThisDay", "glance", "shared", "shortcuts"),
            moved.order
        )
        assertEquals(DeskLayout().order, moved.move("tasks", 1).order)
    }

    @Test
    fun `moving past the edges is a no-op`() {
        val layout = DeskLayout()
        assertEquals(layout.order, layout.move("brief", -1).order)
        // The last card is a catalog detail; pin the edge, not the id, so
        // adding a new card does not silently invalidate this test.
        assertEquals(layout.order, layout.move(layout.order.last(), 1).order)
    }

    @Test
    fun `hiding a card removes it from the shown ids without losing its position`() {
        val layout = DeskLayout().setHidden("people", true)
        assertFalse(layout.visibleIds().contains("people"))
        assertTrue(layout.isHidden("people"))
        assertEquals(DeskCardCatalog.defaultOrder, layout.order)

        val restored = layout.setHidden("people", false)
        assertEquals(DeskCardCatalog.defaultOrder, restored.visibleIds())
    }

    @Test
    fun `stored layouts pick up new cards and drop unknown ones`() {
        val legacy = DeskLayout(order = listOf("tasks", "brief", "ghost"))
        val loaded = legacy.sanitized()

        assertEquals("tasks", loaded.order.first())
        assertEquals("brief", loaded.order[1])
        assertFalse(loaded.order.contains("ghost"))
        assertTrue(loaded.order.contains("brief"))
        assertEquals(DeskCardCatalog.cards.size, loaded.order.size)
    }

    @Test
    fun `reset returns the catalog default`() {
        val layout = DeskLayout().move("voice", -2).setHidden("brief", true)
        val reset = layout.reset()
        assertEquals(DeskCardCatalog.defaultOrder, reset.order)
        assertTrue(reset.hidden.isEmpty())
    }
}
