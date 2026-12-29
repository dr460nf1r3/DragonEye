package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Each row changes another field.
 *
 * Some cases are ported from public/app/features/transformers/configFromQuery/configFromQueryDynamic.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class ConfigFromRowsTest {
    private val names = texts("Field Name", "col1", "col2", "col3")
    private val config =
        frameOf(
            names,
            numbers("Max", 1, 10, 20),
            texts("Color", "red", "yellow", null),
            texts("Display Name", "The Red", null, null),
        )
    private val series =
        frameOf(
            times("col1", 1, 2, 3),
            numbers("Something", 2, 3, 4).shownAs("col2"),
            numbers("col3", 2, 3, 4),
            numbers("col4", 2, 3, 4),
            name = "throughput",
            refId = "B",
        )

    @Test
    fun `each row changes the field that it names`() {
        val display = """{"fieldName": "Display Name", "handlerKey": "displayName"}"""
        val changed = listOf(config, series).after(CONFIG, options = optionsWith(display)).single()

        val expected =
            listOf(
                FieldOptions(max = 1.0, color = FieldColor("fixed", fixed = "red"), displayName = "The Red"),
                FieldOptions(max = 10.0, color = FieldColor("fixed", fixed = "yellow"), displayName = "col2"),
                FieldOptions(max = 20.0),
                FieldOptions(),
            )
        assertEquals(expected, changed.fields.map { it.options })
        assertEquals("throughput", changed.name)
    }

    @Test
    fun `does not take an ignored field`() {
        val changed =
            listOf(config, series)
                .after(CONFIG, options = optionsWith("""{"fieldName": "Color", "handlerKey": "__ignore"}"""))

        assertEquals(List(4) { null }, changed.single().fields.map { it.options.color })
        assertEquals(
            1.0,
            changed.single().optionsOfFirst().max,
        )
    }

    @Test
    fun `changes nothing without another frame or a name`() {
        assertEquals(listOf(config), listOf(config).after(CONFIG, options = optionsWith("")))
        assertEquals(
            listOf(config, series),
            listOf(config, series)
                .after(
                    CONFIG,
                    options = """{"configRefId": "A", "applyTo": {"id": "dynamic_field_name"}}""",
                ),
        )
    }

    @Test
    fun `the names must be texts that are there one time`() {
        val twice = frameOf(texts("Field Name", "a", "a"))

        assertEquals("Invalid Source Field", problemOf(frameOf(numbers("Field Name", 1))))
        assertEquals("Invalid Source Field", problemOf(frameOf(texts("Name", "a"))))
        assertEquals("Config query returned duplicate rows for field 'a'", problemOf(twice))
    }

    private fun Frame.optionsOfFirst() = fields.first().options

    private fun problemOf(config: Frame): String? = listOf(config, series).problemOf(CONFIG, options = optionsWith(""))

    private fun optionsWith(mapping: String): String =
        """
        {
                    "configRefId": "A",
                    "applyTo": {"id": "dynamic_field_name", "options": "Field Name"},
                    "mappings": [$mapping]
                }
        """.trimIndent()

    private companion object {
        const val CONFIG = "configFromData"
    }
}
