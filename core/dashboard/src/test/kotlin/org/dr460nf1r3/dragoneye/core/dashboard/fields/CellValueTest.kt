package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.junit.Assert.assertEquals
import org.junit.Test

class CellValueTest {
    @Test
    fun `a column has the same values after it was split into cells`() {
        listOf(
            Column.Numbers(listOf(1.0, null, Double.NaN)),
            Column.Times(listOf(1, null)),
            Column.Texts(listOf("a", null, "")),
            Column.Booleans(listOf(true, null)),
            Column.Nested(listOf(listOf(Frame(refId = "A", name = null, fields = emptyList())), null)),
        ).forEach { column ->
            assertEquals(column, columnOf(column.cells(), column.type))
            assertEquals(column.cells(), List(column.size, column::cellAt))
        }
    }

    @Test
    fun `a cell of another type is text in a column of texts, and missing in each other one`() {
        val cells = listOf(CellValue.Number(1.0), CellValue.Text("2"), CellValue.Flag(true), CellValue.Time(3))

        assertEquals(Column.Texts(listOf("1", "2", "true", "3")), columnOf(cells, ColumnType.STRING))
        assertEquals(Column.Numbers(listOf(1.0, null, null, null)), columnOf(cells, ColumnType.NUMBER))
        assertEquals(Column.Times(listOf(null, null, null, 3)), columnOf(cells, ColumnType.TIME))
        assertEquals("1, ab", CellValue.Several(listOf(cells.first(), CellValue.Text("ab"))).plainText())
    }
}
