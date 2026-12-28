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
) {
    val annotations: List<ChartEvent.Annotation> get() = (outcome as? Outcome.Success)?.value.orEmpty()

    /** Grafana does not say that it has more annotations than the limit, so a full answer is the only sign. */
    val notice: EventNotice?
        get() {
            val limit = query.source.limit
            return when {
                query.source == Source.Unsupported -> EventNotice.Unsupported(query.name)
                outcome is Outcome.Failure -> EventNotice.Failed(query.name, outcome.error)
                limit != null && annotations.size >= limit -> EventNotice.Limited(query.name, limit)
                else -> null
            }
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
        notices = answers.mapNotNull { it.notice } + listOfNotNull(states.notice),
    )
}
