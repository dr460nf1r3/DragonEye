package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.junit.Assert.assertEquals
import org.junit.Test

class TrendOptionsTest {
    @Test
    fun `reads the field of the x axis and the legend`() {
        val options = """{"xField": "rpm", "legend": {"displayMode": "table", "calcs": ["max"]}}"""
        val legend =
            LegendOptions(isVisible = true, isTable = true, calculations = listOf(Calculation.Standard.MAX))

        assertEquals(TrendContent(legend, xField = "rpm"), parse(options))
    }

    @Test
    fun `without a field the panel chooses it`() {
        listOf("{}", """{"xField": ""}""").forEach { options -> assertEquals(options, null, parse(options).xField) }
    }

    private fun parse(options: String) =
        PanelContentParser.parse(json("""{"type": "trend", "options": $options}""")) as TrendContent
}
