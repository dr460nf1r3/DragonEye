package org.dr460nf1r3.dragoneye.feature.alerts

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Duration
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-03-10T12:00:00Z")
internal val SIGNED_IN = SessionState.SignedIn(UserIdentity(login = "nico", displayName = "Nico", email = null))
internal val PROFILE = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager")

internal val WORK = PROFILE.copy(id = ProfileId("work"), name = "Work")
internal val CLUB = PROFILE.copy(id = ProfileId("club"), name = "Club")

internal fun alert(
    name: String = "InstanceDown",
    instance: String = "web-1",
    severity: String? = "critical",
    state: AlertState = AlertState.ACTIVE,
    minutes: Long = 12,
    summary: String = "$instance does not answer",
): Alert {
    val labels = mapOf("alertname" to name, "instance" to instance, "job" to "node")
    return Alert(
        fingerprint = Fingerprint("$name-$instance"),
        labels = severity?.let { labels + ("severity" to it) } ?: labels,
        annotations = mapOf("summary" to summary),
        state = state,
        receivers = listOf("on-call"),
        startedAt = NOW - Duration.ofMinutes(minutes),
        silencedBy = emptyList(),
        generatorUrl = "https://prometheus.example.org/graph?g0.expr=up",
    )
}

internal fun silence(
    comment: String = "ACK! Acknowledged with DragonEye",
    end: Instant = NOW + Duration.ofMinutes(30),
    matchers: List<LabelMatcher> = listOf(LabelMatcher(name = "alertname", value = "InstanceDown")),
) = Silence(
    id = SilenceId("s1"),
    matchers = matchers,
    start = NOW - Duration.ofMinutes(5),
    end = end,
    creator = "Kim",
    comment = comment,
    annotations = emptyMap(),
    state = SilenceState.ACTIVE,
)

internal fun Alert.silencedBy(silence: Silence) = copy(state = AlertState.SILENCED, silencedBy = listOf(silence.id))

internal fun occurrence(
    startedAt: Instant,
    resolvedAt: Instant?,
) = AlertOccurrence(
    id = startedAt.epochSecond,
    fingerprint = alert().fingerprint,
    labels = alert().labels,
    annotations = emptyMap(),
    startedAt = startedAt,
    resolvedAt = resolvedAt,
    notifiedAt = resolvedAt ?: startedAt,
    generatorUrl = null,
)

internal fun matcher(
    name: String,
    pattern: String,
) = LabelMatcher(name = name, value = pattern, operation = LabelMatcher.Operation.MATCHES)
