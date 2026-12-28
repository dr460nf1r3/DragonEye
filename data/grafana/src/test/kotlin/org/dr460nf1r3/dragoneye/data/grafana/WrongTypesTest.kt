package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** Another program or an old Grafana can write each option in a form that the app does not expect. */
class WrongTypesTest {
    private val parser = PanelParser(Fixtures.names, hasLoki = true)
    private val options = json(recorded("panel-options"))
    private val wrongValues =
        listOf("\"text\"", "5", "true", "null", "[]", "{}", "[\"text\"]", """{"a": "b"}""")
            .map(Json::parseToJsonElement)

    /** The file has the options of each type with all fields that the app reads. */
    @Test
    fun `an option of the wrong JSON type is ignored and never stops the dashboard`() {
        val wrong =
            options.flatMap { (type, source) ->
                val expected = contentOf(type, source)
                val paths = source.paths().filterNot { path -> CALCULATION in path && REDUCE_OPTIONS in path }
                paths.flatMap { path ->
                    wrongValues
                        .filterNot { value -> isSame(expected, type, source.with(path, value)) }
                        .map { "$type ${path.joinToString(".")} = $it" }
                }
            }

        assertEquals(emptyList<String>(), wrong)
    }

    /** The panel says that it has no drawing, because another calculation would show a wrong value. */
    @Test
    fun `an unknown calculation is never replaced by another one`() {
        val unknown = json("""{"$REDUCE_OPTIONS": {"$CALCULATION": ["text"]}}""")

        assertEquals(PanelContent.Unsupported::class.java, contentOf("piechart", unknown))
    }

    private fun isSame(
        expected: Class<*>,
        type: String,
        options: JsonElement,
    ) = runCatching { contentOf(type, options) }.getOrNull() == expected

    private fun contentOf(
        type: String,
        options: JsonElement,
    ): Class<*> {
        val panel =
            json("""{"type": "$type", "options": $options, "fieldConfig": {"defaults": {"custom": $options}}}""")
        return parser.parse(panel, PanelKey("1")).content.javaClass
    }

    private companion object {
        const val REDUCE_OPTIONS = "reduceOptions"
        const val CALCULATION = "calcs"
    }
}
