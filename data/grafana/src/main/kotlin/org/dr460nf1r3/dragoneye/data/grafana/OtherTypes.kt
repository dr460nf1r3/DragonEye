package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val OPTIONS = "options"

/** The types of the core of Grafana that have their options in files of their own. Null for any other type. */
internal fun otherTypeOf(
    type: String,
    panel: JsonObject,
): PanelContent? = chartOf(type, panel.group(OPTIONS)) ?: listingOf(type, panel)

private fun chartOf(
    type: String,
    options: JsonObject,
): PanelContent? =
    when (type) {
        "trend" -> {
            trendOf(options)
        }

        in XY_CHART_TYPES -> {
            xyChartOf(options)
        }

        "candlestick" -> {
            candlestickOf(options)
        }

        else -> {
            null
        }
    }

private fun listingOf(
    type: String,
    panel: JsonObject,
): PanelContent? =
    when (type) {
        "alertlist" -> {
            alertListOf(panel.group(OPTIONS))
        }

        "dashlist" -> {
            dashboardListOf(panel)
        }

        "annolist" -> {
            annotationListOf(panel.group(OPTIONS))
        }

        "news" -> {
            newsOf(panel.group(OPTIONS))
        }

        LOGS_TABLE -> {
            logsTableOf(panel.group(OPTIONS))
        }

        else -> {
            null
        }
    }
