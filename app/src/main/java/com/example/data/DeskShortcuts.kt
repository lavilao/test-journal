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
    const val VAULT = "vault"
    const val LENS = "lens"
    const val REMINDERS = "reminders"
    const val ROUTINES = "routines"
    const val ASSISTANT = "assistant"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    val classic: List<DeskShortcut> = listOf(
        DeskShortcut(NEWS, "Noticias RSS", "Ver y leer noticias de tus feeds"),
        DeskShortcut(NOTES, "Todas las notas", "Abrir el espacio completo de notas y páginas"),
        DeskShortcut(VAULT, "Biblioteca", "Explorar los archivos del diario por tipo y etiqueta"),
        DeskShortcut(LENS, "Lente", "Escanear documentos, fotos y texto con la cámara"),
        DeskShortcut(REMINDERS, "Recordatorios", "Tareas pendientes, alarmas y avisos"),
        DeskShortcut(ROUTINES, "Rutinas", "Gestionar automatizaciones y rutinas"),
        DeskShortcut(ASSISTANT, "Asistente", "Hablar con tu asistente local"),
        DeskShortcut(SEARCH, "Búsqueda universal", "Buscar en notas, archivos y contenido"),
        DeskShortcut(SETTINGS, "Ajustes", "Configurar la aplicación y sus módulos")
    )
}
