package com.example.wallpaper

/**
 * How much of the atmospheric backdrop is *drawn* behind a screen.
 *
 * The sky used to be a property of the home tab only: leaving Inicio dropped
 * you onto flat paper, so the app stopped telling you the time of day exactly
 * when you started working. The backdrop is now a property of the app instead
 * and each screen only picks a weight for it.
 *
 * This enum is deliberately pure so the decision is unit-testable without
 * Compose: [AmbientSurfaceSpec.of] turns a surface mode + weight into the
 * description the renderer follows.
 */
enum class AmbientWeight(val value: Float) {
    /** Sky fully drawn: home, observing, anything that is about the day. */
    FULL(1f),

    /** Sky drawn at a quiet weight: contacts, setup screens. */
    SUBTLE(0.6f),

    /** Sky only as a hint of light: editors and readers need the contrast. */
    QUIET(0.3f),

    /** No sky at all: the camera lens owns the screen. */
    NONE(0f)
}

/**
 * What the backdrop should do for a given screen. [drawSky] false means the
 * screen paints its own surface (or the platform does) and the ambient layer
 * steps aside instead of fighting it.
 */
data class AmbientSurfaceSpec(
    val mode: SunCycle.AppSurfaceMode,
    val weight: AmbientWeight
) {
    /** True when the ambient layer paints anything at all. */
    val drawSky: Boolean
        get() = weight != AmbientWeight.NONE && mode != SunCycle.AppSurfaceMode.STATIC_NOTION

    /** 0f..1f opacity applied to the sky layer. */
    val skyAlpha: Float
        get() = if (drawSky) weight.value else 0f

    /**
     * Weather particles (rain, snow, storm) are the only thing in the sky that
     * costs a redraw loop. They need most of the screen to stay visible, so
     * they are dropped below [PARTICLE_WEIGHT_FLOOR].
     */
    val animateParticles: Boolean
        get() = drawSky && weight.value >= PARTICLE_WEIGHT_FLOOR

    companion object {
        const val PARTICLE_WEIGHT_FLOOR = 0.6f

        /**
         * How much paper the sky pulls over itself at the bottom for a given
         * weight. Screens that draw dark ink straight on the sky (list
         * headings, editors) ask for more; screens made of cards need less
         * because the cards carry their own surface.
         */
        fun legibilityFloorFor(weight: AmbientWeight): Float = when (weight) {
            AmbientWeight.FULL -> 0f
            AmbientWeight.SUBTLE -> 0.35f
            AmbientWeight.QUIET -> 0.72f
            AmbientWeight.NONE -> 1f
        }

        /**
         * How much paper to lay over the sky so the theme's ink stays readable.
         *
         * In light mode the ink is dark while the sky above the horizon is a
         * saturated blue (luminance ~0.12), and the translucent scheme paints
         * `background` fully transparent, so any text drawn straight on the sky
         * landed at 1.1-1.5:1 on the device. The wash is a property of the
         * ambient layer as a whole, so it applies to every backdrop renderer
         * instead of only the dynamic one.
         *
         * Dark mode needs no wash: its ink is light and the sky is dark.
         */
        fun paperWashAlpha(darkTheme: Boolean, weight: AmbientWeight): Float {
            if (darkTheme) return 0f
            return when (weight) {
                // Sky fully visible: heavy, but the sky is what the user came for.
                AmbientWeight.FULL -> 0.32f
                AmbientWeight.SUBTLE -> 0.42f
                // Ink straight on the sky (notes list, editor): needs the most.
                AmbientWeight.QUIET -> 0.55f
                // Nothing is drawn behind these screens.
                AmbientWeight.NONE -> 0f
            }
        }

        /**
         * Resolves the backdrop for a screen. [isDark] is not used to change
         * *whether* the sky shows, only recorded for callers that need it; the
         * sky palette already handles dark mode itself.
         */
        fun of(mode: SunCycle.AppSurfaceMode, weight: AmbientWeight): AmbientSurfaceSpec =
            AmbientSurfaceSpec(mode = mode, weight = weight)
    }
}
