package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** The answer for one query of the dashboard. */
internal class AnnotationAnswer(
    val query: AnnotationQuery,
    private val outcome: Outcome<List<ChartEvent.Annotation>>,
    private val isUnfiltered: Boolean = false,
) {
    val annotations: List<ChartEvent.Annotation> get() = (outcome as? Outcome.Success)?.value.orEmpty()

    // Grafana does not say that it has more annotations than the limit, so a full answer is the only sign.
    private val limitNotice: EventNotice?
        get() =
            query.source.limit
                ?.takeIf { annotations.size >= it }
                ?.let { EventNotice.Limited(query.name, it) }

    /**
     * A query without an answer shows no annotation, so only the reason for that matters. An answer can have too many
     * annotations because of a missing filter and too few because of the limit, so it can have both notices.
     */
    val notices: List<EventNotice>
        get() =
            when {
                query.source == Source.Unsupported -> listOf(EventNotice.Unsupported(query.name))
                outcome is Outcome.Failure -> listOf(EventNotice.Failed(query.name, outcome.error))
                else -> listOfNotNull(EventNotice.Unfiltered(query.name).takeIf { isUnfiltered }, limitNotice)
            }
}

private val Source.limit: Int?
    get() =
        when (this) {
            is Source.ThisDashboard -> limit
            is Source.Tagged -> limit
            is Source.Prometheus -> MOST_EVENTS
            Source.Unsupported -> null
        }

private val Outcome<AlertStates>.notice: EventNotice?
    get() =
        when (this) {
            is Outcome.Failure -> EventNotice.AlertsFailed(error)
            is Outcome.Success -> EventNotice.AlertsIncomplete.takeIf { value.isIncomplete }
        }

/** A failed query is a notice and does not remove the events of the others. */
internal fun eventsOf(
    charts: List<Panel>,
    answers: List<AnnotationAnswer>,
    states: Outcome<AlertStates>,
): DashboardEvents {
    val alerts = (states as? Outcome.Success)?.run { value.byPanel }.orEmpty()
    return DashboardEvents(
        byPanel = charts.associate { it.key to answers.forPanel(it.id) + alerts[it.key].orEmpty() },
        notices = answers.flatMap { it.notices } + listOfNotNull(states.notice),
    )
}
