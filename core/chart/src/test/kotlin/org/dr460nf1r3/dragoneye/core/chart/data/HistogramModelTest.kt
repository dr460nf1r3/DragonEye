package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.legendItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistogramModelTest {
    private val content = HistogramContent(NO_LEGEND, bucketSize = 10.0)
    private val web = seriesOf("web", listOf(1.0, 2.0, 15.0, null, 35.0))
    private val db = seriesOf("db", listOf(12.0, 13.0, 14.0))

    @Test
    fun `counts the values of each series in the same buckets`() {
        val model = modelOf(web, db)

        assertEquals(listOf("web" to listOf(2.0, 1.0, 1.0), "db" to listOf(0.0, 3.0, 0.0)), model.counts())
        assertEquals(listOf(ChartColor.Slot(0), ChartColor.Slot(1)), model.bars.series.map { it.color })
        assertEquals(
            listOf("0 – 10", "10 – 20", "30 – 40"),
            model.buckets.rows.indices
                .map(model.buckets::textAt),
        )
    }

    @Test
    fun `combines all series`() {
        val model = modelOf(web, db, content = content.copy(isCombined = true))

        assertEquals(listOf("Count" to listOf(2.0, 4.0, 1.0)), model.counts())
    }

    @Test
    fun `an offset moves the limits of all buckets`() {
        val model = modelOf(web, content = content.copy(bucketOffset = 2.0))

        assertEquals(listOf("-8 – 2", "2 – 12", "12 – 22", "32 – 42"), List(4, model.buckets::textAt))
    }

    @Test
    fun `the count of the buckets decides their size without a size`() {
        val values = seriesOf("web", List(101) { it.toDouble() })
        val model = modelOf(values, content = content.copy(bucketSize = null, bucketCount = 5))

        assertEquals("0 – 25", model.buckets.textAt(0))
    }

    @Test
    fun `the limits have the unit of the values, but the counts do not`() {
        val model = modelOf(web, options = FieldOptions(unit = "ms"))

        assertEquals("0 ms – 10 ms", model.buckets.textAt(0))
        assertEquals("2", model.countText(0))
    }

    @Test
    fun `the count axis starts at zero, and the limits of the values do not cut it`() {
        val model = modelOf(web, options = FieldOptions(min = 10.0, max = 40.0))
        val axis =
            model.bars.axes
                .single()
                .valueAxis(model.bars.window, AxisLength(length = 100.0, minimumDistance = 20.0))

        assertEquals(0.0, axis.scale.bounds.min, 0.0)
        assertEquals(10.0, model.buckets.bounds.min, 0.0)
        assertEquals(40.0, model.buckets.bounds.max, 0.0)
    }

    @Test
    fun `the bars of a stack are on top of each other`() {
        val stacked = FieldOptions(graph = GraphStyle(stacking = Stacking(Stacking.Mode.NORMAL, "A")))
        val (_, upper) = modelOf(web, db, options = stacked).bars.series

        assertEquals(listOf(2.0, 1.0, 1.0), upper.extents.mapNotNull { it.value?.base })
        assertEquals(listOf(2.0, 4.0, 1.0), upper.extents.mapNotNull { it.value?.top })
    }

    @Test
    fun `the calculations of the legend use the values and not the counts`() {
        assertEquals(listOf("35", "14"), modelOf(web, db).legendTexts())
        assertEquals(listOf("4"), modelOf(web, db, content = content.copy(isCombined = true)).legendTexts())
    }

    @Test
    fun `draws a frame that already has buckets`() {
        val model = modelOf(bucketsOf(0.0, 5.0, 10.0))

        assertEquals(listOf("count" to listOf(0.0, 1.0)), model.counts())
        assertEquals("5 – 10", model.buckets.textAt(1))
    }

    @Test
    fun `the counts of finished buckets do not have the unit of the limits`() {
        val model = modelOf(bucketsOf(0.0, 5.0, 10.0), options = FieldOptions(unit = "s"))

        assertEquals("5 s – 10 s", model.buckets.textAt(1))
        assertEquals("1", model.countText(1))
        assertEquals("1", modelOf(bucketsOf(0.0, 5.0, 10.0), options = FieldOptions(unit = "short")).countText(1))
    }

    @Test
    fun `a heatmap gives the sum of each bucket`() {
        val rows =
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        timesOf(2),
                        columnOf("0.5", Column.Numbers(listOf(1.0, 2.0))),
                        columnOf("+Inf", Column.Numbers(listOf(4.0, 4.0))),
                    ),
                type = Frame.Type.HEATMAP_ROWS,
            )
        val model = modelOf(rows)

        assertEquals(listOf(3.0, 8.0), model.counts().single().second)
        assertEquals(listOf("0 – 0.5", "0.5 – +Inf"), listOf(0, 1).map(model.buckets::textAt))
    }

    @Test
    fun `two frames with buckets are values, as in Grafana`() {
        assertEquals(6, modelOf(bucketsOf(0.0, 5.0, 10.0), bucketsOf(0.0, 5.0, 10.0)).bars.series.size)
    }

    @Test
    fun `a hidden series has no bars and no name in the legend`() {
        val hidden = FieldOptions(visibility = FieldVisibility(isHidden = true, isHiddenInLegend = true))
        val model = modelOf(web, options = hidden)

        assertTrue(model.bars.series.isEmpty())
        assertTrue(legendItems(model, emptyList()).isEmpty())
    }

    @Test
    fun `without numbers there is no histogram`() {
        val texts = Frame("A", null, listOf(columnOf("state", Column.Texts(listOf("up")))))

        assertEquals(BucketResult<HistogramModel>(model = null), resultOf(texts))
        assertEquals(BucketResult<HistogramModel>(model = null), resultOf(seriesOf("a", listOf(null, null))))
        assertEquals(BucketResult<HistogramModel>(model = null), resultOf())
    }

    @Test
    fun `too many buckets are not a result without data`() {
        val result = resultOf(seriesOf("web", List(2_001) { it * 3.0 }), content = content.copy(bucketSize = 1.0))

        assertNull(result.model)
        assertTrue(result.isTooLarge)
        assertFalse(resultOf(web).isTooLarge)
    }

    @Test
    fun `sums up each series for a screen reader`() {
        val (first, second) = modelOf(web, db).summaries()

        assertEquals("web: 4, 0 to 40, 2 in 0 to 10", textOf(first))
        assertEquals("db: 3, 10 to 20, 3 in 10 to 20", textOf(second))
    }

    @Test
    fun `the cursor shows zero for an empty bucket and nothing between two buckets`() {
        val rows = modelOf(web, db).run { cursorRows().map { row -> buckets.starts.map { row.valueAt(it).text } } }
        val model = modelOf(web)

        assertEquals(listOf(listOf("2", "1", "1"), listOf("0", "3", "0")), rows)
        assertEquals(
            "–",
            model
                .cursorRows()
                .single()
                .valueAt(model.buckets.ends[1] + 1)
                .text,
        )
        assertEquals(
            "–",
            model
                .cursorRows()
                .single()
                .valueAt(null)
                .text,
        )
    }

    private fun textOf(summary: HistogramSummary) =
        summary.run {
            val (whole, best) = listOfNotNull(range, fullest).map { (low, high) -> "$low to $high" }
            "$name: $total, $whole, $fullestCount in $best"
        }

    private fun bucketsOf(vararg limits: Double) =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    columnOf("xMin", Column.Numbers(limits.dropLast(1))),
                    columnOf("xMax", Column.Numbers(limits.drop(1))),
                    columnOf("count", Column.Numbers(List(limits.size - 1) { it.toDouble() })),
                ),
        )

    private fun modelOf(
        vararg frames: Frame,
        content: HistogramContent = this.content,
        options: FieldOptions = FieldOptions(),
    ) = resultOf(*frames, content = content, options = options).model!!

    private fun resultOf(
        vararg frames: Frame,
        content: HistogramContent = this.content,
        options: FieldOptions = FieldOptions(),
    ) = histogramOf(fieldsOf(*frames, panel = panelOf(content, options)), content, ENGLISH_UTC)

    private fun HistogramModel.counts() =
        bars.series.map { series -> series.field.name to series.samples.map { it.value } }

    private fun HistogramModel.countText(row: Int) = cursorRows().first().valueAt(buckets.starts[row]).text

    private fun HistogramModel.legendTexts() =
        legendItems(this, listOf(Calculation.Standard.MAX)).flatMap { it.values.values }
}
