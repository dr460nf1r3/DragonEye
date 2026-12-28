package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.fieldOf
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/groupingToMatrix.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class GroupingToMatrixTest {
    private val columns = texts("Column", "C1", "C1", "C2")
    private val rows = texts("Row", "R1", "R2", "R1")
    private val options = """{"columnField": "Column", "rowField": "Row", "valueField": "Temp"}"""

    @Test
    fun `the default is a matrix of the times`() {
        val time = times("Time", 1000, 1001, 1002).copy(options = FieldOptions(unit = "s"))

        val expected =
            listOf(
                time.copy(name = "Time\\Time"),
                numbers("1000", 1, null, null),
                numbers("1001", null, 2, null),
                numbers("1002", null, null, 3),
            )
        val matrix = listOf(frameOf(time, numbers("Value", 1, 2, 3), name = "A")).after("groupingToMatrix")
        assertEquals(listOf(Frame("", null, expected)), matrix)
    }

    @Test
    fun `makes a column of each value with the options of the values`() {
        val celsius = FieldOptions(unit = "celsius")
        val value = numbers("Temp", 1, 4, 5).copy(options = celsius).labeled("a" to "b")

        val expected =
            listOf(
                texts("Row\\Column", "R1", "R2"),
                numbers("C1", 1, 4).copy(options = celsius),
                numbers("C2", 5, null).copy(options = celsius),
            )
        assertEquals(expected, fieldsAfter(frameOf(columns, rows, value)))
        assertEquals(expected, fieldsAfter(frameOf(columns, rows, value.copy(name = "x").shownAs("Temp"))))
    }

    @Test
    fun `an empty cell has the value of the options`() {
        val cases =
            mapOf(
                "zero" to
                    listOf(
                        numbers("C2", 5, 0),
                        texts("C2", "x", "0"),
                        flags("C2", listOf(true, null)).empty("0"),
                    ),
                "true" to
                    listOf(
                        numbers("C2", 5, null).empty("true"),
                        texts("C2", "x", "true"),
                        flags("C2", listOf(true, true)),
                    ),
                "false" to
                    listOf(
                        numbers("C2", 5, null).empty("false"),
                        texts("C2", "x", "false"),
                        flags("C2", listOf(true, false)),
                    ),
                "null" to listOf(numbers("C2", 5, null), texts("C2", "x", null), flags("C2", listOf(true, null))),
                "empty" to listOf(numbers("C2", 5, null), texts("C2", "x", ""), flags("C2", listOf(true, null))),
            )
        val values =
            listOf(numbers("Temp", 1, 4, 5), texts("Temp", "v", "w", "x"), flags("Temp", listOf(true, true, true)))

        cases.forEach { (empty, expected) ->
            values.zip(expected).forEach { (value, column) ->
                val fields =
                    fieldsAfter(frameOf(columns, rows, value), options.dropLast(1) + """, "emptyValue": "$empty"}""")
                assertEquals(empty, column, fields.last())
            }
        }
    }

    @Test
    fun `a missing column name is a column of its own`() {
        val gaps = texts("Column", "C1", null, "C2")

        val expected =
            listOf(
                texts("Row\\Column", "R1", "R2"),
                numbers("C1", 1, null),
                numbers("", null, 4),
                numbers("C2", 5, null),
            )
        assertEquals(expected, fieldsAfter(frameOf(gaps, rows, numbers("Temp", 1, 4, 5))))
    }

    @Test
    fun `frames in the cells stay missing`() {
        val child = listOf(frameOf(numbers("n", 1)))
        val nested = fieldOf("Temp", Column.Nested(listOf(child, null, child)))

        val fields = fieldsAfter(frameOf(columns, rows, nested), options.dropLast(1) + """, "emptyValue": "zero"}""")
        assertEquals(
            listOf(listOf(child, null), listOf(child, null)),
            fields.drop(1).map { (it.column as Column.Nested).values },
        )
    }

    @Test
    fun `the name of the source stays only beside names of texts`() {
        val value = numbers("Value", 1, 2).copy(displayName = "source")
        val byText = frameOf(texts("Time", "a", "b"), value)
        val byNumber = frameOf(numbers("Time", 10, 2.5), value)

        assertEquals(listOf("source", "source"), fieldsAfter(byText, "{}").drop(1).map { it.displayName })
        assertEquals(listOf(null, null), fieldsAfter(byNumber, "{}").drop(1).map { it.displayName })
        assertEquals(listOf("10", "2.5"), fieldsAfter(byNumber, "{}").drop(1).map { it.name })
    }

    @Test
    fun `several frames or a frame without the fields stay as they are`() {
        val frame = frameOf(columns, rows)

        assertEquals(listOf(frame), listOf(frame).after("groupingToMatrix", options))
        val two = List(2) { frameOf(times("Time", 1), numbers("Value", 1)) }
        assertEquals(two, two.after("groupingToMatrix"))
    }

    @Test
    fun `the last value of a cell wins and a large matrix is an error`() {
        val twice = frameOf(times("Time", 1, 1), numbers("Value", 1, 2))
        val large = Array(4_000) { it }

        assertEquals(numbers("1", 2), fieldsAfter(twice, "{}").last())
        val reason = listOf(frameOf(times("Time", *large), numbers("Value", *large))).problemOf("groupingToMatrix")
        assertEquals("The result has more than 5000000 cells.", reason)
    }

    private fun Field.empty(text: String) = copy(options = FieldOptions(noValue = text))

    private fun fieldsAfter(
        frame: Frame,
        options: String = this.options,
    ): List<Field> = listOf(frame).after("groupingToMatrix", options).single().fields
}
