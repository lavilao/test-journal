package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.NowBriefColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

class NowBriefContrastTest {
    @Test
    fun readingAndActionColorsMeetTextContrastOnSolidSurfaces() {
        for (dark in listOf(false, true)) {
            val scheme = NowBriefColorScheme(darkTheme = dark, translucent = false)
            assertContrast(scheme.onSurface, scheme.surface)
            assertContrast(scheme.onSurfaceVariant, scheme.surface)
            assertContrast(scheme.primary, scheme.surfaceVariant)
            assertContrast(scheme.onPrimary, scheme.primary)
        }
    }

    private fun assertContrast(first: Color, second: Color) {
        val a = first.luminance().toDouble()
        val b = second.luminance().toDouble()
        val ratio = (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
        assertTrue("Expected 4.5:1 contrast for $first and $second, got $ratio", ratio >= 4.5)
    }
}
