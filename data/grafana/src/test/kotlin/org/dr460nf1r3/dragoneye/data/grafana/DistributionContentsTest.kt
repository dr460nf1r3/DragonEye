package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class DistributionContentsTest {
    private val legend = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())

    @Test
    fun `reads the options of a histogram`() {
        val options =
            """
            {"bucketCount": 12, "bucketSize": 0.5, "bucketOffset": 0.25, "combine": true,
              "legend": {"showLegend": false, "displayMode": "list"}}
            """.trimIndent()

        assertEquals(
            HistogramContent(
                legend = legend.copy(isVisible = false),
                bucketCount = 12,
                bucketSize = 0.5,
                bucketOffset = 0.25,
                isCombined = true,
            ),
            parse(options),
        )
    }

    @Test
    fun `a histogram without options has the defaults of Grafana`() {
        assertEquals(
            HistogramContent(
                legend = legend,
                bucketCount = 30,
                bucketSize = null,
                bucketOffset = 0.0,
                isCombined = false,
            ),
            parse("{}"),
        )
    }

    @Test
    fun `without a count or a size above zero the values decide the buckets`() {
        assertEquals(parse("{}"), parse("""{"bucketCount": 0, "bucketSize": -2, "bucketOffset": null}"""))
    }

    private fun parse(options: String) = distributionOf("histogram", json("""{"options": $options}"""))
}
