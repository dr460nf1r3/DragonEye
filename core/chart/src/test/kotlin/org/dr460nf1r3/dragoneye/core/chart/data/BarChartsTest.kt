package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.WatchedList
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult.Unusable
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.Slot
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE
private const val DAY = 24 * HOUR

/**
 * The bars of a result. Some cases are ported from public/app/plugins/panel/barchart/utils.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class BarChartsTest {
    private val content = BarChartContent(NO_LEGEND)
    private val products =
        table("product" to texts("apple", "pear"), "units" to numbers(14.0, 19.0), "returned" to numbers(2.0, 1.0))

    @Test
    fun `without rows there is no data`() {
        assertEquals(Unusable.NO_DATA, result())
        assertEquals(Unusable.NO_DATA, result(table("a" to texts(), "b" to numbers())))
    }

    @Test
    fun `joined frames without a time have no data`() {
        val frames = List(2) { table("Time" to Column.Times(listOf(null, null)), "b$it" to numbers(1.0, 2.0)) }

        assertEquals(Unusable.NO_DATA, result(*frames.toTypedArray()))
    }

    @Test
    fun `without a text or a time there are no categories`() {
        assertEquals(Unusable.NO_CATEGORIES, result(table("a" to numbers(1.0), "b" to numbers(2.0))))
    }

    @Test
    fun `without a number there are no bars`() {
        assertEquals(Unusable.NO_NUMBERS, result(table("a" to texts("x"), "b" to texts("y"))))
    }

    @Test
    fun `each text is a category with a bar for each number`() {
        val model = model(products)

        assertEquals(listOf("apple", "pear"), model.names.texts)
        assertEquals(listOf(listOf("14", "2"), listOf("19", "1")), listOf(0, 1).map { model.bars(it).map(Bar::text) })
        assertEquals(listOf(ChartColor.Slot(0), ChartColor.Slot(1)), model.bars(0).map { it.color })
    }

    @Test
    fun `the dashboard names the field with the categories`() {
        val frame = table("id" to numbers(7.0), "name" to texts("a"), "zone" to texts("b"), "load" to numbers(1.0))

        assertEquals(listOf("a"), model(frame).names.texts)
        assertEquals(listOf("b"), model(frame, content.copy(category = "zone")).names.texts)
        val byNumber = model(frame, content.copy(category = "id"))
        assertEquals(listOf("7"), byNumber.names.texts)
        assertEquals(listOf("load"), byNumber.series.map { it.field.name })
        assertEquals(listOf("a"), model(frame, content.copy(category = "gone")).names.texts)
    }

    @Test
    fun `values that are not finite have no bar`() {
        val model =
            model(
                table(
                    "a" to texts("x", "y"),
                    "b" to numbers(Double.NaN, 1.0),
                    "c" to numbers(null, Double.POSITIVE_INFINITY),
                ),
            )

        assertEquals(listOf(0, 1), listOf(0, 1).map { model.bars(it).size })
    }

    @Test
    fun `a hidden field has no bars`() {
        val hidden = FieldRules.Override(Matcher.ByName("units"), FieldOptions(visibility = FieldVisibility(true)))

        assertEquals(listOf("returned"), model(products, overrides = listOf(hidden)).series.map { it.field.name })
    }

    @Test
    fun `frames with times become one, where each time is a category`() {
        val first = seriesOf("in", listOf(1.0, 2.0), step = DAY)
        val second =
            table("Time" to Column.Times(listOf(DAY, 2 * DAY)), "out" to numbers(5.0, 6.0))

        val model = model(first, second)

        assertEquals(listOf("01/01", "01/02", "01/03"), model.names.labels)
        assertEquals("1970-01-03 00:00:00", model.names.texts.last())
        assertEquals(listOf(listOf("1"), listOf("2", "5"), listOf("6")), (0..2).map { model.bars(it).map(Bar::text) })
    }

    /** The cases of join() in joinDataFrames.ts. */
    @Test
    fun `a time that is there two times is two categories only if all frames have the same times`() {
        val times = Column.Times(listOf(DAY, 0L, DAY))
        val first = table("Time" to times, "in" to numbers(1.0, 2.0, 3.0))
        val same = table("Time" to times, "out" to numbers(4.0, 5.0, 6.0))
        val other = table("Time" to Column.Times(listOf(0L)), "out" to numbers(5.0))

        assertEquals(listOf(listOf("2", "5"), listOf("1", "4"), listOf("3", "6")), textsOf(model(first, same)))
        assertEquals(listOf(listOf("2", "5"), listOf("3")), textsOf(model(first, other)))
        assertEquals(listOf(listOf("1", "4"), listOf("3", "6")), textsOf(model(first, same, most = 2)))
    }

    @Test
    fun `only the first time of a frame joins it, and another one keeps its values`() {
        val first =
            table(
                "Time" to Column.Times(listOf(0L, DAY)),
                "in" to numbers(1.0, 2.0),
                "end" to Column.Times(listOf(5 * DAY, 6 * DAY)),
            )
        val frames = arrayOf(first, table("Time" to Column.Times(listOf(0L)), "out" to numbers(3.0)))

        assertEquals(listOf(listOf("1", "3"), listOf("2")), textsOf(model(*frames)))
        val ends = result(*frames, content = content.copy(category = "end")).ready()
        assertEquals(listOf("1970-01-06 00:00:00", "1970-01-07 00:00:00"), ends.names.texts)
    }

    private fun textsOf(model: BarChartModel) =
        List(model.names.count) { category -> model.bars(category).map(Bar::text) }

    @Test
    fun `without a time only the first frame has bars`() {
        assertEquals(1, model(table("a" to texts("x"), "b" to numbers(1.0)), products).series.size)
    }

    @Test
    fun `too many texts are cut at the end, and too many times at the start`() {
        val many = List(5) { it.toDouble() }
        val named = model(table("a" to texts("a", "b", "c", "d", "e"), "b" to Column.Numbers(many)), most = 2)
        val timed = model(seriesOf("a", many), most = 2)
        val joined = model(seriesOf("a", many), seriesOf("b", many), most = 2)

        assertEquals(listOf("a", "b") to 3, named.names.texts to named.names.more)
        assertEquals(listOf("0", "1"), listOf(0, 1).map { named.bars(it).single().text })
        assertEquals(listOf("3", "4"), listOf(0, 1).map { timed.bars(it).single().text })
        assertEquals(listOf(listOf("3", "3"), listOf("4", "4")), listOf(0, 1).map { joined.bars(it).map(Bar::text) })
        assertEquals(3, joined.names.more)
    }

    @Test
    fun `a chart has a limit for its categories`() {
        val model =
            model(
                table(
                    "a" to Column.Texts(List(MAX_CATEGORIES + 1) { "$it" }),
                    "b" to Column.Numbers(List(MAX_CATEGORIES + 1) { 1.0 }),
                ),
            )

        assertEquals(MAX_CATEGORIES to 1, model.names.run { count to more })
    }

    @Test
    fun `the label of a time has the parts that change from one bar to the next`() {
        val steps =
            mapOf(
                500L to "00:00:00.500",
                30_000L to "00:00:30",
                MINUTE to "00:01",
                HOUR to "01/01 01:00",
                DAY to "01/02",
                28 * DAY to "1970-01",
                365 * DAY to "1971",
            )

        assertEquals(
            steps.values.toList(),
            steps.keys.map { model(seriesOf("a", listOf(1.0, 2.0), step = it)).names.labels.last() },
        )
    }

    @Test
    fun `a long label is cut and the text is not`() {
        val names =
            model(
                table("a" to texts("verylonglabel1", "abc"), "b" to numbers(1.0, 2.0)),
                content.copy(longestLabel = 5),
            ).names

        assertEquals(listOf("veryl\u2026", "abc"), names.labels)
        assertEquals("verylonglabel1", names.texts.first())
    }

    @Test
    fun `the bars of a group share its width`() {
        val group = model(products, content.copy(groupWidth = 0.8, barWidth = 0.5)).bars(0).map { it.slot }

        assertSlot(start = 0.1, size = 0.2, actual = group[0])
        assertSlot(start = 0.7, size = 0.2, actual = group[1])
    }

    @Test
    fun `a single bar and a stack have the width of a bar`() {
        val single =
            model(table("a" to texts("x"), "b" to numbers(1.0)), content.copy(groupWidth = 0.6, barWidth = 0.8))
        val stack = model(products, content.copy(groupWidth = 0.6, barWidth = 0.8, stacking = Mode.NORMAL))

        assertSlot(start = 0.1, size = 0.8, actual = single.bars(0)[0].slot)
        assertEquals(1, stack.bars(0).distinctBy { it.slot }.size)
        assertSlot(start = 0.1, size = 0.8, actual = stack.bars(0)[1].slot)
    }

    @Test
    fun `only the last part of each stack is an end`() {
        val frame =
            table(
                "a" to texts("x"),
                "b" to numbers(1.0),
                "c" to numbers(-1.0),
                "d" to numbers(2.0),
                "e" to numbers(null),
            )

        assertEquals(
            listOf(false, true, true),
            model(frame, content.copy(stacking = Mode.NORMAL)).bars(0).map { it.isLast },
        )
        assertEquals(listOf(true, true, true), model(frame).bars(0).map { it.isLast })
    }

    @Test
    fun `in percent a bar has its share and the read-out has the value too`() {
        val model = model(products, content.copy(stacking = Mode.PERCENT))

        assertEquals(listOf("87.5%", "12.5%"), model.bars(0).map { it.text })
        assertEquals("14  87.5%", model.readOut(model.series[0], category = 0))
        assertEquals(listOf("0%", "100%"), model.axisLabels().run { listOf(first(), last()) })
    }

    @Test
    fun `the axis starts at zero and has the ends of the stacks`() {
        assertEquals(0.0 to 21.0, model(products).axisBounds())
        assertEquals(0.0 to 20.6, model(products, content.copy(stacking = Mode.NORMAL)).axisBounds())
        assertEquals(10.0 to 19.9, model(products, options = FieldOptions(min = 10.0)).axisBounds())
    }

    @Test
    fun `a bar with a changed sign goes down and keeps its value`() {
        val down = FieldOptions(graph = GraphStyle(transform = GraphStyle.Transform.NEGATIVE_Y))
        val bar =
            model(products, overrides = listOf(FieldRules.Override(Matcher.ByName("units"), down))).bars(0).first()

        assertEquals(-14.0 to "14", bar.extent.top to bar.text)
    }

    @Test
    fun `the thresholds give each bar its colour`() {
        val steps = listOf(Thresholds.Step(null, "green"), Thresholds.Step(15.0, "red"))
        val options =
            FieldOptions(
                color = FieldColor("thresholds", null),
                thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, steps),
            )
        val model = model(products, options = options)

        assertEquals(
            listOf(Severity.OK, Severity.CRITICAL).map(ChartColor::Meaning),
            listOf(0, 1).map { model.bars(it).first().color },
        )
    }

    @Test
    fun `another field can give all bars of a category their colour`() {
        val steps = listOf(Thresholds.Step(null, "green"), Thresholds.Step(2.0, "red"))
        val state =
            FieldRules.Override(
                Matcher.ByName("returned"),
                FieldOptions(
                    color = FieldColor("thresholds", null),
                    thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, steps),
                ),
            )
        val model = model(products, content.copy(colorField = "returned"), overrides = listOf(state))

        assertEquals(List(2) { ChartColor.Meaning(Severity.CRITICAL) }, model.bars(0).map { it.color })
        assertEquals(List(2) { ChartColor.Meaning(Severity.OK) }, model.bars(1).map { it.color })
    }

    @Test
    fun `the largest result reads each value only some times`() {
        val rows = 200_000
        var reads = 0
        val names = Column.Texts(List(rows) { "host-$it" })
        val values = Array(24) { "v$it" to Column.Numbers(watched(rows) { reads++ }) }
        val fields = fieldsOf(table("name" to names, *values), panel = panelOf(content, FieldOptions().withBars()))

        barChart(fields, content.copy(stacking = Mode.NORMAL), ENGLISH_UTC).ready()

        assertTrue("$reads reads", reads <= 2 * values.size * rows)
    }

    private fun watched(
        rows: Int,
        onRead: () -> Unit,
    ) = WatchedList(rows, onRead) { (it % 977).toDouble() }

    private fun BarChartModel.axisBounds() =
        axes.single().valueAxis(0L..0L, SIZE).run { scale.bounds.min to scale.bounds.max }

    private fun BarChartModel.axisLabels() = axes.single().run { labels(valueAxis(0L..0L, SIZE)) }

    private fun assertSlot(
        start: Double,
        size: Double,
        actual: Slot,
    ) {
        assertEquals(start, actual.start, 1e-9)
        assertEquals(size, actual.size, 1e-9)
    }

    private fun texts(vararg values: String?) = Column.Texts(values.toList())

    private fun numbers(vararg values: Number?) = Column.Numbers(values.map { it?.toDouble() })

    private fun table(vararg columns: Pair<String, Column>) =
        Frame(refId = "A", name = null, fields = columns.map { (name, column) -> columnOf(name, column) })

    private fun model(
        vararg frames: Frame,
        most: Int = MAX_CATEGORIES,
    ) = result(*frames, most = most).ready()

    private fun model(
        frame: Frame,
        content: BarChartContent = this.content,
        options: FieldOptions = FieldOptions(),
        overrides: List<FieldRules.Override> = emptyList(),
    ) = result(frame, content = content, options = options, overrides = overrides).ready()

    private fun BarChartResult.ready() = (this as BarChartResult.Ready).model

    private fun result(
        vararg frames: Frame,
        content: BarChartContent = this.content,
        options: FieldOptions = FieldOptions(),
        overrides: List<FieldRules.Override> = emptyList(),
        most: Int = MAX_CATEGORIES,
    ): BarChartResult =
        barChart(
            fields = fieldsOf(*frames, panel = panelOf(content, options, overrides)),
            content = content,
            region = ENGLISH_UTC,
            most = most,
        )

    private companion object {
        val SIZE = AxisLength(length = 200.0, minimumDistance = 30.0)
    }
}
