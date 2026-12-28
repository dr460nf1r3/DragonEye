package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.relay.WebhookMessage.Status
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

internal val NOW: Instant = Instant.parse("2026-12-27T06:00:00Z")
internal val CLOCK: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
internal val LAST_DAY = HistoryQuery(TimeRange(start = NOW - Duration.ofDays(1), end = NOW))

/** An alert that started some [minutesAgo]. */
internal fun firing(
    name: String,
    minutesAgo: Long,
) = WebhookMessage.Alert(
    status = Status.FIRING,
    labels = mapOf("alertname" to name),
    annotations = mapOf("summary" to "$name is broken"),
    startsAt = NOW - Duration.ofMinutes(minutesAgo),
    endsAt = Instant.parse("0001-01-01T00:00:00Z"),
    generatorUrl = "https://prometheus.example.org/graph",
    fingerprint = "print-$name",
)

internal fun WebhookMessage.Alert.resolved(minutesAgo: Long) =
    copy(status = Status.RESOLVED, endsAt = NOW - Duration.ofMinutes(minutesAgo))

/** All occurrences of the [query], as for a user without limits. */
internal suspend fun OccurrenceStore.find(query: HistoryQuery) = find(query, AlertScope.EVERYTHING)
