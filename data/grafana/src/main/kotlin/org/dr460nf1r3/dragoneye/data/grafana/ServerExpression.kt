package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.model.SERVER_EXPRESSION_SOURCE

// The number is from old versions of Grafana.
private val EXPRESSION_NAMES = setOf(SERVER_EXPRESSION_SOURCE, "Expression", "-100")

/**
 * Checks if the [reference] to a data source means that Grafana calculates the query. One of the type and the UID is
 * enough, because an exported dashboard has the name of an input as the UID.
 *
 * Ported from `packages/grafana-runtime/src/utils/expressionRef.ts` of Grafana 13.4.0 (Apache-2.0).
 */
internal fun isServerExpression(reference: JsonElement?): Boolean =
    when (reference) {
        is JsonPrimitive -> reference.contentOrNull in EXPRESSION_NAMES
        is JsonObject -> reference.text("type") in EXPRESSION_NAMES || reference.text("uid") in EXPRESSION_NAMES
        is JsonArray, null -> false
    }
