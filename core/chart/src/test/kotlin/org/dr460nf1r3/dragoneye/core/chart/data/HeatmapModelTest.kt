package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Buckets
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Shown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ported from public/app/plugins/panel/heatmap/fields.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class HeatmapModelTest {
    private val axisSize = AxisLength(length = 300.0, minimumDistance = 20.0)

    @Test
    fun `calculates the cells from the values`() {
        val heatmap =
            HeatmapContent(calculation = HeatmapContent.Calculation(time = Buckets("10"), values = Buckets("5")))

        val model = modelOf(seriesOf("load", listOf(10.0, 15.0, 30.0)), content = heatmap, window = 0L..50L)

        assertEquals(listOf(0L..10L, 10L..20L, 20L..30L), model.columns.take(3).map { it.time })
        assertEquals(listOf(10.0 to 15.0, 15.0 to 20.0), limitsIn(model).take(2))
        assertEquals(
            listOf(10.0, 15.0, 30.0),
            model.columns.flatMap { column -> column.cells.filter(model::isShown).map { it.low } },
        )
    }

    @Test
    fun `the cells of the data source have the limits that the names of their fields say`() {
        val x = Column.Times(listOf(1000, 1000, 2000, 2000))
        val count = columnOf("count", Column.Numbers(listOf(5.0, 10.0, 15.0, 20.0)))
        val lower = columnOf("yMin", Column.Numbers(listOf(1.0, 4.0, 1.0, 4.0)))
        val upper = columnOf("yMax", Column.Numbers(listOf(4.0, 16.0, 4.0, 16.0)))

        val sparse = modelOf(cellsOf(columnOf("xMax", x), lower, upper, count))
        val dense = modelOf(cellsOf(columnOf("x", x), lower.copy(name = "y"), count))

        assertEquals(listOf(0L..1000L, 1000L..2000L), sparse.columns.map { it.time })
        assertEquals(listOf(1.0 to 4.0, 4.0 to 16.0), limitsIn(sparse))
        assertEquals(5.0..20.0, sparse.range)
        assertEquals(listOf(500L..1500L, 1500L..2500L), dense.columns.map { it.time })
        assertEquals(listOf(-0.5 to 2.5, 2.5 to 5.5), limitsIn(dense))
    }

    @Test
    fun `a time without values does not make the columns wider`() {
        val gap =
            cellsOf(
                columnOf("xMax", Column.Times(listOf(1000, 2000, 9000))),
                columnOf("yMin", Column.Numbers(listOf(1.0, 1.0, 1.0))),
                columnOf("yMax", Column.Numbers(listOf(2.0, 2.0, 2.0))),
                columnOf("count", Column.Numbers(listOf(5.0, 5.0, 5.0))),
            )

        assertEquals(listOf(0L..1000L, 1000L..2000L, 8000L..9000L), modelOf(gap).columns.map { it.time })
    }

    @Test
    fun `the buckets of a classic histogram have the names of their limits`() {
        val model = modelOf(classic("0.1", "0.5", "+Inf"), content = HeatmapContent(axis = Axis(unit = "s")))
        val (first, second, last) = model.columns.first().cells

        assertEquals(listOf("0 s – 100 ms", "100 ms – 500 ms", "500 ms – +Inf"), textsOf(model, first, second, last))
        assertEquals(listOf("0 s", "100 ms", "500 ms", "+Inf"), model.scale.ticks(axisSize).map { it.second })
        assertEquals(listOf(0.0, 1 / 3.0, 2 / 3.0, 1.0), model.scale.ticks(axisSize).map { it.first })
    }

    @Test
    fun `a series for each bucket has its name in the middle`() {
        val model = modelOf(seriesOf("web", listOf(1.0, 2.0)), seriesOf("mail", listOf(3.0, 4.0)))
        val (web, mail) = model.columns.first().cells

        assertEquals(listOf("web", "mail"), textsOf(model, web, mail))
        assertEquals(listOf(1.0, 3.0), listOf(web.count, mail.count))
        assertEquals(listOf(0.25, 0.75), model.scale.ticks(axisSize).map { it.first })
    }

    @Test
    fun `each second label of many buckets goes until the rest has space`() {
        val model = modelOf(classic(*Array(20) { "$it" }))

        val ticks = model.scale.ticks(AxisLength(length = 100.0, minimumDistance = 20.0))

        assertEquals(listOf("0.0", "3", "7", "11", "15", "19"), ticks.map { it.second })
    }

    @Test
    fun `a scale of the dashboard puts the buckets at their numbers`() {
        val scaled = HeatmapContent(rows = HeatmapContent.Rows(scale = Scale.Logarithmic(10)))

        val model = modelOf(classic("0.1", "1", "10"), content = scaled)

        assertEquals(listOf(0.1 to 1.0, 1.0 to 10.0, 10.0 to 100.0), limitsIn(model))
        assertEquals(1 / 3.0, model.scale.placeOf(1.0), 1e-9)
    }

    @Test
    fun `native buckets grow, so their axis does too`() {
        val model = modelOf(native(1.0, 2.0, 4.0, 8.0))

        assertEquals(listOf(0.0, round(1 / 3.0), 1.0), listOf(1.0, 2.0, 8.0).map { round(model.scale.placeOf(it)) })
    }

    @Test
    fun `the limits of the dashboard replace those of the buckets, and the axis can go down`() {
        val linear = HeatmapContent(rows = HeatmapContent.Rows(scale = Scale.Linear))
        val limited = linear.copy(axis = Axis(min = 0.0, max = 20.0, isReversed = true))

        val model = modelOf(native(1.0, 5.0, 10.0), content = limited)

        assertEquals(listOf(1.0, 0.75, 0.0), listOf(0.0, 5.0, 20.0).map(model.scale::placeOf))
        assertEquals(0.5..0.75, model.placesOf(HeatmapCell(low = 5.0, high = 10.0, count = 1.0, row = 1)))
        assertEquals(0.0, modelOf(native(1.0, 5.0, 10.0), content = linear).scale.placeOf(1.0), 0.0)
    }

    @Test
    fun `finds the cell of a touch, and the fullest one without a height`() {
        val model = modelOf(classic("1", "2", "3"))

        assertEquals(listOf(1.0, 2.0, 3.0), listOf(0.1f, 0.5f, 0.9f).map { model.cellAt(time = -5, place = it)?.count })
        assertEquals(3.0, model.cellAt(time = -5, place = null)?.count)
        assertEquals(6.0, model.cellAt(time = 5, place = null)?.count)
        assertNull(model.cellAt(time = 15, place = null))
        assertNull(model.cellAt(time = -15, place = null))
    }

    @Test
    fun `the counts have the unit of the cells`() {
        val counts = HeatmapContent(shown = Shown(unit = "reqps", decimals = 1))

        assertEquals("12.0 req/s", modelOf(classic("1"), content = counts).textOf(12.0))
    }

    @Test
    fun `hidden values have no cell, and without one there is no range`() {
        val model = modelOf(classic("1", "2", "3"), content = HeatmapContent(shown = Shown(above = 1.0, below = 5.0)))
        assertEquals(listOf(2.0, 3.0, 2.0, 4.0), shownCounts(model))
        assertEquals(2.0..4.0, model.range)

        val empty = modelOf(classic("1", "2"), content = HeatmapContent(shown = Shown(above = 90.0)))
        assertNull(empty.range)
        assertNull(empty.summary()?.fullest)
    }

    @Test
    fun `sums up the buckets and the fullest cell`() {
        val model = modelOf(classic("1", "2", "3"), content = HeatmapContent(axis = Axis(unit = "s")))
        val summary = checkNotNull(model.summary())

        assertEquals(3, summary.buckets)
        assertEquals("0 s" to "3 s", summary.run { lowest to highest })
        assertEquals("2 s – 3 s", summary.fullest?.let(model.scale::textOf))
        assertEquals(10L, summary.time)
    }

    @Test
    fun `counts the histograms that a heatmap leaves out`() {
        val (first, second) = List(2) { native(1.0, 2.0) }

        assertEquals(2, histogramsIn(fieldsOf(first, second), HeatmapContent()))
        assertEquals(0, histogramsIn(fieldsOf(first, second), HeatmapContent(HeatmapContent.Calculation())))
        assertEquals(1, modelOf(first, second).columns.size)
    }

    @Test
    fun `without a number there is no heatmap, and too many columns are too large`() {
        assertEquals(BucketResult<HeatmapModel>(null), resultOf())
        assertNull(resultOf(cellsOf(timesOf(2))).model)

        val many = resultOf(seriesOf("load", List(2_001) { 1.0 }))
        assertTrue(many.isTooLarge)
        assertNull(many.model)
        assertNotNull(resultOf(seriesOf("load", List(2_000) { 1.0 })).model)
    }

    private fun classic(vararg limits: String): Frame =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(timesOf(2)) +
                    limits.mapIndexed { index, limit ->
                        val counts = listOf(1.0, 2.0).map { it * (index + 1) }
                        columnOf(limit, Column.Numbers(counts)).copy(labels = mapOf("le" to limit), displayName = limit)
                    },
            type = Frame.Type.HEATMAP_ROWS,
        )

    private fun native(vararg limits: Double): Frame {
        val buckets = limits.toList().zipWithNext()
        return cellsOf(
            columnOf("xMax", Column.Times(buckets.map { 1000L })),
            columnOf("yMin", Column.Numbers(buckets.map { it.first })),
            columnOf("yMax", Column.Numbers(buckets.map { it.second })),
            columnOf("count", Column.Numbers(buckets.map { 1.0 })),
        )
    }

    private fun limitsIn(model: HeatmapModel) =
        model.columns
            .first()
            .cells
            .map { it.low to it.high }

    private fun textsOf(
        model: HeatmapModel,
        vararg cells: HeatmapCell,
    ) = cells.map(model.scale::textOf)

    private fun shownCounts(model: HeatmapModel) =
        model.columns.flatMap { column -> column.cells.filter(model::isShown).map { it.count } }

    private fun round(place: Double) = Math.round(place * 1e9) / 1e9

    private fun modelOf(
        vararg frames: Frame,
        content: HeatmapContent = HeatmapContent(),
        window: LongRange? = null,
    ): HeatmapModel = checkNotNull(resultOf(*frames, content = content, window = window).model)

    private fun resultOf(
        vararg frames: Frame,
        content: HeatmapContent = HeatmapContent(),
        window: LongRange? = null,
    ) = heatmapOf(
        fields = fieldsOf(*frames, panel = panelOf(options = FieldOptions())),
        content = content,
        window = window,
        region = ENGLISH_UTC,
    )
}

private fun cellsOf(vararg fields: Field) =
    Frame(refId = "A", name = null, fields = fields.toList(), type = Frame.Type.HEATMAP_CELLS)
