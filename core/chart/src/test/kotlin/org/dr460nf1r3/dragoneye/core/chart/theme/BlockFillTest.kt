package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockFillTest {
    private val schemes = listOf(lightColorScheme(), darkColorScheme())
    private val marks = Severity.entries.map { ChartColor.Meaning(it) } + List(8) { ChartColor.Slot(it) }

    @Test
    fun `a block with a line has the opacity of the dashboard`() {
        schemes.forEach { scheme ->
            val colors = ChartColors(scheme)
            val mark = colors.colorOf(ChartColor.Slot(0))

            assertColor(
                expected = mark.copy(alpha = 0.3f).compositeOver(scheme.surface),
                actual = colors.fillOf(mark, opacity = 30, hasLine = true),
            )
            assertColor(expected = mark, actual = colors.fillOf(mark, opacity = 100, hasLine = false))
        }
    }

    @Test
    fun `a block without a line stays visible, and its text is readable`() {
        schemes.forEach { scheme ->
            val colors = ChartColors(scheme)
            marks.forEach { color ->
                listOf(0, 10, 70, 100).forEach { opacity ->
                    val fill = colors.fillOf(colors.colorOf(color), opacity, hasLine = false)
                    val outlined = colors.fillOf(colors.colorOf(color), opacity, hasLine = true)

                    assertTrue(
                        "$color $opacity",
                        contrastRatio(first = fill, second = scheme.surfaceContainerHigh) >= 3f,
                    )
                    listOf(fill, outlined).forEach {
                        assertTrue("$color $opacity", contrastRatio(first = colors.textOn(it), second = it) >= 4.5f)
                    }
                }
            }
        }
    }

    private fun assertColor(
        expected: Color,
        actual: Color,
    ) {
        assertEquals(expected.red, actual.red, 0.01f)
        assertEquals(expected.green, actual.green, 0.01f)
        assertEquals(expected.blue, actual.blue, 0.01f)
    }
}
