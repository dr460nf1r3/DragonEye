package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Special.Match
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The states of a timeline. Some cases are ported from public/app/core/components/TimelineChart/utils.test.ts and
 * public/app/core/components/TimelineChart/timeline.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class TimelineRowsTest {
    private val byThreshold =
        FieldOptions(
            unit = "percent",
            color = FieldColor("thresholds", null),
            thresholds = Thresholds(Mode.ABSOLUTE, listOf(Step(null, "green"), Step(80.0, "red"))),
        )

    @Test
    fun `each text is a state until the next one`() {
        val row = rowsOf(textsOf("up", "up", null, "down", "up")).single()

        assertEquals(
            listOf("0..20 up", "30..40 down", "40..50 up"),
            row.spans.map { "${it.start}..${it.end} ${it.value.text}" },
        )
    }

    @Test
    fun `the last state goes to the end if the samples have no fixed step`() {
        val irregular =
            Frame("A", null, listOf(columnOf("Time", Column.Times(listOf(0, 7))), textsOf("up", "down").fields.last()))

        assertEquals(
            100L,
            rowsOf(irregular)
                .single()
                .spans
                .last()
                .end,
        )
    }

    @Test
    fun `keeps equal values apart if the dashboard says so`() {
        assertEquals(4, rowsOf(textsOf("up", "up", null, "down", "up"), isMerging = false).single().spans.size)
    }

    @Test
    fun `each state has its own colour in all rows`() {
        val rows = rowsOf(textsOf("up", "down"), textsOf("down", "lost"))
        val colors = rows.flatMap { it.spans }.associate { it.value.text to it.value.color }

        assertEquals(mapOf("up" to 0, "down" to 1, "lost" to 2).mapValues { ChartColor.Slot(it.value) }, colors)
    }

    @Test
    fun `numbers become the ranges of the thresholds`() {
        val row = rowsOf(seriesOf("cpu", listOf(10.0, 20.0, 90.0)), options = byThreshold).single()

        assertEquals(listOf("< 80%", "80%+"), row.spans.map { it.value.text })
        assertEquals(
            listOf(Severity.OK, Severity.CRITICAL).map { ChartColor.Meaning(it) },
            row.spans.map { it.value.color },
        )
    }

    @Test
    fun `numbers stay numbers without merging`() {
        val rows = rowsOf(seriesOf("cpu", listOf(10.0, 20.0, 90.0)), options = byThreshold, isMerging = false)

        assertEquals(listOf("10%", "20%", "90%"), rows.single().spans.map { it.value.text })
    }

    @Test
    fun `handles only one threshold`() {
        val options = FieldOptions(thresholds = Thresholds(Mode.ABSOLUTE, listOf(Step(null, "black"))))

        assertEquals(listOf("-∞+"), thresholdRanges(options, ENGLISH_UTC).map { it.text })
    }

    @Test
    fun `a missing value is only a state if the dashboard gives it a text`() {
        val texts = textsOf("up", null, "down")

        assertEquals(listOf("up", "down"), statesOf(texts))
        assertEquals(listOf("up", "down"), statesOf(texts, mapped = Match.NAN))
        assertEquals(listOf("up", "Lost", "down"), statesOf(texts, mapped = Match.NULL))
        assertEquals(listOf("up", "Lost", "down"), statesOf(texts, mapped = Match.NULL_OR_NAN))
    }

    @Test
    fun `a value that is not a number is only a state if the dashboard gives it a text`() {
        val numbers = seriesOf("cpu", listOf(0.0, Double.NaN, Double.POSITIVE_INFINITY))

        assertEquals(listOf("0", "∞"), statesOf(numbers))
        assertEquals(listOf("0", "∞"), statesOf(numbers, mapped = Match.NULL))
        assertEquals(listOf("0", "Lost", "∞"), statesOf(numbers, mapped = Match.NAN))
    }

    @Test
    fun `a missing value keeps its text between the ranges of the thresholds`() {
        val numbers = seriesOf("cpu", listOf(10.0, null, 90.0))

        assertEquals(listOf("< 80%", "Lost", "80%+"), statesOf(numbers, mapped = Match.NULL, options = byThreshold))
    }

    @Test
    fun `an outage until now has the text of a missing value`() {
        val stopped = textsOf("up", "up", "up")

        assertEquals(listOf("up", "Lost"), statesOf(stopped, mapped = Match.NULL, window = 0L..90L))
        assertEquals(listOf("up"), statesOf(stopped, window = 0L..90L))
    }

    @Test
    fun `an empty text is a state`() {
        assertEquals(listOf("", "up"), statesOf(textsOf("", "up")))
    }

    @Test
    fun `a second time is the end of the state`() {
        assertEquals(listOf("0..5 down", "60..90 up"), spansOf(eventsOf(0 to 5, 60 to 90)))
    }

    @Test
    fun `a state that ends at the start of the next one or before its own start is still there`() {
        assertEquals(listOf("10..20 down", "20..21 up", "30..31 down"), spansOf(eventsOf(10 to 20, 20 to 20, 30 to 31)))
        assertEquals(listOf("10..15 down", "20..21 up", "30..31 down"), spansOf(eventsOf(10 to 15, 20 to 18, 30 to 31)))
    }

    @Test
    fun `the end of a state ends the one that began in it`() {
        assertEquals(listOf("0..10 down", "10..15 up"), spansOf(eventsOf(0 to 15, 10 to 50)))
    }

    @Test
    fun `a state without an end lasts until the next one`() {
        assertEquals(listOf("0..40 down", "40..100 up"), spansOf(eventsOf(0 to null, 40 to null)))
    }

    @Test
    fun `the ends of regular states are not taken for the step of a query`() {
        assertEquals(listOf("0..10 down", "20..60 up"), spansOf(eventsOf(0 to 10, 20 to 60)))
    }

    @Test
    fun `a state lasts over missing values if the dashboard connects them`() {
        val texts = textsOf("up", null, "up", null, null, "up", null)

        assertEquals(listOf("0..10 up", "20..30 up", "50..60 up"), spansOf(texts))
        assertEquals(listOf("0..60 up"), spansOf(texts, GraphStyle(gaps = Gaps.Connected)))
        assertEquals(listOf("0..30 up", "50..60 up"), spansOf(texts, GraphStyle(gaps = Gaps.ConnectedBelow(21))))
    }

    @Test
    fun `the dashboard decides after which time a sample is missing`() {
        val irregular =
            Frame("A", null, listOf(columnOf("Time", Column.Times(listOf(0, 7, 60))), textsOf("a", "b", "c").fields[1]))

        assertEquals(listOf("0..7 a", "7..60 b", "60..100 c"), spansOf(irregular))
        assertEquals(
            listOf("0..7 a", "7..27 b", "60..80 c"),
            spansOf(irregular, GraphStyle(longestStepMilliseconds = 20)),
        )
        assertEquals(
            listOf("0..10 up", "10..20 down", "20..30 up"),
            spansOf(textsOf("up", "down", "up"), GraphStyle(longestStepMilliseconds = 0)),
        )
    }

    private fun spansOf(
        frame: Frame,
        style: GraphStyle? = null,
    ): List<String> =
        rowsOf(frame, options = FieldOptions(graph = style)).single().spans.map {
            "${it.start}..${it.end} ${it.value.text}"
        }

    private fun eventsOf(vararg times: Pair<Int, Int?>) =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    columnOf("start", Column.Times(times.map { it.first.toLong() })),
                    columnOf("end", Column.Times(times.map { it.second?.toLong() })),
                    columnOf("state", Column.Texts(times.indices.map { if (it % 2 == 0) "down" else "up" })),
                ),
        )

    private fun statesOf(
        frame: Frame,
        mapped: Match? = null,
        options: FieldOptions = FieldOptions(),
        window: LongRange = 0L..29L,
    ): List<String> {
        val mappings =
            mapped?.let {
                listOf(ValueMapping.Special(it, ValueMapping.Display(text = "Lost", color = null)))
            }
        return rowsOf(frame, options = options.copy(mappings = mappings), window = window)
            .single()
            .spans
            .map { it.value.text }
    }

    private fun rowsOf(
        vararg frames: Frame,
        options: FieldOptions = FieldOptions(),
        isMerging: Boolean = true,
        window: LongRange = 0L..100L,
    ) = timelineRows(
        fields = fieldsOf(*frames, panel = panelOf(options = options)),
        window = window,
        isMergingEqualValues = isMerging,
        region = ENGLISH_UTC,
    )

    private fun textsOf(vararg texts: String?) =
        Frame(
            refId = "A",
            name = null,
            fields = listOf(timesOf(texts.size), columnOf("state", Column.Texts(texts.toList()))),
        )
}
