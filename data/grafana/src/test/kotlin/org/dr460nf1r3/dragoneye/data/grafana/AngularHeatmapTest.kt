package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Buckets
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ported from public/app/plugins/panel/heatmap/migrations.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class AngularHeatmapTest {
    @Test
    fun `simple heatmap`() {
        val panel =
            """
            {"type": "heatmap", "cards": {"cardPadding": 2, "cardRound": 10},
              "color": {"mode": "spectrum", "cardColor": "#b4ff00", "colorScale": "sqrt", "exponent": 0.5,
                "colorScheme": "interpolateBuGn", "min": 100, "max": 5},
              "legend": {"show": true}, "dataFormat": "timeseries", "yBucketBound": "auto", "reverseYBuckets": false,
              "yAxis": {"show": true, "format": "short", "decimals": 6, "logBase": 2, "splitFactor": 3, "min": 7,
                "max": 22, "width": "400"},
              "xBucketSize": null, "xBucketNumber": 100, "yBucketSize": null, "yBucketNumber": 20,
              "hideZeroBuckets": true}
            """.trimIndent()

        assertEquals(
            HeatmapContent(
                calculation =
                    HeatmapContent.Calculation(
                        time = Buckets(value = "100", isCount = true),
                        values = Buckets(value = "3", isCount = true),
                        scale = Scale.Logarithmic(2),
                    ),
                axis =
                    HeatmapContent.Axis(
                        unit = "short",
                        decimals = 6,
                        min = 7.0,
                        max = 22.0,
                        placement = Placement.LEFT,
                    ),
                colors =
                    HeatmapContent.Colors(scheme = "BuGn", steps = 128, min = 5.0, max = 100.0, isReversed = true),
                cellGap = 2,
                hasLegend = true,
            ),
            parse(panel),
        )
    }

    @Test
    fun `null options`() {
        assertEquals(
            HeatmapContent(
                calculation = HeatmapContent.Calculation(),
                axis = HeatmapContent.Axis(placement = Placement.LEFT),
                colors = HeatmapContent.Colors(steps = 128),
                cellGap = 2,
                hasLegend = false,
            ),
            parse("""{"options": null}"""),
        )
    }

    @Test
    fun `cell padding defaults`() {
        assertEquals(1, parse("""{"cards": {"cardPadding": 0}}""").cellGap)
        assertEquals(2, parse("{}").cellGap)
    }

    @Test
    fun `buckets of the data source stay, and their name gives the side`() {
        val heatmap = parse("""{"dataFormat": "tsbuckets", "yBucketBound": "lower", "yAxis": {"show": false}}""")

        assertNull(heatmap.calculation)
        assertEquals(Side.UPPER, heatmap.rows.side)
        assertEquals(Placement.HIDDEN, heatmap.axis.placement)
    }

    @Test
    fun `a size comes before a number, and the vertical number needs the horizontal one`() {
        val sizes = parse("""{"xBucketSize": "1m", "xBucketNumber": 9, "yBucketSize": 5, "yBucketNumber": 8}""")
        assertEquals(HeatmapContent.Calculation(time = Buckets("1m"), values = Buckets("5")), sizes.calculation)

        val numbers = parse("""{"xBucketNumber": 9, "yBucketNumber": 8}""")
        assertEquals(Buckets(value = "8", isCount = true), numbers.calculation?.values)

        assertEquals(HeatmapContent.Calculation(), parse("""{"yBucketNumber": 8}""").calculation)
    }

    @Test
    fun `an opacity uses the colour of the cards`() {
        assertEquals("#b4ff00", parse("""{"color": {"mode": "opacity", "cardColor": "#b4ff00"}}""").colors.fill)
    }

    private fun parse(panel: String) = requireNotNull(distributionOf("heatmap", json(panel))) as HeatmapContent
}
