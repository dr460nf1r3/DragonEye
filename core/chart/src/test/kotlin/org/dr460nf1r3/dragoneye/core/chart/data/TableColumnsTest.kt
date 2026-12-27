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

    @Test
    fun `a second sort only counts for equal values`() {
        val sorted = columnsOf(Sort("used", isDescending = true), Sort("disk", isDescending = false))

        assertEquals(listOf("SD2", "", "sd10", "sd1"), sorted.first().cells.map { it.display.text })
    }

    @Test
    fun `ignores a sort by a column that does not exist`() {
        assertEquals(columnsOf().first().cells, columnsOf(Sort("gone", isDescending = true)).first().cells)
    }

    @Test
    fun `leaves out hidden columns`() {
        val hidden = FieldOptions(visibility = FieldVisibility(isHidden = true))
        val panel = panelOf(overrides = listOf(FieldRules.Override(Matcher.ByName("disk"), hidden)))

        assertEquals(listOf("used"), tableColumns(fieldsOf(frame, panel = panel), frame, emptyList()).map { it.name })
    }

    private fun columnsOf(vararg sort: Sort) = tableColumns(fieldsOf(frame), frame, sort.toList())
}
