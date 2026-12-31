package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine

private val REFERENCES = setOf("datasource", "datasourceid", "datasourceuid")

// `timeRange` of a query replaces the period of the request.
private val OWN_FIELDS = REFERENCES + setOf("refid", "intervalms", "maxdatapoints", "timerange")

/**
 * The [query] without the fields that the app sets itself, so the model cannot choose another data source with them.
 * A plugin in Go reads a field also with other capital letters. A reference inside another field is an error, because
 * the query can mean something else without it.
 */
internal fun withoutReference(query: JsonObject): JsonObject {
    val own = JsonObject(query.filterKeys { it.lowercase() !in OWN_FIELDS })
    own.values.firstNotNullOfOrNull(::nestedReference)?.let {
        fail("The query has the field `${shortLine(it)}` inside another one. The app sets the data source itself.")
    }
    return own
}

private fun nestedReference(element: JsonElement): String? =
    when (element) {
        is JsonObject -> {
            element.keys.find { it.lowercase() in REFERENCES } ?: element.values.firstNotNullOfOrNull(::nestedReference)
        }

        is JsonArray -> {
            element.firstNotNullOfOrNull(::nestedReference)
        }

        is JsonPrimitive -> {
            null
        }
    }
