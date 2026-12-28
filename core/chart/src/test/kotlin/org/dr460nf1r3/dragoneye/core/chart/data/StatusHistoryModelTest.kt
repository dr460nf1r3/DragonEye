package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.format.rampStyleOf
import org.dr460nf1r3.dragoneye.core.chart.panel.TimelinePage
import org.dr460nf1r3.dragoneye.core.chart.panel.firstPage
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The samples of a status history, with the upstream cases of the colours.
 * Ported from public/app/plugins/panel/status-history/colors.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class StatusHistoryModelTest {
    private val byThreshold =
        FieldOptions(
            color = FieldColor("thresholds", null),
            thresholds = Thresholds(Mode.ABSOLUTE, listOf(Step(null, "green"), Step(1.0, "yellow"), Step(2.0, "red"))),
        )

    @Test
    fun `the time axis has space for half of a sample on both sides`() {
        val model = modelOf(seriesOf("up", listOf(1.0, 1.0, 0.0)), window = 0L..20L)

        assertEquals(-5L..25L, model.window)
        assertEquals(10L, model.step)
        assertEquals(
            listOf(0L..10L, 10L..20L, 20L..30L),
            model.rows
                .single()
                .spans
                .map { it.start..it.end },
        )
    }

    @Test
    fun `the smallest distance of a series is the step, but not the one between two series`() {
        val late = timesOf(3).run { copy(column = Column.Times(listOf(3, 13, 23))) }
        val other = Frame("B", null, listOf(late, columnOf("b", Column.Numbers(listOf(1.0, 1.0, 1.0)))))
        val holes = Frame("A", null, listOf(timesOf(0).copy(column = Column.Times(listOf(0, 30, 40))), numbers(3)))

        assertEquals(10L, modelOf(holes, other).step)
    }

    @Test
    fun `the text for a missing value is not in the time without samples`() {
        val sparse = Frame("A", null, listOf(timesOf(0).copy(column = Column.Times(listOf(0, 10, 40))), numbers(3)))

        val row = modelOf(sparse, options = FieldOptions(noValue = "none"), window = 0L..60L).rows.single()

        assertEquals(listOf(0L, 10L, 40L), row.spans.map { it.start })
    }

    @Test
    fun `the series with the shortest step decides the step of all`() {
        val slow = seriesOf("slow", listOf(1.0, 1.0), step = 30)

        assertEquals(10L, modelOf(slow, seriesOf("fast", listOf(1.0, 1.0, 1.0))).step)
    }

    @Test
    fun `a single sample has a tenth of the time`() {
        val model = modelOf(seriesOf("up", listOf(1.0)), window = 0L..100L)

        assertEquals(10L, model.step)
        assertEquals(
            listOf(0L),
            model.rows
                .single()
                .spans
                .map { it.start },
        )
    }

    @Test
    fun `a value has the colour and the text of its mapping`() {
        val mappings =
            listOf(
                ValueMapping.Exact("1", ValueMapping.Display(text = "OK", color = "green")),
                ValueMapping.Exact("2", ValueMapping.Display(text = "Warning", color = "yellow")),
                ValueMapping.Exact("3", ValueMapping.Display(text = "Critical", color = "red")),
            )

        assertGetsWorse(
            texts = listOf("OK", "Warning", "Critical"),
            states = statesOf(listOf(1.0, 2.0, 3.0), FieldOptions(mappings = mappings)),
        )
    }

    @Test
    fun `a value has the colour of its threshold, and keeps its number`() {
        assertGetsWorse(texts = listOf("0", "1", "2"), states = statesOf(listOf(0.0, 1.0, 2.0), byThreshold))
    }

    @Test
    fun `the legend has the ranges of the thresholds, unless a mapping gives the values a text`() {
        val mapping = ValueMapping.Exact("0", ValueMapping.Display(text = "Idle", color = null))

        assertEquals(listOf("< 1", "1+", "2+"), legendOf(byThreshold))
        assertEquals(listOf("Idle", "2"), legendOf(byThreshold.copy(mappings = listOf(mapping))))
    }

    @Test
    fun `the legend has each state once, and none for the colours of a ramp`() {
        val ramp = FieldOptions(color = FieldColor("continuous-GrYlRd", null))

        assertEquals(listOf("0", "2"), legendOf(FieldOptions(color = FieldColor("palette-classic", null))))
        assertTrue(rampStyleOf("continuous-GrYlRd") != null)
        assertEquals(emptyList<String>(), legendOf(ramp))
    }

    @Test
    fun `counts the samples of the longest row in the window`() {
        val series = seriesOf("a", List(9) { 1.0 })

        assertEquals(9, samplesInRow(fieldsOf(seriesOf("b", listOf(1.0)), series), window = null))
        assertEquals(3, samplesInRow(fieldsOf(series), window = 10L..35L))
    }

    @Test
    fun `a page has the first rows`() {
        val model = modelOf(*Array(5) { seriesOf("row $it", listOf(1.0, 2.0)) })

        val pages = listOf(2, 5, null).associateWith { model.firstPage(it, SAMPLE_LEGEND, ENGLISH_UTC) }

        assertEquals(
            listOf("row 0", "row 1"),
            rowsOf(pages.getValue(2)),
        )
        assertEquals(listOf(3, 0, 0), pages.values.map { it.rowsAfter(it.model.rows.size) })
        assertEquals(model, pages.getValue(null).model)
        assertEquals(1, pages.getValue(2).legend.count { it.name == "2" })
        assertEquals(emptyList<Any>(), model.firstPage(2, SAMPLE_LEGEND.copy(isVisible = false), ENGLISH_UTC).legend)
    }

    private fun rowsOf(page: TimelinePage) = page.model.rows.map { it.field.name }

    private fun assertGetsWorse(
        texts: List<String>,
        states: List<TimelineState>,
    ) {
        assertEquals(texts, states.map { it.text })
        assertEquals(meanings(Severity.OK, Severity.WARNING, Severity.CRITICAL), states.map { it.color })
    }

    private fun legendOf(options: FieldOptions): List<String> =
        legendStates(modelOf(seriesOf("up", listOf(0.0, 2.0, 0.0)), options = options).rows, ENGLISH_UTC)
            .map { it.text }

    private fun statesOf(
        values: List<Double?>,
        options: FieldOptions,
    ): List<TimelineState> =
        modelOf(seriesOf("up", values), options = options)
            .rows
            .single()
            .spans
            .map { it.value }

    private fun meanings(vararg severities: Severity) = severities.map { ChartColor.Meaning(it) }

    private fun numbers(size: Int) = columnOf("a", Column.Numbers(List(size) { 1.0 }))

    private fun modelOf(
        vararg frames: Frame,
        options: FieldOptions = FieldOptions(),
        window: LongRange? = null,
    ) = statusHistoryModel(fieldsOf(*frames, panel = panelOf(options = options)), window, ENGLISH_UTC)
}
