package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent

/** The `options` of a trend panel. */
internal fun trendOf(options: JsonObject): TrendContent =
    TrendContent(legend = PanelContentParser.legendOf(options), xField = options.filledText("xField"))
