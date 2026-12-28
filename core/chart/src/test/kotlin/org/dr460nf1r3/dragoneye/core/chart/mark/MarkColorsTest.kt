package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MARK_CONTRAST = 3f
private const val TEXT_CONTRAST = 4.5f

class MarkColorsTest {
    private val themes = mapOf("light" to MarkColors(lightColorScheme()), "dark" to MarkColors(darkColorScheme()))
    private val colors =
        listOf("red", "light-orange", "yellow", "dark-green", "blue", "purple", "#8AB8FF", "gray", "#D9D9D9")

    @Test
    fun `each mark is visible on the surface`() {
        forEachColor { name, theme, color ->
            val contrast = contrastRatio(first = theme.markOf(color), second = theme.surface)
            assertTrue("$name $contrast", contrast >= MARK_CONTRAST)
            val onGround = contrastRatio(first = theme.markOf(color), second = theme.ground)
            assertTrue("$name $onGround on the ground", onGround >= MARK_CONTRAST)
        }
    }

    @Test
    fun `each text is readable on each area`() {
        val wanted = colors.map(MarkColor::named)
        forEachColor { name, theme, color ->
            val area = theme.areaOf(color)
            wanted.map(theme::markOf).forEach { text ->
                val contrast = contrastRatio(first = theme.textOn(area, text), second = area)
                assertTrue("$name $contrast", contrast >= TEXT_CONTRAST)
            }
        }
    }

    @Test
    fun `a readable text keeps its colour`() {
        assertEquals(Color.Black, themes.getValue("light").textOn(Color.White, wanted = Color.Black))
    }

    private fun forEachColor(check: (name: String, theme: MarkColors, color: MarkColor) -> Unit) {
        themes.forEach { (name, theme) -> colors.forEach { check("$name $it", theme, MarkColor.named(it)) } }
    }
}
