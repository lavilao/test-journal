package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkLeatherBackground,
    primaryContainer = DarkLeatherSurfaceVariant,
    onPrimaryContainer = DarkInkPrimary,
    secondary = DarkTerracottaAccent,
    onSecondary = DarkLeatherBackground,
    tertiary = DarkAmberNode,
    background = DarkLeatherBackground,
    surface = DarkLeatherSurface,
    surfaceVariant = DarkLeatherSurfaceVariant,
    onBackground = DarkInkPrimary,
    onSurface = DarkInkPrimary,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorder
)

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = WarmPaperSurfaceVariant,
    onPrimaryContainer = InkPrimary,
    secondary = TerracottaAccent,
    onSecondary = ForestOnPrimary,
    tertiary = AmberNode,
    background = WarmPaperBackground,
    surface = WarmPaperSurface,
    surfaceVariant = WarmPaperSurfaceVariant,
    onBackground = InkPrimary,
    onSurface = InkPrimary,
    onSurfaceVariant = InkSecondary,
    outline = WarmBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Preserve our custom warm editorial notebook branding
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// ---------------------------------------------------------------
// NowBrief theme (Samsung mode)
// ---------------------------------------------------------------

private val NowBriefDarkColorScheme = darkColorScheme(
    primary = NowBriefPrimaryDark,
    onPrimary = NowBriefOnPrimaryDark,
    primaryContainer = NowBriefPrimaryContainerDark,
    onPrimaryContainer = NowBriefOnSurfaceDark,
    secondary = NowBriefTertiaryDark,
    onSecondary = NowBriefOnPrimaryDark,
    tertiary = NowBriefTertiaryDark,
    background = NowBriefBackgroundDark,
    onBackground = NowBriefOnSurfaceDark,
    surface = NowBriefSurfaceDark,
    onSurface = NowBriefOnSurfaceDark,
    surfaceVariant = NowBriefSurfaceVariantDark,
    onSurfaceVariant = NowBriefOnSurfaceVariantDark,
    outline = NowBriefOutlineDark
)

private val NowBriefLightColorScheme = lightColorScheme(
    primary = NowBriefPrimaryLight,
    onPrimary = NowBriefOnPrimaryLight,
    primaryContainer = NowBriefPrimaryContainerLight,
    onPrimaryContainer = NowBriefOnSurfaceLight,
    secondary = NowBriefTertiaryLight,
    onSecondary = NowBriefOnPrimaryLight,
    tertiary = NowBriefTertiaryLight,
    background = NowBriefBackgroundLight,
    onBackground = NowBriefOnSurfaceLight,
    surface = NowBriefSurfaceLight,
    onSurface = NowBriefOnSurfaceLight,
    surfaceVariant = NowBriefSurfaceVariantLight,
    onSurfaceVariant = NowBriefOnSurfaceVariantLight,
    outline = NowBriefOutlineLight
)

/**
 * The same schemes, but with translucent surfaces.
 *
 * Used when the atmospheric backdrop is drawn behind the app: the opaque
 * `surface`/`surfaceVariant`/`background` would paint over the sky and leave
 * only the margins visible, which is what made the sky feel like a home-only
 * decoration. With [translucent] every card, chip and dock lets the sky
 * through, so the same components keep working on top of it.
 *
 * [translucent] is false on [NowBriefTheme]'s default path, so screens that
 * still want solid paper (nothing behind them) are unchanged.
 */
fun NowBriefColorScheme(
    darkTheme: Boolean,
    translucent: Boolean
): androidx.compose.material3.ColorScheme {
    val base = if (darkTheme) NowBriefDarkColorScheme else NowBriefLightColorScheme
    if (!translucent) return base
    fun scrim(alpha: Float) =
        if (darkTheme) android.graphics.Color.argb((alpha * 255).toInt(), 0x20, 0x20, 0x1F)
            .let { androidx.compose.ui.graphics.Color(it) }
        else android.graphics.Color.argb((alpha * 255).toInt(), 0xFF, 0xFF, 0xFF)
            .let { androidx.compose.ui.graphics.Color(it) }
    return base.copy(
        background = scrim(0f),
        surface = scrim(if (darkTheme) 0.55f else 0.66f),
        surfaceVariant = scrim(if (darkTheme) 0.65f else 0.72f),
        surfaceContainer = scrim(if (darkTheme) 0.58f else 0.68f),
        surfaceContainerHigh = scrim(if (darkTheme) 0.70f else 0.80f),
        surfaceContainerLow = scrim(if (darkTheme) 0.45f else 0.55f),
        surfaceContainerLowest = scrim(if (darkTheme) 0.35f else 0.45f)
    )
}

@Composable
fun NowBriefTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    translucent: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NowBriefColorScheme(darkTheme = darkTheme, translucent = translucent),
        typography = Typography,
        content = content
    )
}
