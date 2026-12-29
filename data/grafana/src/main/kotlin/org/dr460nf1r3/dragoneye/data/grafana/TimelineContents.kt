package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueAlignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent

private const val DEFAULT_SHARE = 0.9

private val VISIBILITIES = mapOf("always" to ValueVisibility.ALWAYS, "never" to ValueVisibility.NEVER)
private val ALIGNMENTS = mapOf("center" to ValueAlignment.CENTER, "right" to ValueAlignment.RIGHT)

internal fun stateTimelineOf(options: JsonObject): StateTimeline =
    StateTimeline(
        isMergingEqualValues = options.flag("mergeValues") != false,
        valueVisibility = visibilityOf(options),
        legend = PanelContentParser.legendOf(options),
        rowHeight = options.share("rowHeight"),
        valueAlignment = ALIGNMENTS[options.text("alignValue")] ?: ValueAlignment.LEFT,
        rowsPerPage = pageOf(options),
    )

internal fun statusHistoryOf(options: JsonObject): StatusHistoryContent =
    StatusHistoryContent(
        legend = PanelContentParser.legendOf(options),
        columnWidth = options.share("colWidth"),
        rowHeight = options.share("rowHeight"),
        valueVisibility = visibilityOf(options),
        rowsPerPage = pageOf(options),
    )

private fun visibilityOf(options: JsonObject) = VISIBILITIES[options.text("showValue")] ?: ValueVisibility.AUTO

private fun pageOf(options: JsonObject) = options.whole("perPage")?.takeIf { it > 0 }

private fun JsonObject.share(name: String) =
    (number(name) ?: DEFAULT_SHARE).coerceIn(minimumValue = 0.0, maximumValue = 1.0)
