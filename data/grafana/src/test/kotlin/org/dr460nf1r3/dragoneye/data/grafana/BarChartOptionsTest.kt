package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.junit.Assert.assertEquals
import org.junit.Test

class BarChartOptionsTest {
    private val legend = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())

    @Test
    fun `reads the options of a bar chart`() {
        val options =
            """
            {"xField": "product", "orientation": "horizontal", "stacking": "percent", "groupWidth": 0.6, "barWidth": 0.8,
              "barRadius": 0.25, "showValue": "always", "colorByField": "state", "xTickLabelSpacing": -100,
              "xTickLabelRotation": 45, "xTickLabelMaxLength": 12, "legend": {"displayMode": "table"}}
            """.trimIndent()
        val expected =
            BarChartContent(
                legend = legend.copy(isTable = true),
                category = "product",
                orientation = Orientation.HORIZONTAL,
                stacking = Mode.PERCENT,
                groupWidth = 0.6,
                barWidth = 0.8,
                radius = 0.25,
                valueVisibility = ValueVisibility.ALWAYS,
                colorField = "state",
                longestLabel = 12,
                labelDistance = -100,
            )

        assertEquals(expected, parse(options))
    }

    @Test
    fun `a bar chart without options has the defaults of Grafana`() {
        assertEquals(BarChartContent(legend), parse("{}"))
        assertEquals(BarChartContent(legend), parse("""{"xField": "", "orientation": "auto", "stacking": "none"}"""))
    }

    @Test
    fun `a label without an angle is not cut`() {
        assertEquals(null, parse("""{"xTickLabelRotation": 0, "xTickLabelMaxLength": 12}""").longestLabel)
        assertEquals(null, parse("""{"xTickLabelRotation": 45, "xTickLabelMaxLength": 0}""").longestLabel)
    }

    @Test
    fun `a width stays between nothing and all`() {
        val bars = parse("""{"groupWidth": 7, "barWidth": -1, "barRadius": 3}""")

        assertEquals(listOf(1.0, 0.0, 0.5), listOf(bars.groupWidth, bars.barWidth, bars.radius))
    }

    private fun parse(options: String) =
        PanelContentParser.parse(json("""{"type": "barchart", "options": $options}""")).cast<BarChartContent>()
}
