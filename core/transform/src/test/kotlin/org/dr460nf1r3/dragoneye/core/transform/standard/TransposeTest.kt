package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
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
 * Ported from packages/grafana-data/src/transformations/transformers/transpose.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class TransposeTest {
    private val environments = texts("env", "dev", "prod")

    @Test
    fun `numbers stay numbers and the texts become labels`() {
        val frame = frameOf(environments, numbers("january", 11, 12), numbers("february", 6, null), name = "A")

        val expected =
            frameOf(
                texts("Field", "january", "february"),
                numbers("Value", 11, 6).labeled("env" to "dev"),
                numbers("Value", 12, null).labeled("env" to "prod"),
                name = "A",
                refId = "transpose-A",
            )
        assertEquals(listOf(expected), listOf(frame).after("transpose"))
    }

    @Test
    fun `different types become texts and the names are those that a field shows`() {
        val frame =
            frameOf(environments, numbers("january", 11, 12), texts("metricName", "metricA", null).shownAs("type"))

        val expected =
            listOf(
                texts("Field", "january", "type"),
                texts("Value", "11", "metricA").labeled("env" to "dev"),
                texts("Value", "12", "").labeled("env" to "prod"),
            )
        assertEquals(expected, fieldsAfter(frame))
    }

    @Test
    fun `without texts or times in front each row has its number`() {
        val frame = frameOf(numbers("A", 1, 5), numbers("B", 2, 6))

        val expected =
            listOf(
                texts("NewField", "A", "B"),
                numbers("New", 1, 2).labeled("row" to "1"),
                numbers("New", 5, 6).labeled("row" to "2"),
            )
        assertEquals(expected, fieldsAfter(frame, """{"firstFieldName": "NewField", "restFieldsName": "New"}"""))
    }

    @Test
    fun `times become labels as plain numbers`() {
        val frame = frameOf(times("time", 1000, 2000), numbers("value", 1, 2))

        val expected =
            listOf(
                texts("Field", "value"),
                numbers("Value", 1).labeled("time" to "1000"),
                numbers("Value", 2).labeled("time" to "2000"),
            )
        assertEquals(expected, fieldsAfter(frame))
    }

    @Test
    fun `an empty text gets the value of the options`() {
        val frame = frameOf(texts("A", "apple", null), texts("B", null, "orange"))
        val cases = mapOf("zero" to "0", "empty" to "", "true" to "true", "false" to "false", "null" to null)

        cases.forEach { (option, text) ->
            val expected =
                listOf(
                    texts("Field", "B"),
                    texts("Value", text).labeled("A" to "apple"),
                    texts("Value", "orange").labeled("A" to (text ?: "null")),
                )
            assertEquals(option, expected, fieldsAfter(frame, """{"emptyValue": "$option"}"""))
        }
    }

    @Test
    fun `an empty frame stays and a long one is an error`() {
        val long = frameOf(numbers("n", *Array(5_000) { it }))

        assertEquals(listOf(frameOf()), listOf(frameOf()).after("transpose"))
        assertEquals("The result has more than 5000 columns.", listOf(long).problemOf("transpose"))
    }

    private fun fieldsAfter(
        frame: Frame,
        options: String = "{}",
    ): List<Field> = listOf(frame).after("transpose", options).single().fields
}
