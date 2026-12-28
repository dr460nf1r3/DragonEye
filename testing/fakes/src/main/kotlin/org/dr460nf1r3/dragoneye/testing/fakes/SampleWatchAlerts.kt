package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import java.time.Instant

/** One critical alert. A test that depends on a value writes it with `copy`. */
val SAMPLE_WATCH_ALERT =
    WatchAlert(
        fingerprint = Fingerprint("00000000000000a1"),
        name = "DiskFull",
        severity = AlertSeverity.CRITICAL,
        summary = "The disk of db-1 is full",
        startedAt = Instant.parse("2026-12-27T12:00:00Z"),
        isSilenced = false,
        labels = mapOf("instance" to "db-1"),
    )

internal val SAMPLE_READ_AT: Instant = Instant.parse("2026-12-27T14:00:00Z")

val SAMPLE_WATCH_ALERTS =
    WatchAlerts(
        profile = SAMPLE_PROFILE.id,
        name = SAMPLE_PROFILE.name,
        isActive = true,
        reading =
            Reading(
                Dated(
                    value =
                        WatchContent(
                            counts = mapOf(AlertSeverity.CRITICAL to 1),
                            details = WatchContent.Details(alerts = listOf(SAMPLE_WATCH_ALERT), total = 1),
                        ),
                    readAt = SAMPLE_READ_AT,
                ),
            ),
        isAppLocked = false,
    )
