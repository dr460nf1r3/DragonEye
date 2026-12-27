package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject

private const val NEW_GAUGE_VERSION = 13.0

/**
 * Before Grafana 13 the option had no effect unless the thresholds gave the gauge its colour.
 * Ported from `public/app/plugins/panel/gauge/migrations.ts` of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun hasThresholdMarkers(panel: JsonObject): Boolean {
    val options = panel.group("options")
    val colorMode =
        panel
            .group("fieldConfig")
            .group("defaults")
            .group("color")
            .text("mode")
    val isIgnored = panel.isOldGauge && colorMode != "thresholds"
    return options.flag("showThresholdMarkers")?.let { it && !isIgnored } ?: true
}

/** The new gauge has more effects, which Grafana does not add to a panel of an older version. */
internal val JsonObject.isOldGauge: Boolean
    get() = group("options").filledText("shape") == null && pluginVersion(default = 8.0) < NEW_GAUGE_VERSION
