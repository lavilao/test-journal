package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.wallpaper.AmbientSurfaceSpec
import com.example.wallpaper.AmbientWeight
import com.example.wallpaper.StaticNotionWorkspaceBackdrop
import com.example.wallpaper.SunCycle
import com.example.wallpaper.SunGradientBackground
import com.example.semantic.GlanceSnapshot
import kotlinx.coroutines.delay

/**
 * The ambient layer: the sky that now lives *behind every screen* instead of
 * only behind the home tab.
 *
 * It reads the weather and the surface mode once for the whole app (not once
 * per screen, which is what made the horizon jump when you navigated) and the
 * caller passes the [weight] the current screen wants. Weight changes fade
 * instead of popping, so moving from the notes list into an editor reads as
 * the light dimming rather than the sky disappearing.
 */
@Composable
fun AmbientSkyHost(
    weatherCode: Int?,
    weight: AmbientWeight,
    snapshot: GlanceSnapshot? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Surface mode is a preference, not a per-frame value: read when the
    // lifecycle resumes so a change in Settings applies without a restart.
    var surfaceMode by remember { mutableStateOf(SunCycle.getSurfaceMode(context)) }
    var cachedCode by remember { mutableIntStateOf(SunCycle.lastWeatherCode(context) ?: -1) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                surfaceMode = SunCycle.getSurfaceMode(context)
                cachedCode = SunCycle.lastWeatherCode(context) ?: -1
                delay(30_000L)
            }
        }
    }

    val resolvedCode = snapshot?.weatherCode ?: weatherCode ?: cachedCode.takeIf { it >= 0 }
    val spec = AmbientSurfaceSpec.of(surfaceMode, weight)
    val alpha by animateFloatAsState(
        targetValue = spec.skyAlpha,
        animationSpec = tween(durationMillis = 220),
        label = "ambientSkyAlpha"
    )

    Box(modifier = modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 1f))) {
        when (surfaceMode) {
            SunCycle.AppSurfaceMode.STATIC_NOTION -> StaticNotionWorkspaceBackdrop()
            SunCycle.AppSurfaceMode.CLASSIC_AURORA -> {
                // The aurora is a palette, not weather: it stays at full
                // strength on every screen, it just follows the same weight.
                Box(modifier = Modifier.fillMaxSize().alpha(if (spec.drawSky) 1f else alpha)) {
                    AuroraBackground()
                }
            }
            SunCycle.AppSurfaceMode.DYNAMIC_LOW_POWER -> if (spec.drawSky) {
                Box(modifier = Modifier.fillMaxSize().alpha(alpha)) {
                    SunGradientBackground(
                        weatherCode = resolvedCode,
                        snapshot = snapshot,
                        animateParticles = spec.animateParticles,
                        legibilityFloor = AmbientSurfaceSpec.legibilityFloorFor(weight)
                    )
                }
            } else {
                StaticNotionWorkspaceBackdrop()
            }
        }

        // Paper wash: the theme's ink is what has to stay readable, so the
        // ambient layer guarantees the backdrop is a light surface in light
        // mode. Applied here, once, so every backdrop renderer gets it.
        val washAlpha = AmbientSurfaceSpec.paperWashAlpha(
            darkTheme = isSystemInDarkTheme(),
            weight = weight
        )
        if (washAlpha > 0f) {
            val paper = Color(0xFFFBFAF8)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                paper.copy(alpha = (washAlpha + 0.10f).coerceAtMost(0.8f)),
                                paper.copy(alpha = washAlpha),
                                paper.copy(alpha = (washAlpha + 0.06f).coerceAtMost(0.8f))
                            )
                        )
                    )
            )
        }
        content()
    }
}

/**
 * Makes the status and navigation bars transparent so the sky reaches the
 * physical edges. Without this the sky is clipped to a rectangle with a
 * system-coloured band on top, which is its own kind of "not full screen".
 */
@Composable
fun AmbientSystemBars(darkTheme: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    val window = (view.context as? android.app.Activity)?.window ?: return
    androidx.compose.runtime.DisposableEffect(darkTheme, window) {
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
        val previousStatus = window.statusBarColor
        val previousNav = window.navigationBarColor
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
        onDispose {
            window.statusBarColor = previousStatus
            window.navigationBarColor = previousNav
        }
    }
}
