package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Some cases are ported from packages/grafana-ui/src/components/Table/TableNG/utils.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class TableColumnsTest {
    private val frame =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    columnOf("disk", Column.Texts(listOf("sd10", "SD2", null, "sd1"))),
                    columnOf("used", Column.Numbers(listOf(5.0, 30.0, 5.0, null))),
                ),
        )

    @Test
    fun `keeps the order of the result without a sort`() {
        assertEquals(listOf("5", "30", "5", ""), columnsOf().last().cells.map { it.display.text })
        assertEquals(listOf(false, true), columnsOf().map { it.alignment == Alignment.RIGHT })
    }

    @Test
    fun `sorts numbers by their value and missing ones first`() {
        assertEquals(
            listOf("", "5", "5", "30"),
            columnsOf(Sort("used", isDescending = false)).last().cells.map { it.display.text },
        )
    }

    @Test
    fun `sorts texts by the numbers in them`() {
        val sorted = columnsOf(Sort("disk", isDescending = true)).first().cells.map { it.display.text }

        assertEquals(listOf("sd10", "SD2", "sd1", ""), sorted)
    }

    /** A text with a digit of another script must not be read as a number, because it can have letters too. */
    @Test
    fun `sorts texts with the digits of another script`() {
        val texts = tableOf("text" to Column.Texts(listOf("\u0663ab", "2")))

        assertEquals(listOf("2", "\u0663ab"), textsOf(texts, column = 0, sort = listOf(Sort("text", false))))
    }

    @Test
    fun `a second sort only counts for equal values`() {
        val sorted = columnsOf(Sort("used", isDescending = true), Sort("disk", isDescending = false))

        assertEquals(listOf("SD2", "", "sd10", "sd1"), sorted.first().cells.map { it.display.text })
    }

    @Test
    fun `ignores a sort by a column that does not exist`() {
        val (plain, sorted) = listOf(columnsOf(), columnsOf(Sort("gone", isDescending = true)))

        assertEquals(plain.first().cells.map { it.display }, sorted.first().cells.map { it.display })
    }

    @Test
    fun `leaves out hidden columns`() {
        val hidden = FieldOptions(visibility = FieldVisibility(isHidden = true))
        val panel = panelOf(overrides = listOf(FieldRules.Override(Matcher.ByName("disk"), hidden)))

        assertEquals(listOf("used"), tableColumns(fieldsOf(frame, panel = panel), frame, emptyList()).map { it.name })
    }

    @Test
    fun `sorts by each of the sort columns`() {
        val numbers =
            tableOf(
                "time" to Column.Times(listOf(1, 1, 2, 2)),
                "value" to Column.Numbers(listOf(10.0, 20.0, 30.0, 40.0)),
                "value2" to Column.Numbers(listOf(20.0, 40.0, 40.0, 30.0)),
            )
        val sort = listOf(Sort("time", isDescending = false), Sort("value2", isDescending = true))

        assertEquals(listOf("20", "10", "30", "40"), textsOf(numbers, column = 1, sort = sort))
    }

    @Test
    fun `compares each type of a column`() {
        val types =
            tableOf(
                "number" to Column.Numbers(listOf(2.0, null, 1.0)),
                "text" to Column.Texts(listOf("a", "B", "a")),
                "time" to Column.Times(listOf(1_672_617_600_000, 1_672_531_200_000, 1_672_531_200_000)),
                "flag" to Column.Booleans(listOf(true, false, true)),
            )

        assertEquals(listOf("", "1", "2"), textsOf(types, column = 0, sort = listOf(Sort("number", false))))
        assertEquals(listOf("a", "a", "B"), textsOf(types, column = 1, sort = listOf(Sort("text", false))))
        assertEquals(listOf("", "1", "2"), textsOf(types, column = 0, sort = listOf(Sort("time", false))))
        assertEquals(listOf("false", "true", "true"), textsOf(types, column = 3, sort = listOf(Sort("flag", false))))
    }

    @Test
    fun `a missing text is equal to an empty one, so the next sort decides`() {
        val table =
            tableOf(
                "text" to Column.Texts(listOf("", null, "")),
                "number" to Column.Numbers(listOf(3.0, 2.0, 1.0)),
            )

        val sorted = textsOf(table, column = 1, sort = listOf(Sort("text", false), Sort("number", false)))

        assertEquals(listOf("1", "2", "3"), sorted)
    }

    private fun textsOf(
        table: Frame,
        column: Int,
        sort: List<Sort>,
    ) = tableColumns(fieldsOf(table), table, sort)[column].cells.map { it.display.text }

    private fun columnsOf(vararg sort: Sort) = tableColumns(fieldsOf(frame), frame, sort.toList())
}
