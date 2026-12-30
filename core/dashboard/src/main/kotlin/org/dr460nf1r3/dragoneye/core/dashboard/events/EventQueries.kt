package org.dr460nf1r3.dragoneye.core.dashboard.events

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelDetails
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelRequests
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.each
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.globalsOf
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.source
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.time.DEFAULT_SCRAPE_INTERVAL
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryInterval
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Duration
import javax.inject.Inject
import kotlin.time.toKotlinDuration

/** Puts the values of the variables and the filters into the queries for the events, as [PanelRequests] does. */
internal class EventQueries
    @Inject
    constructor(
        private val requests: PanelRequests,
        private val details: PanelDetails,
    ) {
        /** The queries that are on. Grafana does not run a query for tags that has no tag. */
        fun annotations(
            request: EventRequest,
            period: QueryPeriod,
            range: TimeRange,
        ): List<Prepared> {
            val globals =
                request.run { globalsOf(profile = profile, resolved = resolved, window = window, period = period) }
            if (globals == null) return emptyList()
            val values = Interpolation(request.resolved.variables, globals)
            return request.queries.filter { it.isOn }.mapNotNull { query ->
                val named = query.copy(name = values.label(query.name))
                val sent = sourceOf(request, query.source, values)
                val known = (sent as? Outcome.Success)?.value
                val tagged = known?.source as? Source.Tagged
                val hasNoTag = tagged?.run { tags.isEmpty() } == true
                val prepared =
                    sent.then { Outcome.Success(request.asking(named.copy(source = it.source), period, range)) }
                Prepared(named, prepared, isUnfiltered = known?.isUnfiltered == true).takeUnless { hasNoTag }
            }
        }

        private fun sourceOf(
            request: EventRequest,
            source: Source,
            values: Interpolation,
        ): Outcome<Sent> =
            when (source) {
                is Source.Tagged -> {
                    val tags = source.tags.flatMap(values::each).filter { it.isNotEmpty() }
                    Outcome.Success(Sent(source.copy(tags = tags)))
                }

                is Source.Prometheus -> {
                    if (values.source(source.sourceUid) == request.profile.prometheusUid) {
                        prometheus(request, source, values)
                    } else {
                        Outcome.Success(Sent(Source.Unsupported))
                    }
                }

                is Source.ThisDashboard, Source.Unsupported -> {
                    Outcome.Success(Sent(source))
                }
            }

        private fun prometheus(
            request: EventRequest,
            source: Source.Prometheus,
            values: Interpolation,
        ): Outcome<Sent> {
            val target =
                Target(
                    refId = "Anno",
                    sourceUid = request.profile.prometheusUid,
                    expression = source.expression,
                    legend = null,
                    isInstant = false,
                    isRange = true,
                    format = "",
                    minStep = source.step,
                    model = JsonObject(emptyMap()),
                )
            return requests.filtered(target, values, request.resolved.dashboard).then { sent ->
                val asked =
                    source.copy(
                        sourceUid = sent.target.sourceUid,
                        expression = sent.target.expression,
                        step = sent.target.minStep,
                        titleFormat = source.titleFormat?.let(values::label),
                        textFormat = source.textFormat?.let(values::label),
                    )
                Outcome.Success(Sent(asked, isUnfiltered = !sent.isComplete))
            }
        }

        /** Null if the alert states are off, or if no chart has a query of the Prometheus of the profile. */
        fun alertStates(
            request: EventRequest,
            period: QueryPeriod,
            range: TimeRange,
        ): AlertStateRequest? {
            val view = request.view()
            val charts = if (request.hasAlertStates) request.charts() else emptyList()
            val expressions =
                charts.associate { panel ->
                    panel.key to details.promqlOf(view, panel.key, period)
                }
            val asked = expressions.filterValues { it.isNotEmpty() }
            val length = Duration.between(range.start, range.end).toKotlinDuration()
            return if (asked.isEmpty()) {
                null
            } else {
                AlertStateRequest(asked, range, resolution = length / request.width.coerceAtLeast(1))
            }
        }

        /** The [request] fails if the query cannot have one of the values. */
        data class Prepared(
            val query: AnnotationQuery,
            val request: Outcome<AnnotationRequest>,
            /** True if the query runs without one of the filters. */
            val isUnfiltered: Boolean,
        )

        private data class Sent(
            val source: Source,
            val isUnfiltered: Boolean = false,
        )
    }

private fun EventRequest.asking(
    query: AnnotationQuery,
    period: QueryPeriod,
    range: TimeRange,
): AnnotationRequest {
    val points = width.coerceAtLeast(1)
    val dashboard = resolved.dashboard
    val minimum =
        dashboard.scrapeIntervals[(query.source as? Source.Prometheus)?.sourceUid] ?: DEFAULT_SCRAPE_INTERVAL
    return AnnotationRequest(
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
