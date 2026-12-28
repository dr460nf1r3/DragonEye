package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.execution.expressionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.time.DEFAULT_SCRAPE_INTERVAL
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryInterval
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import kotlin.time.toKotlinDuration

/** The panels that have a time axis for the events. */
internal fun EventRequest.charts(): List<Panel> =
    resolved.rows
        .asSequence()
        .flatMap { it.panels }
        .filter { it.content is PanelContent.TimeSeries || it.content is PanelContent.StateTimeline }
        .filter { panel == null || it.key == panel }
        .toList()

internal fun EventRequest.view(): DashboardView =
    DashboardView(profile = profile, resolved = resolved, window = window, refresh = refresh, widths = emptyMap())

/** The queries that are on. Grafana does not run a query for tags that has no tag. */
internal fun EventRequest.annotationRequests(
    period: QueryPeriod,
    range: TimeRange,
): List<AnnotationRequest> {
    val dashboard = resolved.dashboard
    val values = Interpolation(resolved.variables, Globals.forDashboard(dashboard, range, period.zone))
    val active =
        queries
            .filter { it.isOn }
            .map { it.copy(name = values.label(it.name), source = interpolated(it.source, values)) }
    return active
        .filterNot { (it.source as? Source.Tagged)?.run { tags.isEmpty() } ?: false }
        .map { query ->
            val points = width.coerceAtLeast(1)
            val source = (query.source as? Source.Prometheus)?.sourceUid
            val minimum = dashboard.scrapeIntervals[source] ?: DEFAULT_SCRAPE_INTERVAL
            AnnotationRequest(
                query = query,
                dashboardUid = dashboard.uid,
                panel =
                    PanelRequest(
                        targets = emptyList(),
                        range = range,
                        intervalMilliseconds = QueryInterval.milliseconds(range, points, minimum),
                        maxDataPoints = points,
                        zone = period.zone,
                    ),
            )
        }
}

private fun EventRequest.interpolated(
    source: Source,
    values: Interpolation,
): Source =
    when (source) {
        is Source.Tagged -> {
            source.copy(tags = source.tags.flatMap(values::each).filter { it.isNotEmpty() })
        }

        is Source.Prometheus -> {
            val uid = values.source(source.sourceUid)
            if (uid == profile.prometheusUid) {
                source.copy(
                    sourceUid = uid,
                    expression = values.expression(source.expression),
                    step = source.step?.let(values::plain),
                )
            } else {
                Source.Unsupported
            }
        }

        is Source.ThisDashboard, Source.Unsupported -> {
            source
        }
    }

/** Null if the alert states are off, or if no chart has a query of the Prometheus of the profile. */
internal fun EventRequest.alertStateRequest(
    period: QueryPeriod,
    range: TimeRange,
): AlertStateRequest? {
    val view = view()
    return charts()
        .takeIf { hasAlertStates }
        .orEmpty()
        .associate { panel -> panel.key to view.expressionsOf(panel.key, period).map { it.expression } }
        .filterValues { it.isNotEmpty() }
        .takeIf { it.isNotEmpty() }
        ?.let { expressions ->
            val length = Duration.between(range.start, range.end).toKotlinDuration()
            AlertStateRequest(expressions, range, resolution = length / width.coerceAtLeast(1))
        }
}
