package com.example.data

/** One card the user can show, hide or move on the desk. */
data class DeskCard(val id: String, val label: String, val description: String)

object DeskCardCatalog {
    val cards: List<DeskCard> = listOf(
        DeskCard("brief", "Brief del día", "Qué escribiste ayer, lo abierto y la nota sin terminar"),
        DeskCard("recent", "Nota reciente", "La última nota, con opción de escucharla"),
        DeskCard("tasks", "Tareas", "Checklists y recordatorios, agrupados por fecha"),
        DeskCard("voice", "Nota de voz", "La última nota de voz, reproducible aquí"),
        DeskCard("people", "Personas", "Quien más aparece en tus notas"),
        DeskCard("onThisDay", "En este día", "Un recuerdo de años anteriores"),
        DeskCard("glance", "Tu widget", "Los módulos activos del widget At a Glance"),
        DeskCard("shared", "Compartido", "Lo que enviaste a Mnemosyne desde otras apps"),
        DeskCard("shortcuts", "Más funciones", "Noticias RSS, espacio completo de notas y otras herramientas")
    )

    val defaultOrder: List<String> = cards.map { it.id }

    fun label(id: String): String = cards.firstOrNull { it.id == id }?.label ?: id

    fun isKnown(id: String): Boolean = cards.any { it.id == id }

    /** Keeps known ids in their saved order and appends new cards at the end. */
    fun sanitize(order: List<String>): List<String> {
        val known = order.filter { isKnown(it) }.distinct()
        return known + defaultOrder.filter { it !in known }
    }
}

data class DeskLayout(
    val order: List<String> = DeskCardCatalog.defaultOrder,
    val hidden: Set<String> = emptySet()
) {
    fun visibleIds(): List<String> = order.filter { it !in hidden }

    fun isHidden(id: String): Boolean = id in hidden

    /** Moves a card one position up (delta < 0) or down (delta > 0). */
    fun move(id: String, delta: Int): DeskLayout {
        val index = order.indexOf(id)
        if (index < 0 || delta == 0) return this
        val target = (index + delta).coerceIn(0, order.lastIndex)
        if (target == index) return this
        val reordered = order.toMutableList()
        reordered.removeAt(index)
        reordered.add(target, id)
        return copy(order = reordered)
    }

    fun setHidden(id: String, hidden: Boolean): DeskLayout =
        copy(hidden = if (hidden) this.hidden + id else this.hidden - id)

    fun sanitized(): DeskLayout = copy(
        order = DeskCardCatalog.sanitize(order),
        hidden = hidden.filter { DeskCardCatalog.isKnown(it) }.toSet()
    )

    fun reset(): DeskLayout = DeskLayout()
}
