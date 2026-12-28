package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent

/** The types of the core of Grafana that have their options in files of their own, or none. Null for any other type. */
internal fun undrawnTypeOf(
    type: String,
    panel: JsonObject,
): PanelContent? = chartOf(type, panel) ?: listingOf(type) ?: diagramOf(type)

private fun chartOf(
    type: String,
    panel: JsonObject,
): PanelContent? =
    when (type) {
        "heatmap" -> {
            HeatmapContent
        }

        "histogram" -> {
            HistogramContent
        }

        "status-history" -> {
            StatusHistoryContent
        }

        "piechart" -> {
            PieChartContent
        }

        "barchart" -> {
            BarChartContent
        }

        "trend" -> {
            trendOf(panel.group("options"))
        }

        "xychart" -> {
            XyChartContent
        }

        "candlestick" -> {
            CandlestickContent
        }

        else -> {
            null
        }
    }

private fun listingOf(type: String): PanelContent? =
    when (type) {
        "alertlist" -> {
            AlertListContent
        }

        "dashlist" -> {
            DashboardListContent
        }

        "annolist" -> {
            AnnotationListContent
        }

        "news" -> {
            NewsContent
        }

        "logs" -> {
            LogsContent
        }

        "logstable" -> {
            LogsTableContent
        }

        else -> {
            null
        }
    }

private fun diagramOf(type: String): PanelContent? =
    when (type) {
        "nodeGraph" -> {
            NodeGraphContent
        }

        "geomap" -> {
            GeomapContent
        }

        "canvas" -> {
            CanvasContent
        }

        "flamegraph" -> {
            FlameGraphContent
        }

        "traces" -> {
            TracesContent
        }

        else -> {
            null
        }
    }
