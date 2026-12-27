package com.example

import androidx.compose.runtime.saveable.Saver
import com.example.viewmodel.MainNavTab
import com.example.wallpaper.AmbientWeight

/**
 * Every destination the app knows about. Kept in its own file (instead of
 * inside MainActivity) so navigation and the ambient policy below can be
 * unit-tested without an Activity.
 */
sealed interface AppScreen {
    data class Main(val tab: MainNavTab) : AppScreen
    data class Edit(val entryId: Long?, val parentEntryId: Long? = null) : AppScreen
    data class Detail(val entryId: Long) : AppScreen
    data object Assistant : AppScreen
    data object Lens : AppScreen
    data object VoiceSettings : AppScreen
    data object Routines : AppScreen
    data object News : AppScreen
}

/**
 * v1.7: encodes the current screen as a Bundle-friendly string so the
 * navigation state survives rotation and process death. Before this, a
 * kill while you read a note dropped you back on Inicio.
 */
internal val AppScreenSaver: Saver<AppScreen, String> = Saver(
    save = { screen ->
        when (screen) {
            is AppScreen.Main -> "main:${screen.tab.name}"
            is AppScreen.Edit -> "edit:${screen.entryId ?: -1L}:${screen.parentEntryId ?: -1L}"
            is AppScreen.Detail -> "detail:${screen.entryId}"
            AppScreen.Assistant -> "assistant"
            AppScreen.Lens -> "lens"
            AppScreen.VoiceSettings -> "voicesettings"
            AppScreen.Routines -> "routines"
            AppScreen.News -> "news"
        }
    },
    restore = { value ->
        val parts = value.split(":")
        val arg = parts.getOrNull(1)
        val arg2 = parts.getOrNull(2)
        when (parts.firstOrNull()) {
            "main" -> when (arg) {
                // State written by older app versions: these tabs were aliases,
                // not distinct destinations. Restore to the canonical route.
                "TIMELINE" -> AppScreen.Main(MainNavTab.INICIO)
                "VAULT", "SEARCH" -> AppScreen.Main(MainNavTab.BUSCAR)
                else -> runCatching { AppScreen.Main(MainNavTab.valueOf(arg ?: "INICIO")) }
                    .getOrDefault(AppScreen.Main(MainNavTab.INICIO))
            }
            "edit" -> AppScreen.Edit(
                entryId = arg?.toLongOrNull()?.takeIf { it > 0L },
                parentEntryId = arg2?.toLongOrNull()?.takeIf { it > 0L }
            )
            "detail" -> arg?.toLongOrNull()?.let { AppScreen.Detail(it) }
                ?: AppScreen.Main(MainNavTab.INICIO)
            "assistant" -> AppScreen.Assistant
            "lens" -> AppScreen.Lens
            "voicesettings" -> AppScreen.VoiceSettings
            "routines" -> AppScreen.Routines
            "news" -> AppScreen.News
            else -> AppScreen.Main(MainNavTab.INICIO)
        }
    }
)

/**
 * How strongly the ambient sky shows through a destination.
 *
 * The rule is deliberately pure and lives here next to the destinations it
 * describes, so "is the sky off anywhere it shouldn't be?" is an assertion
 * instead of a hunt through the Activity. Only the camera turns the sky off:
 * it renders its own preview and any layer behind it is wasted work.
 *
 * [currentTab] is the tab actually being rendered; [AppScreen.Main.tab] is the
 * saved value and can lag behind it while a deep link lands.
 */
fun ambientWeightFor(screen: AppScreen, currentTab: MainNavTab): AmbientWeight = when (screen) {
    AppScreen.Lens -> AmbientWeight.NONE
    is AppScreen.Edit -> AmbientWeight.QUIET
    is AppScreen.Main -> when (currentTab) {
        // The home keeps a hint of sky behind the notes and day context.
        MainNavTab.INICIO -> AmbientWeight.QUIET
        // These are made of glass cards: the sky is the point of the screen.
        MainNavTab.ACTIVIDAD, MainNavTab.NOTIFICACIONES -> AmbientWeight.FULL
        MainNavTab.SETTINGS -> AmbientWeight.SUBTLE
        else -> AmbientWeight.FULL
    }
    is AppScreen.Detail, AppScreen.Assistant,
    AppScreen.VoiceSettings, AppScreen.Routines, AppScreen.News -> AmbientWeight.SUBTLE
}

internal val dockTabs = listOf(MainNavTab.INICIO, MainNavTab.NOTIFICACIONES, MainNavTab.EXPLORAR)

internal fun MainNavTab.parentTab(): MainNavTab = when (this) {
    MainNavTab.ACTIVIDAD -> MainNavTab.NOTIFICACIONES
    MainNavTab.GRAPH, MainNavTab.ENTITIES -> MainNavTab.EXPLORAR
    else -> MainNavTab.INICIO
}
