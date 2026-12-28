package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.data.timesOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text.Format
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.junit.Assert.assertEquals
import org.junit.Test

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
                        ChartDescription.Series(name = "db", last = "512 B"),
                    ),
            ),
            described(
                panel = panelOf(options = bytes, title = "Memory"),
                data = memory,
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
            described(
                panel = panelOf(gauge, bytes),
                data = memory,
            ).series

        assertEquals(listOf("2 KiB", "512 B"), values.map { it.last })
    }

    @Test
    fun `a text panel has nothing to add`() {
        val text = panelOf(PanelContent.Text(Format.MARKDOWN, "# Hi"))

        assertEquals(emptyList<ChartDescription.Series>(), described(text, memory).series)
    }

    @Test
    fun `a timeline says the last state, since when, and the newest changes`() {
        val series = statesOf("a", "a", "b", "c", "a", "b", "c").single()

        assertEquals("c", series.last)
        assertEquals(
            ChartDescription
                .Course(since = "12:00", earlier = states("b" to "10:00", "a" to "08:00", "c" to "06:00"), 2),
            series.course,
        )
    }

    @Test
    fun `a timeline with one state has no changes`() {
        val course = ChartDescription.Course(since = null, earlier = emptyList(), more = 0)

        assertEquals(course, statesOf("a", "a", "a").single().course)
    }

    @Test
    fun `the time without data is a state of its own`() {
        val series = statesOf("a", null, "a", null).single()

        assertEquals("", series.last)
        val earlier = states("a" to "04:00", "" to "02:00", "a" to "00:00")
        assertEquals(ChartDescription.Course(since = "06:00", earlier = earlier, more = 0), series.course)
    }

    @Test
    fun `a change on another day has its date`() {
        val series = statesOf("a", "b", window = 0..2 * DAY).single()

        assertEquals("01/01 02:00", series.course?.since)
    }

    private fun described(
        panel: Panel,
        data: PanelData,
        window: LongRange? = null,
    ) = chartDescription(
        panel = panel,
        fields = panelFields(panel, data, ENGLISH_UTC),
        region = ENGLISH_UTC,
        window = window,
    )

    private fun states(vararg states: Pair<String, String>) =
        states.map { (text, from) -> ChartDescription.State(text, from) }

    // One state every two hours, up to one step after the last one.
    private fun statesOf(
        vararg states: String?,
        window: LongRange = 0..states.size * STEP,
    ): List<ChartDescription.Series> {
        val fields = listOf(timesOf(states.size, STEP), columnOf("job", Column.Texts(states.toList())))
        val data = dataOf(Frame(refId = "A", name = null, fields = fields))
        return described(panel = panelOf(SAMPLE_TIMELINE), data = data, window = window)
            .series
    }

    private companion object {
        const val STEP = 7_200_000L
        const val DAY = 86_400_000L
    }
}
