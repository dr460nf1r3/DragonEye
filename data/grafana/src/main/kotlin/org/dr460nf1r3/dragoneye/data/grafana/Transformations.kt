package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation

private val QUERY_TOPICS = setOf(null, "series")

/** The transformations that change the result of the queries. Those of annotations and alert states do not. */
internal fun transformationsOf(panel: JsonObject): List<Transformation> =
    panel
        .groups("transformations")
        .filter { it.flag("disabled") != true && it.text("topic") in QUERY_TOPICS }
        .mapNotNull { transformation ->
            transformation.filledText("id")?.let { id ->
                Transformation(
                    id = id,
                    options = transformation.group("options"),
                    filter = transformation["filter"] as? JsonObject,
                )
            }
        }
