package com.example

import com.example.data.DeskCardCatalog
import com.example.data.DeskShortcuts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Issue #1: the Artefact desk replaced the classic home but did not keep its
 * destinations. These tests pin the parity contract: every capability the
 * previous home offered must still have an entry point from the desk, and the
 * desk renders those entry points from [DeskShortcuts.classic].
 */
class DeskFeatureParityTest {

    @Test
    fun `classic home destinations stay reachable from the desk`() {
        val ids = DeskShortcuts.classic.map { it.id }.toSet()

        assertTrue("RSS news must stay reachable", DeskShortcuts.NEWS in ids)
        assertTrue("the full notes workspace must stay reachable", DeskShortcuts.NOTES in ids)
        assertTrue("the vault library must stay reachable", DeskShortcuts.VAULT in ids)
        assertTrue("the lens must stay reachable", DeskShortcuts.LENS in ids)
        assertTrue("reminders must stay reachable", DeskShortcuts.REMINDERS in ids)
        assertTrue("routines must stay reachable", DeskShortcuts.ROUTINES in ids)
        assertTrue("the assistant must stay reachable", DeskShortcuts.ASSISTANT in ids)
        assertTrue("universal search must stay reachable", DeskShortcuts.SEARCH in ids)
        assertTrue("settings must stay reachable", DeskShortcuts.SETTINGS in ids)
    }

    @Test
    fun `shortcut ids are unique and every shortcut is described`() {
        val ids = DeskShortcuts.classic.map { it.id }
        assertEquals(ids.size, ids.distinct().size)

        DeskShortcuts.classic.forEach { shortcut ->
            assertTrue("id must not be blank", shortcut.id.isNotBlank())
            assertTrue("${shortcut.id} needs a label", shortcut.label.isNotBlank())
            assertTrue("${shortcut.id} needs a description", shortcut.description.isNotBlank())
        }
    }

    @Test
    fun `news shortcut names RSS news`() {
        val news = DeskShortcuts.classic.single { it.id == DeskShortcuts.NEWS }
        assertTrue(news.label.contains("noticias", ignoreCase = true))
    }

    @Test
    fun `notes shortcut opens every note`() {
        val notes = DeskShortcuts.classic.single { it.id == DeskShortcuts.NOTES }
        assertTrue(notes.label.contains("notas", ignoreCase = true))
    }

    @Test
    fun `vault shortcut opens the library`() {
        val vault = DeskShortcuts.classic.single { it.id == DeskShortcuts.VAULT }
        assertTrue(vault.label.contains("biblioteca", ignoreCase = true))
        assertTrue(vault.description.contains("archivo", ignoreCase = true))
    }

    @Test
    fun `classic home camera and reminders have labelled shortcuts`() {
        val lens = DeskShortcuts.classic.single { it.id == DeskShortcuts.LENS }
        assertTrue(lens.label.contains("lente", ignoreCase = true))

        val reminders = DeskShortcuts.classic.single { it.id == DeskShortcuts.REMINDERS }
        assertTrue(reminders.label.contains("recordatorio", ignoreCase = true))
    }

    @Test
    fun `shortcuts are backed by a visible desk card`() {
        assertTrue(DeskCardCatalog.isKnown("shortcuts"))
        assertTrue(DeskCardCatalog.defaultOrder.contains("shortcuts"))
        assertEquals(9, DeskShortcuts.classic.size)
        assertTrue(DeskShortcuts.classic.all { it.description.isNotBlank() })
    }
}
