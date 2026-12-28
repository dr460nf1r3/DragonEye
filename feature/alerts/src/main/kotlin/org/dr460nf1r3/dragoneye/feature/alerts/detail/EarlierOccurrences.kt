package org.dr460nf1r3.dragoneye.feature.alerts.detail

import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

private const val SHOWN = 5
private val PERIOD: Duration = Duration.ofDays(30)

/** Asks the relay for the last occurrences of one alert. */
internal class EarlierOccurrences
    @Inject
    constructor(
        private val history: AlertHistory,
        private val clock: Clock,
    ) {
        suspend fun find(
            profile: Profile,
            fingerprint: Fingerprint,
        ): Occurrences {
            val now = clock.instant()
            val query =
                HistoryQuery(
                    range = TimeRange(start = now - PERIOD, end = now),
                    fingerprint = fingerprint,
                    limit = SHOWN + 1,
                )
            return when (val answer = history.find(profile, query)) {
                is Outcome.Success -> Occurrences.Found(answer.value.occurrences)
                is Outcome.Failure -> Occurrences.Failed(answer.error)
            }
        }
    }

/** The occurrence that started at the same time as the [current] alert is the alert itself. */
internal fun Occurrences.before(current: Instant?): Occurrences =
    if (this is Occurrences.Found) {
        Occurrences.Found(list.filter { it.startedAt != current }.take(SHOWN))
    } else {
        this
    }
