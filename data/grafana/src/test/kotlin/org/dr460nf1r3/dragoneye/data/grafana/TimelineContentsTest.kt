package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineContentsTest {
    private val legend = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())

    @Test
    fun `reads the options of a status history`() {
        val options =
            """
            {"colWidth": 0.5, "rowHeight": 0.7, "showValue": "never", "perPage": 5,
              "legend": {"showLegend": false, "displayMode": "list"}}
            """.trimIndent()

        assertEquals(
            StatusHistoryContent(
                legend = legend.copy(isVisible = false),
                columnWidth = 0.5,
                rowHeight = 0.7,
                valueVisibility = ValueVisibility.NEVER,
                rowsPerPage = 5,
            ),
            parse(type = "status-history", options = options),
        )
    }

    @Test
    fun `a status history without options has the defaults of Grafana`() {
        assertEquals(
            StatusHistoryContent(
                legend = legend,
                columnWidth = 0.9,
                rowHeight = 0.9,
                valueVisibility = ValueVisibility.AUTO,
                rowsPerPage = null,
            ),
            parse(type = "status-history", options = "{}"),
        )
    }

    @Test
    fun `a share is never more than the space, and a page has at least one row`() {
        val history =
            parse(
                type = "status-history",
                options = """{"colWidth": 3, "rowHeight": -1, "perPage": 0}""",
            ) as StatusHistoryContent

        assertEquals(listOf(1.0, 0.0), listOf(history.columnWidth, history.rowHeight))
        assertEquals(null, history.rowsPerPage)
    }

    @Test
    fun `reads the pages of a state timeline`() {
        val timelines = listOf("""{"perPage": 20}""", "{}").map { parse(type = "state-timeline", options = it) }

        assertEquals(listOf(20, null), timelines.map { (it as PanelContent.StateTimeline).rowsPerPage })
    }

    private fun parse(
        type: String,
        options: String,
    ): PanelContent = PanelContentParser.parse(json("""{"type": "$type", "options": $options}"""))
}
