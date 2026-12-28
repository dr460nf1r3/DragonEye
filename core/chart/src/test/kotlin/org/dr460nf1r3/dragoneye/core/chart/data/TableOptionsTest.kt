package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val LIMITS =
    Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"), Thresholds.Step(80.0, "red")))
private val TABLE = PanelContent.Table(hasHeader = true, sort = emptyList())
private val OK = ChartColor.Meaning(Severity.OK)
private val CRITICAL = ChartColor.Meaning(Severity.CRITICAL)

/**
 * Some cases are ported from packages/grafana-ui/src/components/Table/TableNG/components/SummaryCell.test.tsx,
 * packages/grafana-ui/src/components/Table/TableNG/Cells/PillCell.test.tsx and
 * packages/grafana-ui/src/components/Table/TableNG/utils.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class TableOptionsTest {
    private val frame =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    columnOf("disk", Column.Texts(listOf("sda", "sdb", "sda"))),
                    columnOf("used", Column.Numbers(listOf(5.0, 90.0, 7.0))),
                ),
        )

    @Test
    fun `a number is on the right side unless the dashboard chooses another one`() {
        val centered = tableWith("used" to CellStyle(alignment = Alignment.CENTER))

        assertEquals(listOf(Alignment.LEFT, Alignment.RIGHT), tableWith().map { it.alignment })
        assertEquals(listOf(Alignment.LEFT, Alignment.CENTER), centered.map { it.alignment })
    }

    @Test
    fun `reads the size and the header of a column`() {
        val style = CellStyle(width = 200, minWidth = 80, isHeaderHidden = true, isWrapped = true)
        val column = tableWith("used" to style).last()

        assertEquals(listOf(200, 80), listOf(column.width, column.minWidth))
        assertEquals("", column.name)
        assertTrue(column.isWrapped)
    }

    @Test
    fun `only a coloured cell has a colour`() {
        val text = tableWith("used" to CellStyle(look = Look.ColoredText)).last()

        assertEquals(listOf(null, null, null), tableWith().last().cells.map { it.color })
        assertEquals(listOf(OK, CRITICAL, OK), text.cells.map { it.color })
    }

    @Test
    fun `one column can colour its whole row in each order of the rows`() {
        val row = Look.ColoredBackground(isWholeRow = true)
        val sort = listOf(Sort("used", isDescending = true))
        val (disk, used) = tableWith("used" to CellStyle(look = row), sort = sort)

        assertEquals(listOf(CRITICAL, OK, OK), disk.cells.map { it.color })
        assertEquals(disk.cells.map { it.color }, used.cells.map { it.color })
        assertEquals(Look.ColoredBackground(), disk.look)
    }

    @Test
    fun `a hidden column still colours its row`() {
        val state =
            FieldOptions(
                visibility = FieldVisibility(isHidden = true),
                cell = CellStyle(look = Look.ColoredBackground(isWholeRow = true)),
            )
        val panel =
            panelOf(
                TABLE,
                FieldOptions(color = FieldColor("thresholds", null), thresholds = LIMITS),
                overrides = listOf(FieldRules.Override(Matcher.ByName("used"), state)),
            )

        val columns = tableColumns(fieldsOf(frame, panel = panel), frame, emptyList())

        assertEquals(listOf("disk"), columns.map { it.name })
        assertEquals(listOf(OK, CRITICAL, OK), columns.single().cells.map { it.color })
    }

    @Test
    fun `the name of a gauge is over its bar, and the footer is below its numbers`() {
        val look = Look.Gauge(DisplayMode.LCD, ValueMode.TEXT)
        val onRight = CellStyle(look = look, alignment = Alignment.RIGHT)

        val columns = listOf(CellStyle(look = look), onRight).map { tableWith("used" to it).last() }

        assertEquals(listOf(Alignment.LEFT, Alignment.RIGHT), columns.map { it.alignment })
        assertEquals(List(2) { Alignment.RIGHT }, columns.map { it.footerAlignment })
        assertEquals(Alignment.RIGHT, tableWith().last().footerAlignment)
    }

    @Test
    fun `a gauge has the thresholds and a colour`() {
        val look = Look.Gauge(DisplayMode.LCD, ValueMode.TEXT)
        val column = tableWith("used" to CellStyle(look = look)).last()

        assertEquals(listOf(Severity.OK, Severity.CRITICAL), column.ranges.map { it.severity })
        assertEquals(listOf(OK, CRITICAL, OK), column.cells.map { it.color })
        assertEquals(1.0, column.cells[1].display.share, 0.0)
    }

    @Test
    fun `a pill has each part of a list`() {
        val texts = listOf("a, b", """["b", null, 3]""", "[broken", "", null, "a")
        val field = fieldsOf(frameOf(texts), panel = panelWith("tags" to CellStyle(look = Look.Pill))).last()

        val pills = tableColumns(listOf(field), field.frame, emptyList()).single().cells.map { it.pills }

        val expected =
            listOf(listOf("a", "b"), listOf("b", "3%"), listOf("[broken"), emptyList(), emptyList(), listOf("a"))
        assertEquals(expected, pills.map { cell -> cell.map { it.text } })
        assertEquals(pills[0].last().color, pills[1].first().color)
        assertEquals(pills[0].first(), pills.last().single())
        assertTrue(pills.flatten().all { it.color is ChartColor.Slot })
    }

    @Test
    fun `a mapping gives a pill its meaning`() {
        val mapping = ValueMapping.Exact("a", ValueMapping.Display(text = "Alarm", color = "red"))
        val options = FieldOptions(mappings = listOf(mapping), cell = CellStyle(look = Look.Pill))
        val field = fieldsOf(frameOf(listOf("a,b")), panel = panelOf(TABLE, options)).last()

        val pills =
            tableColumns(listOf(field), field.frame, emptyList())
                .single()
                .cells
                .single()
                .pills

        assertEquals(
            listOf("Alarm" to CRITICAL, "b" to false),
            pills.map { it.text to (it.color as? ChartColor.Meaning ?: false) },
        )
    }

    @Test
    fun `equal footers have their names in the first column`() {
        val (disk, used) = tableWith("used" to CellStyle(footer = listOf(Standard.SUM, Standard.MEAN)))

        assertEquals(listOf(Standard.SUM to null, Standard.MEAN to null), disk.footer.map { it.label to it.text })
        assertEquals(listOf(null to "102%", null to "34%"), used.footer.map { it.label to it.text })
    }

    @Test
    fun `different footers have a name for each value`() {
        val counts = listOf(Standard.COUNT_ALL, Standard.DISTINCT_COUNT, Standard.SUM)
        val (disk, used) =
            tableWith("disk" to CellStyle(footer = counts), "used" to CellStyle(footer = counts.take(2).reversed()))

        assertEquals(listOf("3", "2", null), disk.footer.map { it.text })
        assertEquals(counts, disk.footer.map { it.label })
        assertEquals(listOf(Standard.DISTINCT_COUNT to "3", null to null), used.footer.map { it.label to it.text })
    }

    /** The table can have another order than the result, but the first value stays the same. */
    @Test
    fun `a footer uses the order of the result`() {
        val style = "used" to CellStyle(footer = listOf(Standard.FIRST))

        val sorted = tableWith(style, sort = listOf(Sort("used", isDescending = true))).last()

        assertEquals("5%", sorted.footer.single().text)
    }

    @Test
    fun `a text has the footers that need no number`() {
        val footer = listOf(Standard.SUM, Standard.MEAN, Standard.LAST, Standard.FIRST)
        val (disk, used) = tableWith("disk" to CellStyle(footer = footer), "used" to CellStyle(footer = footer))

        assertEquals(listOf(null, null, "sda", "sda"), disk.footer.map { it.text })
        assertEquals(listOf("102%", "34%", "7%", "5%"), used.footer.map { it.text })
    }

    @Test
    fun `a column without a calculation has no footer`() {
        assertEquals(List(2) { emptyList<FooterValue>() }, tableWith().map { it.footer })
    }

    @Test
    fun `the alignment of the dashboard wins for each type`() {
        listOf(Alignment.LEFT, Alignment.CENTER, Alignment.RIGHT).forEach { chosen ->
            val style = CellStyle(alignment = chosen)
            assertEquals(List(2) { chosen }, tableWith("disk" to style, "used" to style).map { it.alignment })
        }
        assertEquals(Alignment.RIGHT, tableWith("used" to CellStyle(look = Look.ColoredText)).last().alignment)
    }

    private fun frameOf(texts: List<String?>) =
        Frame(refId = "A", name = null, fields = listOf(columnOf("tags", Column.Texts(texts))))

    private fun panelWith(vararg styles: Pair<String, CellStyle>) =
        panelOf(
            content = TABLE,
            options = FieldOptions(unit = "percent", thresholds = LIMITS),
            overrides =
                styles.map { (name, style) ->
                    FieldRules.Override(FieldRules.Matcher.ByName(name), FieldOptions(cell = style))
                },
        )

    private fun tableWith(
        vararg styles: Pair<String, CellStyle>,
        sort: List<Sort> = emptyList(),
    ) = tableColumns(fieldsOf(frame, panel = panelWith(*styles)), frame, sort)
}
