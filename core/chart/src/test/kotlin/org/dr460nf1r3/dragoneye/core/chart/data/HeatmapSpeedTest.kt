package org.dr460nf1r3.dragoneye.core.chart.data

import androidx.compose.material3.lightColorScheme
import org.dr460nf1r3.dragoneye.core.chart.draw.heatmapPixels
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.heatmapPalette
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.testing.fakes.cpuTimeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class HeatmapSpeedTest {
    private val content = HeatmapContent()

    @Test
    fun `the cells of the largest heatmap are ready in a short time`() {
        val fields = fieldsOf(bucketsOf(columns = 2_000, buckets = 100))

        val time = cpuTimeOf { assertEquals(2_000, modelOf(fields).columns.size) }

        assertTrue("$time", time < 5.seconds)
    }

    @Test
    fun `250 columns with 160 buckets are drawn without a visible stop`() {
        val model = modelOf(fieldsOf(bucketsOf(columns = 250, buckets = 160)))
        val palette = ChartColors(lightColorScheme()).heatmapPalette(content.colors)
        repeat(10) { heatmapPixels(model = model, palette = palette, height = 1_200, gap = 3f) }

        val time = cpuTimeOf { heatmapPixels(model = model, palette = palette, height = 1_200, gap = 3f) }

        assertTrue("$time", time < 100.milliseconds)
    }

    private fun modelOf(fields: List<PanelField>) =
        checkNotNull(heatmapOf(fields = fields, content = content, window = null, region = ENGLISH_UTC).model)

    private fun bucketsOf(
        columns: Int,
        buckets: Int,
    ) = Frame(
        refId = "A",
        name = null,
        fields =
            listOf(timesOf(columns)) +
                (1..buckets).map { limit ->
                    columnOf("$limit", Column.Numbers(List(columns) { ((it + 1L) * limit % 97 + 1).toDouble() }))
                        .copy(labels = mapOf("le" to "$limit"))
                },
        type = Frame.Type.HEATMAP_ROWS,
    )
}
