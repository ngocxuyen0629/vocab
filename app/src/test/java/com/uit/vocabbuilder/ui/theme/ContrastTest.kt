package com.uit.vocabbuilder.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Các cặp chữ / nền đang dùng phải đạt WCAG AA: 4.5:1 cho chữ thường, 3:1 cho chữ to đậm. */
class ContrastTest {
    private fun ratio(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(name: String, text: Color, background: Color, min: Float = 4.5f) {
        val r = ratio(text, background)
        assertTrue("$name: $r < $min", r >= min)
    }

    private fun checkScheme(name: String, c: ColorScheme, background: Color) {
        check("$name onPrimary", c.onPrimary, c.primary)
        check("$name onPrimaryContainer", c.onPrimaryContainer, c.primaryContainer)
        check("$name onTertiaryContainer", c.onTertiaryContainer, c.tertiaryContainer)
        check("$name onErrorContainer", c.onErrorContainer, c.errorContainer)
        listOf("surface" to c.surface, "background" to background).forEach { (bgName, bg) ->
            check("$name primary/$bgName", c.primary, bg)
            check("$name tertiary/$bgName", c.tertiary, bg)
            check("$name error/$bgName", c.error, bg)
            check("$name onSurface/$bgName", c.onSurface, bg)
            check("$name onSurfaceVariant/$bgName", c.onSurfaceVariant, bg)
        }
        check("$name onSurfaceVariant/surfaceVariant", c.onSurfaceVariant, c.surfaceVariant)
    }

    @Test
    fun lightScheme() = checkScheme("light", LightColorScheme, LightBackground)

    @Test
    fun darkScheme() = checkScheme("dark", DarkColorScheme, InkDark)

    @Test
    fun headerTitle() {
        check("light header", LightColorScheme.onBackground, Sky)
        check("dark header", DarkColorScheme.onBackground, HeaderDark)
        check("hero card", Color.White, Forest)
    }
}
