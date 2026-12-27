package com.example.ui.components

internal data class NotePreview(val title: String, val snippet: String)

private val heading = Regex("^#{1,6}\\s+")
private val link = Regex("""\[([^]]+)]\([^)]+\)""")
private val formatting = Regex("""(\*\*|__|~~|\x60)(.+?)\1""")

/** Bound work on the scrolling path; keep literal hashtags, identifiers and C# intact. */
internal fun notePreview(title: String, body: String, audio: Boolean, photo: Boolean): NotePreview {
    val lines = body.take(640).lineSequence().map { line ->
        line.trim().replace(heading, "").replace(link, "$1").replace(formatting, "$2").trim()
    }.filter { it.isNotEmpty() }.iterator()
    val headingText = title.trim().ifEmpty {
        when {
            lines.hasNext() -> lines.next()
            audio -> "Nota de voz"
            photo -> "Nota con foto"
            else -> "Nota sin título"
        }
    }
    return NotePreview(headingText, lines.asSequence().joinToString(" "))
}
