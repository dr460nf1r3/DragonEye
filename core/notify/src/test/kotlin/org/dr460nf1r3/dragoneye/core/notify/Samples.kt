package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

internal val NOW: Instant = Instant.parse("2026-12-27T06:00:00Z")
internal val CLOCK: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
internal val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")

internal fun alert(
    name: String,
    severity: String = "critical",
    state: AlertState = AlertState.ACTIVE,
    startedAt: Instant = NOW,
) = Alert(
    fingerprint = Fingerprint(name),
    labels = mapOf("alertname" to name, "severity" to severity),
    annotations = emptyMap(),
    state = state,
    receivers = listOf("default"),
    startedAt = startedAt,
    silencedBy = emptyList(),
    generatorUrl = null,
)

internal fun group(
    vararg alerts: Alert,
    name: String = "node",
    receiver: String? = "default",
) = AlertGroup(labels = mapOf("job" to name), receiver = receiver, alerts = alerts.toList())

internal fun silence(
    id: String,
    end: Instant,
    start: Instant = NOW - Duration.ofHours(2),
    creator: String = "Dragon",
    state: SilenceState = SilenceState.ACTIVE,
) = Silence(
    id = SilenceId(id),
    matchers = listOf(LabelMatcher(name = "alertname", value = "Disk")),
    start = start,
    end = end,
    creator = creator,
    comment = "Maintenance",
    annotations = emptyMap(),
    state = state,
)

/** Does the [work] when the groups are read, and before the caller has them. */
internal fun AlertSource.afterRead(work: suspend () -> Unit): AlertSource {
    val source = this
    return object : AlertSource by source {
        override suspend fun groups(profile: Profile) = source.groups(profile).also { work() }
    }
}
