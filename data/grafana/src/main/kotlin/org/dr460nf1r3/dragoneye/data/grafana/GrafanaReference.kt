package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private const val ID = "grafana"
private val NAMES = setOf(ID, "-- Grafana --")
private val TYPES = setOf(ID, "datasource")

/**
 * True for a reference to the data source that is a part of Grafana. Grafana 13.4.0 gives it the UID `grafana` and the
 * name `-- Grafana --` (`pkg/tsdb/grafanads/grafana.go`). A reference finds it by one of them, or by the type `grafana`
 * or `datasource` without a UID (`getInstanceSettings` in `public/app/features/plugins/datasource_srv.ts`).
 */
internal val JsonElement?.isGrafana: Boolean
    get() =
        when (this) {
            is JsonPrimitive -> contentOrNull in NAMES
            is JsonObject -> filledText("uid")?.let(NAMES::contains) ?: (text("type") in TYPES)
            is JsonArray, null -> false
        }
