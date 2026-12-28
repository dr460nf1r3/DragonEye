package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Legend
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class PieChartOptionsTest {
    private val lastValue =
        ReduceOptions(
            calculation = Calculation.Standard.LAST_NOT_NULL,
            isShowingAllValues = false,
            limit = null,
            fields = null,
        )

    @Test
    fun `reads the options of a pie chart`() {
        val options =
            """
            {"pieType": "donut", "sort": "asc", "displayLabels": ["percent", "name", "other"],
              "reduceOptions": {"calcs": ["sum"], "values": true, "limit": 4},
              "legend": {"showLegend": true, "values": ["value", "percent"], "limit": 3}}
            """.trimIndent()
        val expected =
            PieChartContent(
                reduce = lastValue.copy(calculation = Calculation.Standard.SUM, isShowingAllValues = true, limit = 4),
                isDonut = true,
                order = Order.ASCENDING,
                labels = setOf(Part.NAME, Part.PERCENT),
                legend = Legend(parts = setOf(Part.VALUE, Part.PERCENT), limit = 3),
            )

        assertEquals(expected, parse(options))
    }

    @Test
    fun `a pie chart without options has the defaults of Grafana`() {
        assertEquals(PieChartContent(lastValue, legend = Legend(parts = setOf(Part.PERCENT))), parse("{}"))
        assertEquals(PieChartContent(lastValue, legend = Legend(parts = emptySet())), parse("""{"legend": {}}"""))
        assertEquals(Order.NONE, pie("""{"sort": "none"}""").order)
        assertEquals(Order.DESCENDING, pie("""{"sort": "desc"}""").order)
    }

    @Test
    fun `reads a hidden legend`() {
        listOf("""{"showLegend": false}""", """{"displayMode": "hidden", "showLegend": true}""").forEach { legend ->
            assertEquals(legend, false, pie("""{"legend": $legend}""").legend.isVisible)
        }
    }

    @Test
    fun `a pie chart with an unknown calculation is not supported`() {
        val expected = PanelContent.Unsupported("piechart (smoke)", Reason.UNKNOWN_CALCULATION)

        assertEquals(expected, parse("""{"reduceOptions": {"calcs": ["smoke"]}}"""))
    }

    private fun pie(options: String) = parse(options).cast<PieChartContent>()

    private fun parse(options: String) = PanelContentParser.parse(json("""{"type": "piechart", "options": $options}"""))
}
