package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A field for each row.
 *
 * Some cases are ported from public/app/features/transformers/rowsToFields/rowsToFields.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class RowsToFieldsTest {
    private val name = texts("Name", "Temperature")
    private val value = numbers("Value", 10)

    @Test
    fun `takes the minimum and the maximum from other fields`() {
        val input =
            frameOf(
                texts("Name", "Temperature", "Pressure"),
                numbers("Value", 10, 200),
                texts("Unit", "degree", "pressurebar"),
                numbers("Miiin", 3, 100),
                texts("max", "15", "200"),
            )

        val expected =
            frameOf(
                numbers("Temperature", 10).copy(options = FieldOptions(unit = "degree", min = 3.0, max = 15.0)),
                numbers("Pressure", 200).copy(options = FieldOptions(unit = "pressurebar", min = 100.0, max = 200.0)),
                refId = "rowsToFields-A",
            )
        assertEquals(
            listOf(expected),
            listOf(input)
                .after(ROWS_TO_FIELDS, options = """{"mappings": [{"fieldName": "Miiin", "handlerKey": "min"}]}"""),
        )
    }

    @Test
    fun `the options choose the field of the name and that of the value`() {
        val fields =
            fieldsOf(
                texts("Name", "Ignore"),
                texts("SensorName", "Temperature"),
                value,
                numbers("SensorReading", 100),
                options =
                    """
                    {"mappings": [
                                            {"fieldName": "SensorName", "handlerKey": "field.name"},
                                            {"fieldName": "SensorReading", "handlerKey": "field.value"}
                                        ]}
                    """.trimIndent(),
            )

        assertEquals(listOf(numbers("Temperature", 100).labeled("Name" to "Ignore", "Value" to "10")), fields)
    }

    @Test
    fun `takes a color`() {
        val field = fieldsOf(name, value, texts("Color", "blue")).single()

        assertEquals(FieldColor(mode = "fixed", fixed = "blue"), field.options.color)
    }

    @Test
    fun `takes the first threshold, and the second one is a label`() {
        val field = fieldsOf(name, value, texts("threshold1", "30"), texts("threshold2", "500")).single()

        val expected = Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(start = 30.0, color = "red")))
        assertEquals(expected, field.options.thresholds)
        assertEquals(mapOf("threshold2" to "500"), field.labels)
    }

    @Test
    fun `the other text fields are labels`() {
        val fields =
            fieldsOf(
                texts("Name", "Temperature", "Pressure").labeled("job" to "a"),
                numbers("Value", 10, 200),
                texts("City", "Stockholm", null),
            )

        assertEquals(listOf(mapOf("job" to "a", "City" to "Stockholm"), mapOf("job" to "a")), fields.map { it.labels })
    }

    @Test
    fun `does not choose an ignored field`() {
        val field =
            fieldsOf(
                name,
                value,
                texts("City", "Stockholm"),
                numbers("Value2", 20),
                options =
                    """
                    {"mappings": [
                                            {"fieldName": "Name", "handlerKey": "__ignore"},
                                            {"fieldName": "Value", "handlerKey": "__ignore"}
                                        ]}
                    """.trimIndent(),
            ).single()

        assertEquals(numbers("Stockholm", 20), field)
    }

    @Test
    fun `a number can be the name`() {
        val fields =
            fieldsOf(
                numbers("SensorID", 10, 20, null),
                numbers("Value", 1, 2, 3),
                options =
                    """
                    {"mappings": [
                                            {"fieldName": "SensorID", "handlerKey": "field.name"},
                                            {"fieldName": "Value", "handlerKey": "field.value"}
                                        ]}
                    """.trimIndent(),
            )

        assertEquals(listOf(numbers("10", 1), numbers("20", 2), numbers("null", 3)), fields)
    }

    @Test
    fun `a frame without a name or a value stays as it is`() {
        val input = listOf(frameOf(value), frameOf(name))

        assertEquals(input, input.after(ROWS_TO_FIELDS))
    }

    private fun fieldsOf(
        vararg fields: Field,
        options: String = "{}",
    ): List<Field> = listOf(frameOf(*fields)).after(ROWS_TO_FIELDS, options).single().fields

    private companion object {
        const val ROWS_TO_FIELDS = "rowsToFields"
    }
}
