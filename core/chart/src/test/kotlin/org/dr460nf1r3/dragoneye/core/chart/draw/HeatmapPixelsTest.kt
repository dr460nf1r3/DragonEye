package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.heatmapOf
import org.dr460nf1r3.dragoneye.core.chart.data.timesOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Axis
import org.junit.Assert.assertEquals
import org.junit.Test

private const val LOW = 'l'
private const val HIGH = 'h'
private const val NONE = '.'

/** Two columns with two buckets. The counts are 1 and 0 at first, and then 1 and 9. */
class HeatmapPixelsTest {
    private val colors = mapOf(Color.Blue to LOW, Color.Red to HIGH, Color.Transparent to NONE)
    private val palette = listOf(Color.Blue, Color.Red)

    @Test
    fun `the first bucket is at the bottom, and an empty one has no colour`() {
        assertEquals(listOf(".h", ".h", "ll", "ll"), linesOf(modelOf(HeatmapContent()), height = 4))
    }

    @Test
    fun `a reversed axis has the first bucket at the top`() {
        val reversed = modelOf(HeatmapContent(axis = Axis(isReversed = true)))

        assertEquals(listOf("ll", "ll", ".h", ".h"), linesOf(reversed, height = 4))
    }

    @Test
    fun `the gap is between the cells, but it keeps most of a low cell`() {
        val high = linesOf(modelOf(HeatmapContent()), height = 20, gap = 2f)

        assertEquals(listOf("..") + List(8) { ".h" } + listOf("..", "..") + List(8) { "ll" } + "..", high)
        assertEquals(listOf(".h", "ll"), linesOf(modelOf(HeatmapContent()), height = 2, gap = 25f))
    }

    @Test
    fun `a cell has a pixel also if there are more buckets than pixels`() {
        assertEquals(listOf("lh"), linesOf(modelOf(HeatmapContent()), height = 1))
    }

    private fun linesOf(
        model: HeatmapModel,
        height: Int,
        gap: Float = 0f,
    ): List<String> {
        val names = colors.mapKeys { (color, _) -> color.toArgb() }.withDefault { NONE }
        return heatmapPixels(model = model, palette = palette, height = height, gap = gap)
            .toList()
            .chunked(model.columns.size)
            .map { line -> line.joinToString("") { "${names.getValue(it)}" } }
    }

    private fun modelOf(content: HeatmapContent): HeatmapModel {
        val counts = mapOf("1" to listOf(1.0, 1.0), "2" to listOf(0.0, 9.0))
        val buckets =
            counts.map { (limit, values) ->
                columnOf(limit, Column.Numbers(values)).copy(labels = mapOf("le" to limit), displayName = limit)
            }
        val frame =
            Frame(refId = "A", name = null, fields = listOf(timesOf(2)) + buckets, type = Frame.Type.HEATMAP_ROWS)
        return checkNotNull(
            heatmapOf(fields = fieldsOf(frame), content = content, window = null, region = ENGLISH_UTC).model,
        )
    }
}
