package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.dr460nf1r3.dragoneye.core.assistant.read.QueryDataSource
import org.dr460nf1r3.dragoneye.core.assistant.read.QueryLogs
import org.dr460nf1r3.dragoneye.core.assistant.read.ReadPanel
import org.dr460nf1r3.dragoneye.core.assistant.read.ReadStackHealth
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestNotificationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class InputSchemaTest {
    @Test
    fun `describes the type, the values and the meaning of each field`() {
        val schema = schemaOf(QueryLogs.Input.serializer().descriptor)

        assertEquals(setOf("expression"), schema.required())
        val fields = schema.getValue("properties").jsonObject
        assertEquals(setOf("expression", "from", "to", "limit", "kind"), fields.keys)
        assertEquals("integer", fields.type("limit"))
        assertEquals(
            listOf("INSTANT", "RANGE").map(::JsonPrimitive),
            fields
                .field("kind")
                .getValue("enum")
                .jsonArray
                .toList(),
        )
        assertEquals(JsonPrimitive(TIME_MEANING), fields.field("from")["description"])
        assertEquals(JsonPrimitive(false), schema["additionalProperties"])
    }

    @Test
    fun `describes lists, maps and classes inside a field`() {
        val variables =
            schemaOf(ReadPanel.Input.serializer().descriptor).getValue("properties").jsonObject.field("variables")
        val texts = Json.parseToJsonElement("""{"type": "array", "items": {"type": "string"}}""")
        assertEquals("object" to texts, variables.type() to variables["additionalProperties"])

        val rules = schemaOf(SuggestNotificationRule.Input.serializer().descriptor)
        val loudness =
            rules
                .getValue("properties")
                .jsonObject
                .field("severities")
                .getValue("items")
                .jsonObject
        assertEquals(setOf("severity", "usual", "quiet"), loudness.required())
        assertEquals(emptySet<String>(), rules.required())
    }

    /** The form of the query depends on the data source, so a schema for its content would refuse a correct one. */
    @Test
    fun `an object of a data source can have any content`() {
        val fields = schemaOf(QueryDataSource.Input.serializer().descriptor).getValue("properties").jsonObject

        assertEquals(setOf("type", "description"), fields.field("query").keys)
        assertEquals("object", fields.type("query"))
    }

    @Test
    fun `a tool without a field still has an object`() {
        val schema = schemaOf(ReadStackHealth.Input.serializer().descriptor)

        assertEquals("object" to JsonObject(emptyMap()), schema.type() to schema["properties"])
        assertEquals(emptySet<String>(), schema.required())
    }

    /** Some servers send no text for an empty input. */
    @Test
    fun `an empty text is an empty input, and a deep one is refused`() {
        assertEquals(SuggestNotificationRule.Input(), readInput(SuggestNotificationRule.Input.serializer(), " "))

        val deep = """{"severities": ${"[".repeat(5_000)}"""
        val failure =
            assertThrows(ToolFailure::class.java) { readInput(SuggestNotificationRule.Input.serializer(), deep) }
        assertEquals("The input is too long.", failure.reason)
    }

    private fun JsonObject.required() = (getValue("required") as JsonArray).map { it.jsonPrimitive.content }.toSet()

    private fun JsonObject.field(name: String) = getValue(name).jsonObject

    private fun JsonObject.type(name: String) = field(name).type()

    private fun JsonObject.type() = getValue("type").jsonPrimitive.content
}
