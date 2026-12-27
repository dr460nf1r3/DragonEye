package org.dr460nf1r3.dragoneye.feature.history.timeline

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Reads the history of the relay and asks Alertmanager about the alerts that have no end there. */
internal class HistoryReader
    @Inject
    constructor(
        private val history: AlertHistory,
        private val alerts: AlertSource,
    ) {
        data class Page(
            val entries: List<HistoryEntry>,
            val next: Long?,
        )

        suspend fun read(
            profile: Profile,
            query: HistoryQuery,
        ): Outcome<Page> =
            history.find(profile, query).then { page ->
                val firing = if (page.occurrences.any { it.resolvedAt == null }) firing(profile) else null
                Outcome.Success(Page(page.occurrences.map { HistoryEntry(it, it.endingAmong(firing)) }, page.next))
            }

        // Null if Alertmanager does not answer.
        private suspend fun firing(profile: Profile): List<Alert>? =
            when (val answer = alerts.alerts(profile)) {
                is Outcome.Success -> answer.value
                is Outcome.Failure -> null
            }

        private fun AlertOccurrence.endingAmong(firing: List<Alert>?): Ending {
            val end = resolvedAt
            return when {
                end != null -> Ending.Resolved(end)
                firing == null -> Ending.Unchecked
                firing.any { isSameTime(it) } -> Ending.Firing
                else -> Ending.Missed
            }
        }

        // An alert that started later fires for another time. The relay only stores the milliseconds of a start.
        private fun AlertOccurrence.isSameTime(alert: Alert): Boolean =
            alert.fingerprint == fingerprint && alert.startedAt.toEpochMilli() <= startedAt.toEpochMilli()
    }
