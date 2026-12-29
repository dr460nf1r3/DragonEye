package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Buckets
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeatmapContentsTest {
    @Test
    fun `without options a heatmap has the defaults of Grafana`() {
        val heatmap = parse("""{"calculate": false}""")

        assertNull(heatmap.calculation)
        assertEquals(
            HeatmapContent.Colors(scheme = "Oranges", fill = null, exponent = 0.5, steps = 64),
            heatmap.colors,
        )
        assertEquals(HeatmapContent.Shown(above = 1e-9, below = null), heatmap.shown)
        assertEquals(1, heatmap.cellGap)
        assertEquals(true, heatmap.hasLegend)
    }

    @Test
    fun `reads the buckets that Grafana calculates`() {
        val options =
            """
            {"calculate": true, "calculation": {
              "xBuckets": {"mode": "size", "value": "5m"},
              "yBuckets": {"mode": "count", "value": "3", "scale": {"type": "log", "log": 10}}}}
            """.trimIndent()

        assertEquals(
            HeatmapContent.Calculation(
                time = Buckets(value = "5m", isCount = false),
                values = Buckets(value = "3", isCount = true),
                scale = Scale.Logarithmic(10),
            ),
            parse(options).calculation,
        )
        assertEquals(HeatmapContent.Calculation(), parse("""{"calculate": true}""").calculation)
    }

    @Test
    fun `reads the buckets of the data source`() {
        val options =
            """
            {"rowsFrame": {"layout": "ge", "value": "Requests", "yBucketScale": {"type": "symlog", "log": 2,
              "linearThreshold": 0.5}}, "filterValues": {"le": 2, "ge": 90},
              "cellValues": {"unit": "reqps", "decimals": 1}}
            """.trimIndent()

        val heatmap = parse(options)

        assertEquals(
            HeatmapContent.Rows(
                side = Side.LOWER,
                scale = Scale.SymmetricLogarithmic(base = 2, linearThreshold = 0.5),
                valueName = "Requests",
            ),
            heatmap.rows,
        )
        assertEquals(HeatmapContent.Shown(above = 2.0, below = 90.0, unit = "reqps", decimals = 1), heatmap.shown)
        assertEquals(
            listOf(Side.UPPER, Side.MIDDLE, Side.AUTO),
            listOf("le", "unknown", "auto").map { parse("""{"rowsFrame": {"layout": "$it"}}""").rows.side },
        )
    }

    @Test
    fun `a filter that the user cleared hides no cell`() {
        assertNull(parse("""{"filterValues": {"le": null}}""").shown.above)
    }

    @Test
    fun `reads the axis and the colours`() {
        val options =
            """
            {"yAxis": {"unit": "s", "decimals": 2, "min": 0.1, "max": 10, "reverse": true, "axisPlacement": "right"},
              "color": {"mode": "opacity", "fill": "#4080ff", "scale": "exponential", "exponent": 0.3, "steps": 500,
              "min": 1, "max": 50, "reverse": true, "scheme": "Blues"},
              "cellGap": 40, "legend": {"show": false}}
            """.trimIndent()

        val heatmap = parse(options)

        assertEquals(
            HeatmapContent.Axis(
                unit = "s",
                decimals = 2,
                min = 0.1,
                max = 10.0,
                isReversed = true,
                placement = Placement.RIGHT,
            ),
            heatmap.axis,
        )
        assertEquals(
            HeatmapContent.Colors(
                scheme = "Blues",
                fill = "#4080ff",
                exponent = 0.3,
                steps = 128,
                min = 1.0,
                max = 50.0,
                isReversed = true,
            ),
            heatmap.colors,
        )
        assertEquals(25, heatmap.cellGap)
        assertEquals(false, heatmap.hasLegend)
    }

    @Test
    fun `an opacity can grow evenly, and a scheme has no colour of its own`() {
        assertNull(parse("""{"color": {"mode": "opacity", "scale": "linear", "exponent": 0.5}}""").colors.exponent)
        assertNull(parse("""{"color": {"mode": "scheme", "fill": "red"}}""").colors.fill)
    }

    private fun parse(options: String) =
        requireNotNull(distributionOf("heatmap", json("""{"options": $options}"""))) as HeatmapContent
}
