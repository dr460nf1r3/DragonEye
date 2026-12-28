package org.dr460nf1r3.dragoneye.feature.history

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Duration
import java.time.Instant

/** A Sunday. */
internal val NOW: Instant = Instant.parse("2026-12-27T14:30:00Z")
internal val PROFILE = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")

internal fun minutesAgo(minutes: Long): Instant = NOW - Duration.ofMinutes(minutes)

/** The start in minutes before [NOW], and the end too, which is null if the relay received none. */
internal fun occurrence(
    id: Long,
    start: Long = 60 * id,
    end: Long? = start - 10,
    name: String = "Alert$id",
    severity: String = "warning",
): AlertOccurrence =
    AlertOccurrence(
        id = id,
        fingerprint = Fingerprint(name),
        labels = mapOf("alertname" to name, "severity" to severity, "instance" to "web-1:9100"),
        annotations = mapOf("summary" to "$name needs attention on web-1"),
        startedAt = minutesAgo(start),
        resolvedAt = end?.let(::minutesAgo),
        notifiedAt = minutesAgo(end ?: start),
        generatorUrl = null,
    )

/** Alertmanager says that it fires. */
internal fun AlertOccurrence.toFiringAlert(startedAt: Instant = this.startedAt): Alert =
    Alert(
        fingerprint = fingerprint,
        labels = labels,
        annotations = annotations,
        state = AlertState.ACTIVE,
        receivers = listOf("default"),
        startedAt = startedAt,
        silencedBy = emptyList(),
        generatorUrl = null,
    )

internal fun page(
    vararg occurrences: AlertOccurrence,
    next: Long? = null,
): Outcome<HistoryPage> = Outcome.Success(HistoryPage(occurrences.toList(), next))
