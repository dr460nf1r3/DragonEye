package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

/** The types that show how values spread over time. Null for any other type. */
internal fun distributionOf(
    type: String,
    options: JsonObject,
): PanelContent? =
    when (type) {
        "histogram" -> histogramOf(options)
        "state-timeline" -> stateTimelineOf(options)
        "status-history" -> statusHistoryOf(options)
        else -> null
    }

private fun histogramOf(options: JsonObject): HistogramContent {
    val defaults = HistogramContent(PanelContentParser.legendOf(options))
    return defaults.copy(
        bucketCount = options.whole("bucketCount")?.takeIf { it > 0 } ?: defaults.bucketCount,
        bucketSize = options.number("bucketSize")?.takeIf { it > 0 },
        bucketOffset = options.number("bucketOffset") ?: defaults.bucketOffset,
        isCombined = options.flag("combine") == true,
    )
}
