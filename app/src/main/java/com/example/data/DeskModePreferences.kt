package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which home the user gets. One switch, one home at a time:
 *
 *  - [DeskFlavor.CLASSIC]  the pre-desk now brief home;
 *  - [DeskFlavor.ARTEFACT] the bento desk of cards;
 *  - [DeskFlavor.NOTEBOOK] the v2 composer: write or dictate first, memory below.
 *
 * The notebook is the new default because the goal of the app is to capture a
 * thought before anything else. The old boolean preference is read as
 * CLASSIC/ARTEFACT so a device that already picked a home keeps it.
 */
enum class DeskFlavor {
    CLASSIC,
    ARTEFACT,
    NOTEBOOK
}

object DeskModePreferences {

    private const val PREFS = "desk_mode_prefs"
    private const val KEY_ARTEFACT_DESK = "artefact_desk_enabled"
    private const val KEY_FLAVOR = "desk_flavor"

    @Volatile
    private var loaded = false

    private val _flavor = MutableStateFlow(DeskFlavor.NOTEBOOK)
    val flavor: StateFlow<DeskFlavor> = _flavor.asStateFlow()

    /** Compatibility for screens that only react to "Artefact desk or not". */
    private val _artefactDesk = MutableStateFlow(false)
    val artefactDesk: StateFlow<Boolean> = _artefactDesk.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            _flavor.value = prefs.getString(KEY_FLAVOR, null)
                ?.let { name -> runCatching { DeskFlavor.valueOf(name) }.getOrNull() }
                ?: when {
                    // A device that already answered the old switch keeps that
                    // home; a fresh install starts on the notebook.
                    !prefs.contains(KEY_ARTEFACT_DESK) -> DeskFlavor.NOTEBOOK
                    prefs.getBoolean(KEY_ARTEFACT_DESK, false) -> DeskFlavor.ARTEFACT
                    else -> DeskFlavor.CLASSIC
                }
            _artefactDesk.value = _flavor.value == DeskFlavor.ARTEFACT
            loaded = true
        }
    }

    /** Re-reads the stored choice; tests use it to model a fresh install. */
    internal fun reload(context: Context) {
        loaded = false
        ensureLoaded(context)
    }

    fun flavor(context: Context): DeskFlavor {
        ensureLoaded(context)
        return _flavor.value
    }

    /** True when the home is the pre-desk classic now brief. */
    fun isClassic(context: Context): Boolean = flavor(context) == DeskFlavor.CLASSIC

    /** True when the home is the artefact card desk (not the notebook). */
    fun isArtefact(context: Context): Boolean = flavor(context) == DeskFlavor.ARTEFACT

    fun setFlavor(context: Context, flavor: DeskFlavor) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FLAVOR, flavor.name)
            .apply()
        _flavor.value = flavor
        _artefactDesk.value = flavor == DeskFlavor.ARTEFACT
        loaded = true
    }

    /** Kept for older callers; the boolean now means "Artefact desk". */
    fun isEnabled(context: Context): Boolean = isArtefact(context)

    fun setEnabled(context: Context, enabled: Boolean) {
        setFlavor(context, if (enabled) DeskFlavor.ARTEFACT else DeskFlavor.CLASSIC)
    }
}
