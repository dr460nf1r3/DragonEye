package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text.Format
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale

class ChartDescriptionTest {
    private val memory = dataOf(seriesOf("web", listOf(2048.0, 1024.0, null)), seriesOf("db", listOf(512.0)))
    private val bytes = FieldOptions(unit = "bytes")

    @Test
    fun `has the last, lowest and highest value of each series`() {
        assertEquals(
            ChartDescription(
                title = "Memory",
                series =
                    listOf(
                        ChartDescription.Series(name = "web", last = "1 KiB", lowest = "1 KiB", highest = "2 KiB"),
                        ChartDescription.Series(name = "db", last = "512 B", lowest = null, highest = null),
                    ),
            ),
            chartDescription(
                panel = panelOf(options = bytes, title = "Memory"),
                data = memory,
                locale = Locale.ENGLISH,
                zone = ZoneOffset.UTC,
            ),
        )
    }

    @Test
    fun `a gauge says the value that it shows`() {
        val gauge =
            PanelContent.Gauge(
                reduce = reduceWith(Calculation.Standard.MAX),
                orientation = Orientation.AUTO,
                hasThresholdMarkers = true,
                hasThresholdLabels = false,
            )

        val values =
            chartDescription(
                panel = panelOf(gauge, bytes),
                data = memory,
                locale = Locale.ENGLISH,
                zone = ZoneOffset.UTC,
            ).series

        assertEquals(listOf("2 KiB", "512 B"), values.map { it.last })
    }

    @Test
    fun `a text panel has nothing to add`() {
        val text = panelOf(PanelContent.Text(Format.MARKDOWN, "# Hi"))

        assertEquals(
            emptyList<ChartDescription.Series>(),
            chartDescription(panel = text, data = memory, locale = Locale.US, zone = ZoneOffset.UTC).series,
        )
    }
}
