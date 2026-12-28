package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.chart.data.blockWindow
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.data.statusHistoryModel
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.data.timelineModel
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The row has a width of 300, so a sample of three has 100 pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DrawTimelineTest {
    private val series = seriesOf("up", listOf(1.0, 1.0, 0.0))
    private val history =
        StatusHistoryContent(
            legend = SAMPLE_LEGEND,
            columnWidth = 0.8,
            rowHeight = 0.5,
            valueVisibility = ValueVisibility.NEVER,
        )
    private val timeline = SAMPLE_TIMELINE.copy(valueVisibility = ValueVisibility.NEVER)
    private val colors = ChartColors(lightColorScheme())

    @Test
    fun `a block of a status history has the middle at its sample and the shares of the dashboard`() {
        val blocks = drawHistory(window = 0L..20L).filter { it.lineWidth == null }

        val expected = listOf(10f to 90f, 110f to 190f, 210f to 290f)
        assertEquals(
            expected.map { (left, right) -> "${rectOf(x = left..right, y = 25f..75f)}" },
            blocks.map { "${it.rect}" },
        )
    }

    @Test
    fun `a status history has a line in the full colour inside of a paler block`() {
        val (fill, line) = drawHistory(window = 0L..20L).take(2)

        assertEquals(1f, line.lineWidth)
        assertEquals("${rectOf(x = 10.5f..89.5f, y = 25.5f..74.5f)}", "${line.rect}")
        assertEquals(colors.fillOf(line.color, opacity = 70, hasLine = true), fill.color)
    }

    @Test
    fun `a block ends where the time axis ends`() {
        val blocks = drawHistory(window = 15L..20L).filter { it.lineWidth == null }

        assertEquals(listOf(0f to 80f, 120f to 280f), blocks.map { it.rect.left to it.rect.right })
    }

    @Test
    fun `a state timeline has the line and the fill of the dashboard`() {
        val graph = GraphStyle(lineWidth = 4, fillOpacity = 10)
        val fields = fieldsOf(series, panel = panelOf(timeline, FieldOptions(graph = graph)))
        val model =
            timelineModel(
                fields = fields,
                window = 0L..30L,
                isMergingEqualValues = true,
                region = ENGLISH_UTC,
            )
        val blocks = blocksOf(model.rows.single(), model.window, timeline.style)

        assertEquals(listOf(null, 4f, null, 4f), blocks.map { it.lineWidth })
        assertEquals(colors.fillOf(blocks[1].color, opacity = 10, hasLine = true), blocks[0].color)
        assertEquals(rectOf(x = 2f..197f, y = 7f..93f), blocks[1].rect)
    }

    private fun drawHistory(window: LongRange): List<DrawnShapes.Block> {
        val model = statusHistoryModel(fieldsOf(series, panel = panelOf(history)), window, ENGLISH_UTC)
        return blocksOf(model.rows.single(), model.blockWindow, history.style)
    }

    private fun blocksOf(
        row: TimelineRow,
        window: LongRange,
        style: TimelineStyle,
    ): List<DrawnShapes.Block> {
        val frame = PlotFrame(rectOf(x = 0f..SIZE.width, y = 0f..SIZE.height), window)
        val drawn =
            DrawnShapes.drawn(SIZE) {
                drawTimelineRow(row = row, frame = frame, style = style, text = samplePlotText(), colors = colors)
            }
        return drawn.blocks
    }

    private fun rectOf(
        x: ClosedFloatingPointRange<Float>,
        y: ClosedFloatingPointRange<Float>,
    ) = Rect(left = x.start, top = y.start, right = x.endInclusive, bottom = y.endInclusive)

    private companion object {
        val SIZE = Size(width = 300f, height = 100f)
    }
}
