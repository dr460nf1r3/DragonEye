package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.data.blockWindow
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.data.statusHistoryModel
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val HEIGHT = 40f

/** The states of each text are 1 for OK, 2 for a warning and 0 for critical. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RunMarkTest {
    private val colors = ChartColors(lightColorScheme())

    @Test
    fun `narrow blocks have one mark for each run of the same problem`() {
        val marks = marksOf("1111111112222222211111111110000001111111", blockWidth = 8f)

        assertEquals(
            listOf(Severity.CRITICAL to 30f, Severity.WARNING to 13f),
            marks.map { it.severity to it.center.x / 8 },
        )
    }

    @Test
    fun `a single narrow problem has a mark that stays in its row`() {
        val marks = marksOf("0" + "1".repeat(98) + "0", blockWidth = 3f)

        assertEquals(List(2) { Severity.CRITICAL }, marks.map { it.severity })
        marks.forEach {
            assertTrue("$it", it.center.x - it.diameter / 2 >= 0f && it.center.x + it.diameter / 2 <= 300f)
        }
    }

    @Test
    fun `next to each other, the worse state has the mark`() {
        val marks = marksOf("111111201111111", blockWidth = 4f)

        assertEquals(listOf(Severity.CRITICAL), marks.map { it.severity })
    }

    @Test
    fun `wide blocks have their own marks and no other ones`() {
        assertEquals(emptyList<StateMark>(), marksOf("1201", blockWidth = 60f))
    }

    @Test
    fun `the colours of narrow blocks have the contrast of a mark on a card`() {
        val scheme = lightColorScheme()
        val fills = blocksOf("102", blockWidth = 8f).map { it.fill }

        fills.forEach {
            assertTrue("$it", contrastRatio(first = it, second = scheme.surfaceContainerLow) >= 3f)
        }
    }

    private fun marksOf(
        states: String,
        blockWidth: Float,
    ): List<StateMark> =
        runMarksOf(blocksOf(states, blockWidth), areaOf(states.length * blockWidth), plotText()).map { it.mark }

    private fun blocksOf(
        states: String,
        blockWidth: Float,
    ): List<TimelineBlock> {
        val series = seriesOf("up", states.map { it.digitToInt().toDouble() })
        val model = statusHistoryModel(fieldsOf(series, panel = panelOf(HISTORY, STATES)), window = null, ENGLISH_UTC)
        return blocksOf(
            row = model.rows.single(),
            frame = PlotFrame(areaOf(states.length * blockWidth), model.blockWindow),
            style = HISTORY.style,
            text = plotText(),
            colors = colors,
        )
    }

    private fun areaOf(width: Float) = Rect(left = 0f, top = 0f, right = width, bottom = HEIGHT)

    private companion object {
        val HISTORY = StatusHistoryContent(SAMPLE_LEGEND, columnWidth = 0.9)
        val STATES =
            FieldOptions(
                mappings =
                    listOf("0" to "red", "1" to "green", "2" to "yellow").map { (value, color) ->
                        ValueMapping.Exact(value, ValueMapping.Display(text = value, color = color))
                    },
            )
    }
}
