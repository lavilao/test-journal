package com.example.data

/** Existing application destinations that must remain reachable from the desk. */
data class DeskShortcut(
    val id: String,
    val label: String,
    val description: String
)

object DeskShortcuts {
    const val NEWS = "news"
    const val NOTES = "notes"
    const val ROUTINES = "routines"
    const val ASSISTANT = "assistant"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    val classic: List<DeskShortcut> = listOf(
        DeskShortcut(NEWS, "Noticias RSS", "Ver y leer noticias de tus feeds"),
        DeskShortcut(NOTES, "Todas las notas", "Abrir el espacio completo de notas y páginas"),
        DeskShortcut(ROUTINES, "Rutinas", "Gestionar automatizaciones y rutinas"),
        DeskShortcut(ASSISTANT, "Asistente", "Hablar con tu asistente local"),
        DeskShortcut(SEARCH, "Búsqueda universal", "Buscar en notas, archivos y contenido"),
        DeskShortcut(SETTINGS, "Ajustes", "Configurar la aplicación y sus módulos")
    )

    /**
     * The home used to be a desk with a card holding [classic]. The home is now
     * the notes screen itself. Only destinations without an always-visible
     * destination control belong here. News already has its feed tab, the
     * assistant is the search microphone, and settings is the top-bar avatar.
     */
    val homeHeader: List<DeskShortcut> = listOf(ROUTINES)
        .mapNotNull { id -> classic.firstOrNull { it.id == id } }

    fun byId(id: String): DeskShortcut? = classic.firstOrNull { it.id == id }
}
