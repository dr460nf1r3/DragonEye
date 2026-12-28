package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

/** The types that show how values spread over time. Null for any other type. */
internal fun distributionOf(
    type: String,
    options: JsonObject,
): PanelContent? =
    when (type) {
        "state-timeline" -> stateTimelineOf(options)
        "status-history" -> statusHistoryOf(options)
        else -> null
    }
