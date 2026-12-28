package org.dr460nf1r3.dragoneye.core.dashboard.fields

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/matchers/nameMatcher.test.ts, fieldTypeMatcher.test.ts and
 * fieldValueMatcher.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class MatcherTest {
    private val names = frameOf(unnamed("A hello world"), unnamed("AAA"), unnamed("C"))
    private val paths = frameOf(unnamed("some.instance.path"), unnamed("112"), unnamed("13"))
    private val fallback =
        frameOf(
            Field(name = "time", labels = emptyMap(), displayName = null, column = Column.Times(listOf(1, 2))),
            number("UP", listOf(1.0, 2.0)).copy(labels = mapOf("__name__" to "UP")),
        )

    @Test
    fun `finds the names that fit a regular expression`() {
        assertEquals(listOf("A hello world", "AAA", "C"), names.matching(id = "byRegexp", options = "\"/.*/\""))
        assertEquals(listOf("112", "13"), paths.matching(id = "byRegexp", options = """"/^\\d+$/""""))
        assertEquals(
            listOf("some.instance.path"),
            paths.matching(id = "byRegexp", options = """"/\\b(?:\\S+?\\.)+\\S+\\b$/""""),
        )
    }

    @Test
    fun `finds one name, which is exact`() {
        assertEquals(listOf("C"), names.matching(id = "byName", options = "\"C\""))
        assertEquals(emptyList<String>(), names.matching(id = "byName", options = "\"c\""))
        assertEquals(emptyList<String>(), names.matching(id = "byName", options = "\"\""))
    }

    @Test
    fun `finds the name or the name that is shown`() {
        val frame = frameOf(unnamed("a").copy(options = FieldOptions(displayName = "LongerName")))

        assertEquals(emptyList<String>(), frame.matching(id = "byName", options = "\"c\""))
        assertEquals(listOf("a"), frame.matching(id = "byName", options = "\"a\""))
        assertEquals(listOf("a"), frame.matching(id = "byName", options = "\"LongerName\""))
    }

    @Test
    fun `finds several names, or all others`() {
        assertEquals(listOf("C"), names.matching(id = "byNames", options = """{"mode": "include", "names": ["C"]}"""))
        assertEquals(listOf("C"), names.matching(id = "byNames", options = """{"names": ["C"]}"""))
        assertEquals(emptyList<String>(), names.matching(id = "byNames", options = """{"names": ["c"]}"""))
        assertEquals(emptyList<String>(), names.matching(id = "byNames", options = """{"names": []}"""))
        assertEquals(listOf("112", "13"), paths.matching(id = "byNames", options = """{"names": ["112", "13"]}"""))
        assertEquals(
            listOf("A hello world", "AAA"),
            names.matching(id = "byNames", options = """{"mode": "exclude", "names": ["C"]}"""),
        )
    }

    @Test
    fun `finds names or a regular expression`() {
        val cases =
            mapOf(
                """{"names": ["C"]}""" to listOf("C"),
                """{"pattern": "/^AA/"}""" to listOf("AAA"),
                """{"pattern": "/^AA/", "names": ["C"]}""" to listOf("AAA", "C"),
                """{"pattern": "/c$/i", "names": ["c"]}""" to listOf("C"),
                """{"names": []}""" to emptyList(),
                """{"pattern": "/.*/"}""" to listOf("A hello world", "AAA", "C"),
            )

        cases.forEach { (options, expected) ->
            assertEquals(options, expected, names.matching(id = "byRegexpOrNames", options = options))
        }
    }

    // Older queries had the names "Time" and "Value" for each field.
    @Test
    fun `finds a field by the name that Grafana had for it before`() {
        listOf("\"Value\"" to "UP", "\"Time\"" to "time").forEach { (name, field) ->
            assertEquals(listOf(field), fallback.matching(id = "byName", options = name))
            assertEquals(listOf(field), fallback.matching(id = "byNames", options = """{"names": [$name]}"""))
        }
    }

    @Test
    fun `finds only the field with the name time if there are more times`() {
        val frame =
            frameOf(times("time"), times("Shifted Time"), number("A-series", listOf(1.0)))

        assertEquals(listOf("time"), frame.matching(id = "byName", options = "\"time\""))
        assertEquals(listOf("time"), frame.matching(id = "byName", options = "\"Time\""))
        assertEquals(
            listOf("time", "A-series"),
            frame.matching(id = "byNames", options = """{"names": ["time", "A-series"]}"""),
        )
        assertEquals(
            listOf("when"),
            frameOf(times("when"), number("a", listOf(1.0))).matching(id = "byName", options = "\"Time\""),
        )
        val typed = frameOf(times("when")).copy(type = Frame.Type.TIME_SERIES_WIDE)
        assertEquals(emptyList<String>(), typed.matching(id = "byName", options = "\"Time\""))
    }

    @Test
    fun `finds all fields of a query`() {
        assertEquals(listOf("time", "UP"), fallback.matching(id = "byFrameRefID", options = "\"A\""))
        assertEquals(emptyList<String>(), fallback.matching(id = "byFrameRefID", options = "\"B\""))
    }

    @Test
    fun `finds the fields of a type and the first ones`() {
        val frame = frameOf(unnamed("text"), times("start"), times("end"), number("load", listOf(1.0)))

        assertEquals(listOf("load"), frame.matching(id = "byType", options = "\"number\""))
        assertEquals(listOf("load"), frame.matching("numeric"))
        assertEquals(listOf("text", "load"), frame.matching(id = "byTypes", options = """["number", "string"]"""))
        assertEquals(listOf("start", "end"), frame.matching("time"))
        assertEquals(listOf("text"), frame.matching("first"))
        assertEquals(listOf("start"), frame.matching("firstTimeField"))
    }

    @Test
    fun `finds a field by the result of a calculation`() {
        val frame =
            frameOf(
                number("01", listOf(0.0, 1.0)),
                number("02", listOf(0.0, 2.0)),
                number("03", listOf(0.0, 3.0)),
                number("null", listOf(null, null)),
            )
        val cases =
            mapOf(
                """{"reducer": "allIsNull"}""" to listOf("null"),
                """{"reducer": "lastNotNull", "op": "==", "value": 1}""" to listOf("01"),
                """{"reducer": "lastNotNull", "value": 1}""" to listOf("01"),
                """{"reducer": "lastNotNull", "op": "!=", "value": 1}""" to listOf("02", "03", "null"),
                """{"reducer": "lastNotNull", "op": ">=", "value": 2}""" to listOf("02", "03"),
                """{"reducer": "lastNotNull", "op": ">", "value": 2}""" to listOf("03"),
                """{"reducer": "lastNotNull", "op": "<=", "value": 2}""" to listOf("01", "02"),
                """{"reducer": "lastNotNull", "op": "<", "value": 2}""" to listOf("01"),
                """{"reducer": "smoke"}""" to emptyList(),
                "null" to emptyList(),
            )

        cases.forEach { (options, expected) ->
            assertEquals(options, expected, frame.matching(id = "byValue", options = options))
        }
    }

    @Test
    fun `an unknown matcher and options of another type give none`() {
        listOf("""{"id": "anyMatch"}""", """{"id": "byNames", "options": 5}""", "{}").forEach { config ->
            assertEquals(config, null, matcherOf(Json.parseToJsonElement(config).jsonObject))
        }
    }

    private fun Frame.matching(
        id: String,
        options: String = "null",
    ): List<String> {
        val config = Json.parseToJsonElement("""{"id": "$id", "options": $options}""").jsonObject
        val matcher = matcherOf(config)
        return fields.filter { matcher?.matches(it, this, listOf(this)) == true }.map { it.name }
    }

    private fun unnamed(name: String) =
        Field(name = name, labels = emptyMap(), displayName = null, column = Column.Texts(emptyList()))

    private fun times(name: String) = unnamed(name).copy(column = Column.Times(listOf(1, 2)))

    private fun number(
        name: String,
        values: List<Double?>,
    ) = unnamed(name).copy(column = Column.Numbers(values))

    private fun frameOf(vararg fields: Field) = Frame(refId = "A", name = null, fields = fields.toList())
}
