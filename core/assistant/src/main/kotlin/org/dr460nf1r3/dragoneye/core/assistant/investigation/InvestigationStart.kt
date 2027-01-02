package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.AlertNotification
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationQueue
import org.dr460nf1r3.dragoneye.core.notify.InvestigationStore
import org.dr460nf1r3.dragoneye.core.notify.NewAlertListener
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.ProfileInvestigations
import java.time.Clock
import java.time.Duration
import java.time.Instant

private val HOUR = Duration.ofHours(1)

/** Decides which new alerts the assistant investigates, and puts the work for them into the [queue]. */
public class InvestigationStart(
    private val settings: AssistantSettings,
    private val store: InvestigationStore,
    private val queue: InvestigationQueue,
    private val clock: Clock,
) : NewAlertListener {
    /** One write decides and remembers, so two refreshes at the same time cannot both start work for a group. */
    override suspend fun onShown(
        profile: Profile,
        notifications: List<AlertNotification>,
    ) {
        val choice = settings.choice(profile.id).first()
        if (choice.connection == null || !choice.investigation.isOn) return
        withContext(NonCancellable) {
            var started = emptySet<NotificationKey>()
            val written =
                store.updateState(profile.id) { state ->
                    val now = clock.instant()
                    val next = state.startedFor(notifications, choice.investigation, now)
                    started = next.groups.filter { (group, work) -> work !== state.groups[group] }.keys
                    next
                }
            if (written is Outcome.Success) started.forEach { queue.investigate(profile.id, it) }
        }
    }

    override suspend fun onGone(
        profile: Profile,
        groups: Set<NotificationKey>,
    ) {
        groups.forEach { queue.cancel(profile.id, it) }
    }
}

// The worst alerts are first, because the limit can leave some out.
private fun ProfileInvestigations.startedFor(
    notifications: List<AlertNotification>,
    choice: InvestigationChoice,
    now: Instant,
): ProfileInvestigations {
    val recent = starts.filter { it.isWithin(HOUR, now) }
    val wanted =
        notifications
            .asSequence()
            .filter { it.hasNewsFor(choice, groups[it.key], now) }
            .sortedBy { it.severity }
            .take((choice.mostInOneHour - recent.size).coerceAtLeast(0))
            .toList()
    return ProfileInvestigations(
        groups = groups + wanted.associate { it.key to Investigation(alerts = it.alerts, queuedAt = now) },
        starts = recent + wanted.map { now },
    )
}

private fun AlertNotification.hasNewsFor(
    choice: InvestigationChoice,
    last: Investigation?,
    now: Instant,
): Boolean {
    if (last != null && last.queuedAt.isWithin(AssistantLimits.INVESTIGATION_PAUSE, now)) return false
    return alerts
        .filter { it.fingerprint in fresh && it.severity <= choice.from }
        .any { alert -> last == null || last.alerts.none { it.isSameAs(alert) } }
}

/** An alert that ended and started again is another one. */
internal fun Alert.isSameAs(other: Alert): Boolean = fingerprint == other.fingerprint && startedAt == other.startedAt

// A time in the future is from a clock that the user set back, and must not count for longer than the usual time.
private fun Instant.isWithin(
    time: Duration,
    now: Instant,
): Boolean = this <= now && this + time > now
