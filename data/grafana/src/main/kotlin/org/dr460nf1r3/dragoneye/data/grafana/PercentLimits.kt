package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions

private const val VERSION_WITHOUT_LIMITS = 8.0
private val SINGLE_VALUE_PANELS = setOf("stat", "gauge", "bargauge")
private val LIMITS = mapOf("percent" to 100.0, "percentunit" to 1.0)
private val VERSION = Regex("""^[0-9]+(?:\.[0-9]+)?""")

/**
 * Before Grafana 8 a percentage always went from 0 to 100 percent. A panel without a version counts as older.
 * Ported from `packages/grafana-ui/src/components/SingleStatShared/SingleStatBaseOptions.ts` of Grafana 13.4.0
 * (Apache-2.0).
 */
internal fun FieldOptions.withPercentLimits(panel: JsonObject): FieldOptions {
    val limit = LIMITS[unit]
    val isOld = panel.pluginVersion(default = 6.1) < VERSION_WITHOUT_LIMITS
    val hasLimits = isOld && panel.text("type") in SINGLE_VALUE_PANELS
    return if (limit == null || !hasLimits) this else copy(min = min ?: 0.0, max = max ?: limit)
}

/** The version of Grafana that saved the panel. A script that writes a dashboard often leaves it out. */
internal fun JsonObject.pluginVersion(default: Double): Double =
    VERSION.find(text("pluginVersion").orEmpty())?.run { value.toDouble() } ?: default
