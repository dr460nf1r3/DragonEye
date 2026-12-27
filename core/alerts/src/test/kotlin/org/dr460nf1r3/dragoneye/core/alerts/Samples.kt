package org.dr460nf1r3.dragoneye.core.alerts

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

internal val NOW: Instant = Instant.parse("2026-12-27T06:00:00Z")
internal val CLOCK: Clock = Clock.fixed(NOW, ZoneOffset.UTC)

internal fun alert(
    vararg labels: Pair<String, String>,
    state: AlertState = AlertState.ACTIVE,
    receivers: List<String> = listOf("default"),
    startedAt: Instant = NOW,
) = Alert(
    fingerprint = Fingerprint(labels.joinToString()),
    labels = labels.toMap(),
    annotations = emptyMap(),
    state = state,
    receivers = receivers,
    startedAt = startedAt,
    silencedBy = emptyList(),
    generatorUrl = null,
)

internal fun silence(
    state: SilenceState,
    start: Instant,
    end: Instant,
    comment: String = "Maintenance",
) = Silence(
    id = SilenceId("one"),
    matchers = listOf("job" equalTo "node"),
    start = start,
    end = end,
    creator = "Dragon",
    comment = comment,
    annotations = mapOf("ticket" to "T-1"),
    state = state,
)

internal infix fun String.equalTo(value: String) = LabelMatcher(name = this, value = value)

internal infix fun String.like(pattern: String) =
    LabelMatcher(name = this, value = pattern, operation = LabelMatcher.Operation.MATCHES)
