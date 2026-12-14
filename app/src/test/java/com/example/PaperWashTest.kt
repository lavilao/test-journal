package com.example

import com.example.wallpaper.AmbientSurfaceSpec
import com.example.wallpaper.AmbientWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reported bug: "you can't read almost anything, contrast is terrible".
 *
 * In light mode the ink is dark while the sky is a saturated blue, and the
 * translucent scheme paints `background` fully transparent, so text drawn on
 * the sky measured 1.1-1.5:1 on the device. The wash below is what lifts the
 * backdrop back into a readable range.
 */
class PaperWashTest {

    private fun luminance(rgb: Triple<Int, Int, Int>): Double {
        fun channel(v: Int): Double {
            val c = v / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(rgb.first) + 0.7152 * channel(rgb.second) + 0.0722 * channel(rgb.third)
    }

    private fun ratio(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun washed(color: Triple<Int, Int, Int>, alpha: Float) = Triple(
        (alpha * 251 + (1 - alpha) * color.first).toInt(),
        (alpha * 250 + (1 - alpha) * color.second).toInt(),
        (alpha * 248 + (1 - alpha) * color.third).toInt()
    )

    /** Top of the light-mode afternoon sky, the worst case for dark ink. */
    private val skyTop = Triple(36, 96, 178)
    private val darkInk = Triple(31, 30, 28)

    @Test
    fun `dark mode never washes the sky`() {
        AmbientWeight.entries.forEach { weight ->
            assertEquals(0f, AmbientSurfaceSpec.paperWashAlpha(darkTheme = true, weight = weight), 0f)
        }
    }

    @Test
    fun `screens that draw ink on the sky get the strongest wash`() {
        assertEquals(0.55f, AmbientSurfaceSpec.paperWashAlpha(false, AmbientWeight.QUIET), 0.001f)
        assertEquals(0.42f, AmbientSurfaceSpec.paperWashAlpha(false, AmbientWeight.SUBTLE), 0.001f)
        assertEquals(0.32f, AmbientSurfaceSpec.paperWashAlpha(false, AmbientWeight.FULL), 0.001f)
        assertEquals(0f, AmbientSurfaceSpec.paperWashAlpha(false, AmbientWeight.NONE), 0f)
    }

    @Test
    fun `every wash keeps dark ink above the readability floor`() {
        listOf(AmbientWeight.FULL, AmbientWeight.SUBTLE, AmbientWeight.QUIET).forEach { weight ->
            val alpha = AmbientSurfaceSpec.paperWashAlpha(darkTheme = false, weight = weight)
            val behind = washed(skyTop, alpha)
            assertTrue(
                "$weight leaves the header at ${ratio(behind, darkInk)}:1",
                ratio(behind, darkInk) >= 4.5
            )
        }
    }
}
