package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.fieldOf
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * One row changes all fields.
 *
 * Some cases are ported from public/app/features/transformers/configFromQuery/configFromQuery.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class ConfigFromDataTest {
    private val config =
        frameOf(
            times("Time", 1, 2, 3),
            numbers("Max", 1, 10, 50),
            numbers("Min", 1, 10, 5),
            texts("Names", "first-name", "middle", "last-name"),
        )
    private val series =
        frameOf(times("Time", 1, 2, 3), numbers("Value", 2, 3, 4).shownAs("SeriesA"), name = "cpu", refId = "B")

    @Test
    fun `changes nothing without the frame of the options`() {
        assertEquals(
            listOf(config, series),
            listOf(config, series).after(CONFIG, options = """{"configRefId": "missing"}"""),
        )
        assertEquals(listOf(config, series), listOf(config, series).after(CONFIG))
    }

    @Test
    fun `takes the last values by the names of the fields`() {
        val changed =
            listOf(config, series).after(CONFIG, options = """{"configRefId": "A", "mappings": []}""")

        val value = series.fields.last()
        val expected = value.copy(options = value.options.copy(min = 5.0, max = 50.0))
        assertEquals(listOf(series.copy(fields = listOf(series.fields.first(), expected))), changed)
    }

    @Test
    fun `changes the frame itself if it is the only one`() {
        val changed = listOf(config).after(CONFIG, options = """{"configRefId": "A"}""").single()

        assertEquals("Max", changed.fields[1].name)
        assertEquals(50.0, changed.fields[1].options.max)
    }

    @Test
    fun `the options say what a field means`() {
        assertEquals(
            FieldOptions(max = 50.0),
            optionsAfter("""{"fieldName": "Min", "handlerKey": "__ignore"}"""),
        )
        assertEquals(
            FieldOptions(max = 50.0, decimals = 5),
            optionsAfter("""{"fieldName": "Min", "handlerKey": "decimals"}"""),
        )
        assertEquals(
            FieldOptions(max = 1.0, min = 5.0),
            optionsAfter("""{"fieldName": "Max", "handlerKey": "max", "reducerId": "min"}"""),
        )
        assertEquals(
            FieldOptions(max = 50.0),
            optionsAfter("""{"fieldName": "Min", "handlerKey": null}"""),
        )
    }

    @Test
    fun `decimals are a whole number from 0 to 15`() {
        mapOf(-3 to null, 2.5 to null, 42 to null, 0 to 0, 15 to 15).forEach { (value, decimals) ->
            assertEquals("$value", decimals, optionsOf(numbers("Decimals", value)).decimals)
        }
    }

    @Test
    fun `takes a text that is a color`() {
        val colors =
            listOf(
                "green",
                "dark-red",
                "rebeccapurple",
                "transparent",
                "#f00",
                "#ff0000",
                "rgb(255, 0, 0)",
                "rgba(255, 0, 0, 0.5)",
                "hsl(120, 100%, 50%)",
                "hsla(120, 100%, 50%, 0.5)",
                "color(srgb 1 0 0 / 0.5)",
            )

        colors.forEach { color ->
            assertEquals(color, FieldColor("fixed", fixed = color), optionsOf(texts("Color", color)).color)
        }
    }

    @Test
    fun `does not take a text that is no color`() {
        val texts =
            listOf("-3", "notacolor", "ff0000", "rgb 255 0 0", "rgb(foo)", "rgb()", "#zz", "#f0", "color(lab 1 0 0)")

        texts.forEach { text -> assertNull(text, optionsOf(texts("Color", text)).color) }
        assertNull(optionsOf(numbers("Color", -3)).color)
    }

    @Test
    fun `all values together are no color`() {
        val colors = frameOf(texts("Color", "red", "red"))
        val mapping = """{"fieldName": "Color", "handlerKey": "color", "reducerId": "allValues"}"""

        assertNull(optionsAfter(mapping, colors).color)
    }

    @Test
    fun `sorts the thresholds`() {
        val thresholds =
            optionsAfter(
                """
                {"fieldName": "Max", "handlerKey": "threshold1",
                                    "handlerArguments": {"threshold": {"color": "orange"}}},
                                   {"fieldName": "Min", "handlerKey": "threshold1"}
                """.trimIndent(),
            ).thresholds

        val steps = listOf(Thresholds.Step(5.0, "red"), Thresholds.Step(50.0, "orange"))
        assertEquals(Thresholds(Thresholds.Mode.ABSOLUTE, steps), thresholds)
    }

    @Test
    fun `changes only the fields that the options name`() {
        val mapping = """{"fieldName": "Names", "handlerKey": "displayName", "reducerId": "first"}"""
        val options =
            """{"configRefId": "A", "mappings": [$mapping], "applyTo": {"id": "byName", "options": "Time"}}"""
        val fields = listOf(config, series).after(CONFIG, options).single().fields

        assertEquals(listOf("first-name", "SeriesA"), fields.map { it.options.displayName })
        assertEquals(
            "Unknown field matcher: smoke",
            listOf(config)
                .problemOf(CONFIG, options = """{"configRefId": "A", "applyTo": {"id": "smoke"}}"""),
        )
    }

    @Test
    fun `makes value mappings of all rows`() {
        val rows =
            frameOf(
                fieldOf("value", Column.Numbers(listOf(1.0, 2.5, null))),
                texts("text", "one", "two", "three"),
                texts("color", "red", null, "green"),
            )
        val mappings =
            """
            {"fieldName": "value", "handlerKey": "mappings.value"},
                           {"fieldName": "color", "handlerKey": "mappings.color"},
                           {"fieldName": "text", "handlerKey": "mappings.text"}
            """.trimIndent()

        val expected =
            listOf(
                ValueMapping.Exact("1", ValueMapping.Display(text = "one", color = "red")),
                ValueMapping.Exact("2.5", ValueMapping.Display(text = "two", color = null)),
            )
        assertEquals(FieldOptions(mappings = expected), optionsAfter(mappings, rows))
        assertEquals(
            FieldOptions(color = FieldColor("fixed", fixed = "green")),
            optionsAfter("""{"fieldName": "text", "handlerKey": "mappings.text"}""", rows),
        )
    }

    private fun optionsOf(field: Field): FieldOptions =
        listOf(frameOf(field), series).after(CONFIG, options = """{"configRefId": "A"}""").optionsOfValue()

    private fun optionsAfter(
        mappings: String,
        config: Frame = this.config,
    ): FieldOptions =
        listOf(config, series)
            .after(CONFIG, options = """{"configRefId": "A", "mappings": [$mappings]}""")
            .optionsOfValue()

    private fun List<Frame>.optionsOfValue() =
        single()
            .fields
            .last()
            .options
            .copy(displayName = null)

    private companion object {
        const val CONFIG = "configFromData"
    }
}
