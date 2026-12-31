package org.dr460nf1r3.dragoneye.feature.silences

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import java.time.Duration
import java.time.Instant

/** The picker for a date marks the real current day, so this month is over. */
internal val NOW: Instant = Instant.parse("2026-03-15T06:00:00Z")
internal val HOUR: Duration = Duration.ofHours(1)
internal val SIGNED_IN = SessionState.SignedIn(UserIdentity(login = "dragon", displayName = "Dragon", email = null))
internal val DISK = LabelMatcher(name = "alertname", value = "DiskFull")
internal val NODES = LabelMatcher(name = "instance", value = "node.*", operation = LabelMatcher.Operation.MATCHES)

internal val REBOOT =
    SilenceTemplate(
        name = "Reboot web-1",
        matchers = listOf(LabelMatcher(name = "instance", value = "web-1")),
        minutes = 30,
        comment = "New kernel",
    )

internal fun alert(
    name: String,
    instance: String = "node-1",
) = Alert(
    fingerprint = Fingerprint("$name/$instance"),
    labels = mapOf("alertname" to name, "instance" to instance),
    annotations = emptyMap(),
    state = AlertState.ACTIVE,
    receivers = listOf("default"),
    startedAt = NOW,
    silencedBy = emptyList(),
    generatorUrl = null,
)

internal fun silence(
    id: String,
    state: SilenceState = SilenceState.ACTIVE,
    start: Instant = NOW - HOUR,
    end: Instant = NOW + HOUR,
    comment: String = "Maintenance $id",
) = Silence(
    id = SilenceId(id),
    matchers = listOf(DISK),
    start = start,
    end = end,
    creator = "Phoenix",
    comment = comment,
    annotations = mapOf("ticket" to "T-1"),
    state = state,
)

internal val EXPIRED =
    silence(id = "old", state = SilenceState.EXPIRED, start = NOW - HOUR.multipliedBy(3), end = NOW - HOUR)
