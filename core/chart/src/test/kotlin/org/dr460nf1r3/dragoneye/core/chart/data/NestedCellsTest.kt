package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.WatchedList
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val ROWS = 200_000
private const val COLUMNS = 25
private val TABLE = PanelContent.Table(hasHeader = true, sort = emptyList())

/**
 * The course of a cell has cases that are ported from `prepareSparklineValue` in
 * packages/grafana-ui/src/components/Table/TableNG/utils.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class NestedCellsTest {
    private val rising = trend(values = listOf(1.0, null, Double.NaN, 9.0), value = 9.0)
    private val low = trend(values = listOf(3.0, 2.0), value = 2.0)

    @Test
    fun `a cell with a series has its course and its number in the format of the column`() {
        val column = trends(FieldOptions(unit = "percent", decimals = 1), rising, low)

        val samples = listOf(TimedValue(0L, 1.0), TimedValue(10L, null), TimedValue(20L, null), TimedValue(30L, 9.0))
        assertEquals(Look.Sparkline(), column.look)
        assertEquals(samples, column.cells.first().trend)
        assertEquals(listOf("9.0%", "2.0%"), column.cells.map { it.display.text })
    }

    @Test
    fun `a series without a value is zero in a sort`() {
        val negative = trend(values = listOf(-1.0), value = -1.0)
        val table = trendTable(rising, null, negative, trend(values = listOf(1.0), value = null))

        val sorted = columns(table, sort = listOf(Sort("Trend #A", isDescending = false))).last()

        assertEquals(listOf("-1", "", "", "9"), sorted.cells.map { it.display.text })
    }

    @Test
    fun `a course goes in the order of its times`() {
        val times = Column.Times(listOf(20L, 0L, 10L))
        val course = tableOf("Time" to times, "Value" to Column.Numbers(listOf(3.0, 1.0, 2.0)))

        val trend = trends(FieldOptions(), course).cells.single().trend

        assertEquals(listOf(1.0, 2.0, 3.0), trend?.map { it.value })
    }

    @Test
    fun `a course is only read when it is drawn`() {
        var reads = 0
        val times = Column.Times(WatchedList(size = 1000, onRead = { reads++ }) { it.toLong() })
        val course = tableOf("Time" to times, "Value" to Column.Numbers(List(1000) { 1.0 })).copy(value = 7.0)
        val column = trends(FieldOptions(), course)

        val cell = column.cells.single()

        assertEquals("7", column.longestText())
        assertEquals("7", cell.display.text)
        assertEquals(0, reads)

        assertEquals(1000, cell.trend?.size)
        assertEquals(1000, reads)
    }

    @Test
    fun `the colour of a course comes from its value, or from its column`() {
        val limits =
            Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"), Thresholds.Step(5.0, "red")))

        val colored = trends(FieldOptions(thresholds = limits), rising, low)

        assertEquals(
            listOf(ChartColor.Meaning(Severity.CRITICAL), ChartColor.Meaning(Severity.OK)),
            colored.cells.map { it.color },
        )
        assertEquals(ChartColor.Slot(1), trends(FieldOptions(), rising).cells.single().color)
    }

    @Test
    fun `a cell without a series has no course and keeps its text`() {
        val text = Frame(refId = "A", name = null, fields = listOf(columnOf("a", Column.Texts(listOf("x")))))
        val options = FieldOptions(noValue = "none", cell = CellStyle(look = Look.Sparkline()))

        val cells = trends(options, text, null).cells

        assertEquals(listOf("none", "none"), cells.map { it.display.text })
        assertEquals(listOf(null, null), cells.map { it.trend })
        val number = columns(tableOf("n" to Column.Numbers(listOf(4.0))), options).single()
        assertNull(number.cells.single().trend)
        assertEquals("4", number.longestText())
    }

    @Test
    fun `sorts the series by their number`() {
        val sorted = columns(trendTable(rising, low, null), sort = listOf(Sort("Trend #A", isDescending = false)))

        assertEquals(listOf("", "2", "9"), sorted.last().cells.map { it.display.text })
    }

    @Test
    fun `the tables of the rows are in the first column and follow the sort`() {
        val tables = listOf("a", "b").map { listOf(tableOf("x" to Column.Texts(listOf(it)))) }
        val table =
            tableOf(
                "host" to Column.Texts(listOf("one", "two")),
                "used" to Column.Numbers(listOf(1.0, 2.0)),
                ROW_TABLES to Column.Nested(tables),
            )

        val columns = columns(table, sort = listOf(Sort("used", isDescending = true)))

        assertEquals(listOf(true, false, false), columns.map { it.hasTables })
        assertEquals(tables.reversed(), columns.first().cells.map { it.tables })
        assertEquals(listOf("two", "one"), columns[1].cells.map { it.display.text })
        assertEquals("", columns.first().name)
    }

    @Test
    fun `a cell has the links of its own row in each order`() {
        val links = listOf(DataLink(title = "Open \${__value.raw}", url = "https://x.example/\${__data.fields.host}"))
        val table = tableOf("host" to Column.Texts(listOf("a", "b")), "used" to Column.Numbers(listOf(1.0, 2.0)))

        val used = columns(table, FieldOptions(links = links), listOf(Sort("used", isDescending = true))).last()

        val shown = used.cells.flatMap { it.links }
        assertEquals(listOf("Open 2", "Open 1"), shown.map { it.title })
        assertEquals(listOf("b", "a").map { Browser("https://x.example/$it") }, shown.map { it.target })
    }

    /** The texts of the cells are only calculated when they are visible. */
    @Test
    fun `the largest table only reads the columns of its sort`() {
        var others = 0
        val watched = Column.Numbers(WatchedList(size = ROWS, onRead = { others++ }) { it.toDouble() })
        val names = "name" to Column.Texts(List(ROWS) { "host-${it * 7919 % ROWS}" })
        val numbers =
            Array(COLUMNS - 1) {
                "v$it" to if (it > 1) watched else Column.Numbers(List(ROWS) { row -> (row % 977).toDouble() })
            }
        val table = tableOf(names, *numbers)
        val fields = fieldsOf(table, panel = panelOf(TABLE))
        val sort = listOf(Sort("v0", isDescending = true), Sort("v1", isDescending = false))

        others = 0
        assertEquals(COLUMNS, tableColumns(fields, table, sort).size)
        assertEquals(0, others)
    }

    private fun trend(
        values: List<Double?>,
        value: Double?,
    ) = seriesOf("Value", values).copy(value = value)

    private fun trendTable(vararg trends: Frame?) =
        tableOf(
            "host" to Column.Texts(trends.map { "host" }),
            "Trend #A" to Column.Nested(trends.map { trend -> trend?.let(::listOf) }),
        )

    private fun trends(
        options: FieldOptions,
        vararg trends: Frame?,
    ): TableColumn = columns(trendTable(*trends), options).last()

    private fun columns(
        table: Frame,
        options: FieldOptions = FieldOptions(),
        sort: List<Sort> = emptyList(),
    ) = tableColumns(fieldsOf(table, panel = panelOf(TABLE, options)), table, sort)
}
