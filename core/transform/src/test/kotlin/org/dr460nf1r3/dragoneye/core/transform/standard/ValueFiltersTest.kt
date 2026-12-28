package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.raw
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Each kind of filter for a value.
 * Ported from packages/grafana-data/src/transformations/matchers/valueMatchers/equalMatchers.test.ts,
 * nullMatchers.test.ts, numericMatchers.test.ts, rangeMatchers.test.ts, regexMatchers.test.ts, setMatchers.test.ts
 * and substringMatchers.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class ValueFiltersTest {
    private val mixed = texts("v", "23", null, "10", "asd", "")
    private val numbers = numbers("v", 23, null, 10, 11, 0)

    @Test
    fun `a text with a number is equal to the number`() {
        check(numbers, "equal" to """"value": 23""", 23.0)
        check(numbers, "equal" to """"value": "23"""", 23.0)
        check(mixed, "equal" to """"value": 23""", "23")
        check(mixed, "equal" to """"value": "asd"""", "asd")
        check(mixed, "equal" to """"value": """"", "")
        check(numbers, "equal" to """"value": """"", 0.0)
        check(numbers, "equal" to """"value": null""", null)
        check(mixed, "notEqual" to """"value": 23""", null, "10", "asd", "")
        check(flags("v", listOf(true, false, null)), "equal" to """"value": true""", true)
        check(times("v", 5, 6), "equal" to """"value": "5"""", 5L)
    }

    @Test
    fun `finds missing values`() {
        check(mixed, "isNull" to "", null)
        check(mixed, "isNotNull" to "", "23", "10", "asd", "")
    }

    @Test
    fun `compares sizes and counts a missing value as zero`() {
        check(numbers, "greater" to """"value": 11""", 23.0)
        check(numbers, "greaterOrEqual" to """"value": 11""", 23.0, 11.0)
        check(numbers, "lower" to """"value": 11""", null, 10.0, 0.0)
        check(numbers, "lowerOrEqual" to """"value": "11"""", null, 10.0, 11.0, 0.0)
        check(mixed, "greater" to """"value": 9""", "23", "10")
        check(mixed, "greater" to """"value": "2"""", "23")
        check(numbers("v", Double.NaN, 1), "lower" to """"value": 5""", 1.0)
        check(numbers, "lower" to "")
        check(numbers, "greater" to """"value": "many"""")
    }

    @Test
    fun `finds texts without the case`() {
        val cities = texts("v", "Berlin", "bern", null, "", "Rome")

        check(cities, "substring" to """"value": "BER"""", "Berlin", "bern")
        check(
            cities,
            "substring" to """"value": """"",
            "Berlin",
            "bern",
            null,
            "",
            "Rome",
        )
        check(cities, "notSubstring" to """"value": "BER"""", "Rome")
        check(cities, "notSubstring" to """"value": """"")
        check(numbers, "substring" to """"value": "2"""")
    }

    @Test
    fun `a regular expression never matches a missing value`() {
        check(mixed, "regex" to """"value": ".*"""", "23", "10", "asd", "")
        check(mixed, "regex" to """"value": "null"""")
        check(mixed, "regex" to """"value": "\\d+"""", "23", "10")
        check(numbers, "regex" to """"value": "^1"""", 10.0, 11.0)
        check(texts("v", "a/b", "ab"), "regex" to """"value": "a/b"""", "a/b")
        assertEquals("The app cannot read the regular expression /[/.", problemOf("regex" to """"value": "[""""))
        assertEquals("The filter other does not exist.", problemOf("other" to ""))
    }

    @Test
    fun `a range is exclusive unless the options say it`() {
        val values = numbers("v", -1, 0, 1, 2, 3)

        check(values, "between" to """"from": 0, "to": 2""", 1.0)
        check(
            values,
            "between" to """"from": 0, "to": 2, "inclusive": true""",
            0.0,
            1.0,
            2.0,
        )
        check(values, "between" to """"from": 1, "to": 1, "inclusive": true""", 1.0)
        check(values, "between" to """"from": 2, "to": 0, "inclusive": true""")
        check(numbers("v", -0.0), "between" to """"from": 0, "to": 1, "inclusive": true""", -0.0)
        check(
            numbers("v", 1, 1.5, 2, 3, 3.5),
            "between" to """"from": "1.9", "to": "3.9"""",
            1.5,
            2.0,
        )
        check(
            times("v", 1000, 1500, 2000),
            "between" to """"from": "1000", "to": "2000"""",
            1500L,
        )
    }

    @Test
    fun `a missing limit finds nothing unless the range can be open`() {
        val values = numbers("v", -1, 0, 1, 2)

        listOf(""""to": 2""", """"from": 0""", "", """"from": "invalid", "to": 2""", """"from": 1, "inclusive": true""")
            .forEach { check(values, "between" to it) }
        check(values, "between" to """"allowOpenBounds": true, "from": 1""", 2.0)
        check(
            values,
            "between" to """"allowOpenBounds": true, "from": 1, "inclusive": true""",
            1.0,
            2.0,
        )
        check(values, "between" to """"allowOpenBounds": true, "to": 1""", -1.0, 0.0)
        check(values, "between" to """"allowOpenBounds": true""", -1.0, 0.0, 1.0, 2.0)
        check(values, "between" to """"allowOpenBounds": true, "from": "invalid"""")
    }

    @Test
    fun `the options decide about missing and infinite values of a range`() {
        val infinite = Double.POSITIVE_INFINITY
        val values = numbers("v", null, Double.NaN, infinite, 0, 1, 2)
        val range = """"from": 0, "to": 1, "inclusive": true"""

        check(values, "between" to range, null, 0.0, 1.0)
        check(values, "between" to """$range, "includeMissing": false""", 0.0, 1.0)
        check(
            values,
            "between" to """$range, "includeMissing": true""",
            null,
            Double.NaN,
            infinite,
            0.0,
            1.0,
        )
        check(texts("v", "", "1", "2"), "between" to range, "", "1")
        check(texts("v", "", "1"), "between" to """$range, "includeMissing": false""")
        val open = """"allowOpenBounds": true, "includeMissing": true"""
        check(values, "between" to open, null, Double.NaN, infinite)
    }

    @Test
    fun `a set has the values with their type`() {
        check(numbers, "inSet" to """"values": [10, 23, "11"]""", 23.0, 10.0)
        check(numbers, "inSet" to """"values": [null, 10]""", null, 10.0)
        check(mixed, "inSet" to """"values": ["23", 10]""", "23")
        check(mixed, "inSet" to """"values": [""], "includeMissing": false""", "")
        check(
            mixed,
            "inSet" to """"values": ["23"], "includeMissing": true""",
            "23",
            null,
        )
        check(times("v", 5, 6), "inSet" to """"values": [6]""", 6L)
        check(flags("v", listOf(true, false)), "inSet" to """"values": [false]""", false)
        check(numbers, "inSet" to """"values": []""")
        val reason = problemOf("inSet" to """"values": ["1"], "mode": "display"""")
        assertEquals("A filter for formatted values is not supported.", reason)
    }

    private fun check(
        field: Field,
        filter: Pair<String, String>,
        vararg expected: Any?,
    ) {
        val found =
            listOf(frameOf(field))
                .after(id = "filterByValue", options = optionsOf(filter))
                .single()
                .fields
                .single()
        assertEquals("$filter", expected.toList(), found.column.raw)
    }

    private fun problemOf(filter: Pair<String, String>) =
        listOf(frameOf(numbers)).problemOf(id = "filterByValue", options = optionsOf(filter))

    private fun optionsOf(filter: Pair<String, String>): String {
        val (id, options) = filter
        return """{"filters": [{"fieldName": "v", "config": {"id": "$id", "options": {$options}}}]}"""
    }
}
