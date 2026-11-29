package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists the desk layout the user builds with a long press: card order and
 * which cards are hidden. The two columns are derived from this order, so the
 * desk really becomes "a screen of mine" and survives restarts.
 */
object DeskLayoutPreferences {

    private const val PREFS = "desk_layout_prefs"
    private const val KEY_ORDER = "card_order"
    private const val KEY_HIDDEN = "hidden_cards"

    @Volatile
    private var loaded = false

    private val _layout = MutableStateFlow(DeskLayout())
    val layout: StateFlow<DeskLayout> = _layout.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val order = prefs.getString(KEY_ORDER, null)
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?.let { DeskCardCatalog.sanitize(it) }
                ?: DeskCardCatalog.defaultOrder
            val hidden = prefs.getString(KEY_HIDDEN, null)
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet()
            _layout.value = DeskLayout(order, hidden)
                .sanitized()
            loaded = true
        }
    }

    fun move(context: Context, id: String, delta: Int) =
        update(context) { it.move(id, delta) }

    fun setHidden(context: Context, id: String, hidden: Boolean) =
        update(context) { it.setHidden(id, hidden) }

    fun reset(context: Context) = update(context) { it.reset() }

    private fun update(context: Context, transform: (DeskLayout) -> DeskLayout) {
        ensureLoaded(context)
        val next = transform(_layout.value).sanitized()
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ORDER, next.order.joinToString(","))
            .putString(KEY_HIDDEN, next.hidden.joinToString(","))
            .apply()
        _layout.value = next
    }
}
