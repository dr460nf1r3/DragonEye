package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn.Sorting
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Override
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val COUNTED = CellStyle(isFilterable = true, footer = listOf(Standard.SUM, Standard.COUNT_ALL))

class TableFilterTest {
    private val table =
        tableOf(
            "Server" to Column.Texts(listOf("web-1", "db-1", "web-2", null)),
            "Mount" to Column.Texts(listOf("/", "/var/lib", "/", "/srv")),
            "Used" to Column.Numbers(listOf(9.0, 96.0, 81.0, null)),
        )

    @Test
    fun `a row needs one of the texts of each filter`() {
        val servers = "Server" to setOf("web-1", "web-2", "db-1")

        assertEquals(listOf("web-1", "db-1", "web-2"), serversOf(TableChoices(filters = mapOf(servers))))
        assertEquals(
            listOf("web-1", "web-2"),
            serversOf(TableChoices(filters = mapOf(servers, "Mount" to setOf("/", "/srv")))),
        )
    }

    @Test
    fun `a filter compares what the user sees`() {
        assertEquals(listOf("db-1"), serversOf(TableChoices(filters = mapOf("Used" to setOf("96%")))))
        assertEquals(listOf(""), serversOf(TableChoices(filters = mapOf("Server" to setOf("")))))
    }

    @Test
    fun `each word of a search can be in another column`() {
        assertEquals(listOf("db-1"), serversOf(TableChoices(search = "LIB  db")))
        assertEquals(listOf("db-1"), serversOf(TableChoices(search = "96%")))
        assertTrue(shown(TableChoices(search = "web /srv")).isWithoutMatch)
    }

    @Test
    fun `an override turns the filter of a column off`() {
        val off = Override(Matcher.ByName("Mount"), FieldOptions(cell = CellStyle(isFilterable = false)))
        val hidden = Override(Matcher.ByName("Used"), FieldOptions(visibility = FieldVisibility(isHidden = true)))
        val fields = fieldsWith(off, hidden)
        val choices = TableChoices(search = "96%")

        assertEquals(listOf("Server"), fields.filterable().map { it.name })
        val withoutEffect = TableChoices(filters = mapOf("Mount" to setOf("/"), "gone" to setOf("")))
        assertEquals(4, matchingRows(fields, withoutEffect).size)
        assertEquals("a hidden column has no part in a search", emptyList<Int>(), matchingRows(fields, choices))
    }

    @Test
    fun `the footers only count the rows that are left`() {
        val used = shown(TableChoices(filters = mapOf("Mount" to setOf("/")))).columns
        assertEquals(
            "90%",
            used
                .last()
                .footer
                .first()
                .text,
        )
        assertEquals(
            "2",
            used
                .first()
                .footer
                .last()
                .text,
        )
    }

    @Test
    fun `the order of the user replaces the one of the panel`() {
        val panel = listOf(Sort("Server", isDescending = false))
        val own = shown(TableChoices(sort = Sort("Used", isDescending = true)), panel)

        assertEquals(listOf("db-1", "web-2", "web-1", ""), own.servers())
        assertEquals(listOf(null, null, Sorting.DESCENDING), own.columns.map { it.sorting })
        assertEquals(listOf(1, 2, 0, 3), own.order)
    }

    @Test
    fun `a title gives the order of its own column, also if another column had this name before`() {
        val renamed =
            listOf("Server" to "Host", "Mount" to "Server").map { (name, title) ->
                Override(Matcher.ByName(name), FieldOptions(displayName = title))
            }
        val own = shownTable(fieldsWith(*renamed.toTypedArray()), emptyList(), TableChoices(Sort("Server", false)))

        assertEquals(listOf(0, 2, 3, 1), own.order)
        assertEquals(listOf(null, Sorting.ASCENDING, null), own.columns.map { it.sorting })
    }

    @Test
    fun `the order of the panel is back if a refresh removes the column of the user`() {
        val panel = listOf(Sort("Server", isDescending = false))
        val gone = shown(TableChoices(sort = Sort("gone", isDescending = true)), panel)

        assertEquals(listOf("", "db-1", "web-1", "web-2"), gone.servers())
        assertEquals(Sorting.ASCENDING, gone.columns.first().sorting)
    }

    @Test
    fun `a table without rows has nothing that a filter hides`() {
        val fields = fieldsOf(tableOf("Server" to Column.Texts(emptyList())))
        val empty = shownTable(fields, sort = emptyList(), choices = TableChoices(search = "a"))

        assertFalse(empty.isWithoutMatch)
    }

    @Test
    fun `the values to choose are in the order of the numbers behind them`() {
        assertEquals(listOf("", "9%", "81%", "96%"), fieldsWith().last().distinctTexts())
        assertEquals(listOf("/", "/srv", "/var/lib"), fieldsWith()[1].distinctTexts())
    }

    private fun fieldsWith(vararg overrides: Override) =
        fieldsOf(
            table,
            panel =
                panelOf(
                    options = FieldOptions(unit = "percent", cell = COUNTED),
                    overrides = overrides.toList(),
                ),
        )

    private fun shown(
        choices: TableChoices,
        sort: List<Sort> = emptyList(),
    ) = shownTable(fieldsWith(), sort, choices)

    private fun ShownTable.servers() = columns.first().cells.map { it.display.text }

    private fun serversOf(choices: TableChoices) = shown(choices).servers()
}
