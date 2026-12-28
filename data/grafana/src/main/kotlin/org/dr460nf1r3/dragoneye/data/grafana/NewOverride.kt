package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val MATCHER = "matcher"
private const val PROPERTIES = "properties"

/** An override with one [property] that a migration adds to the options of the fields. */
internal class NewOverride(
    private val matcher: JsonObject,
    private val property: String,
    private val value: JsonElement,
) {
    val json: JsonObject
        get() {
            val properties = JsonObject(mapOf("id" to JsonPrimitive(property), "value" to value))
            return JsonObject(mapOf(MATCHER to matcher, PROPERTIES to JsonArray(listOf(properties))))
        }

    fun isIn(override: JsonObject): Boolean {
        val other = override.group(MATCHER)
        return other.text("id") == matcher.text("id") && other["options"] == matcher["options"] &&
            override.groups(PROPERTIES).any { it.text("id") == property }
    }
}
