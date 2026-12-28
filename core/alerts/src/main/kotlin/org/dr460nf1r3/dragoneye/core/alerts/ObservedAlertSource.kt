package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gives each answer of the [source] to the [observers] before the caller gets it. */
public class ObservedAlertSource(
    private val source: AlertSource,
    private val observers: Set<AlertObserver>,
) : AlertSource by source {
    override suspend fun alerts(profile: Profile): Outcome<List<Alert>> =
        source.alerts(profile).also { tell(profile, it) }

    /** Each alert has a receiver, so the groups together have all alerts. */
    override suspend fun groups(profile: Profile): Outcome<List<AlertGroup>> =
        source.groups(profile).also { answer ->
            tell(
                profile,
                when (answer) {
                    is Outcome.Failure -> answer
                    is Outcome.Success -> Outcome.Success(answer.value.alerts())
                },
            )
        }

    private suspend fun tell(
        profile: Profile,
        answer: Outcome<List<Alert>>,
    ) {
        observers.forEach { it.onAlerts(profile, answer) }
    }
}

// An alert with two receivers is in two groups.
private fun List<AlertGroup>.alerts(): List<Alert> = flatMap { it.alerts }.distinctBy { it.fingerprint }
