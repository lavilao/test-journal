package com.example

import com.example.ui.components.notePreview
import org.junit.Assert.assertEquals
import org.junit.Test

class NotePreviewTest {
    @Test fun firstLineIsNotRepeatedWhenUsedAsTitle() {
        val note = notePreview(" ", "\n## **Proyecto**\nC# #ideas mi_archivo [sitio](https://example.org)", false, false)
        assertEquals("Proyecto", note.title)
        assertEquals("C# #ideas mi_archivo sitio", note.snippet)
    }

    @Test fun explicitTitleRetainsFirstLineAndMediaGetsAFallback() {
        assertEquals("Texto", notePreview("Título", "Texto", false, false).snippet)
        assertEquals("Nota de voz", notePreview("", "", true, false).title)
        assertEquals("Nota con foto", notePreview("", "", false, true).title)
    }
}
