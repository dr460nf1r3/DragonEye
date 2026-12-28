package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

private const val NAME_LENGTH = 100
private const val SUMMARY_LENGTH = 200
private const val LABEL_LENGTH = 60
private const val MAX_LABELS = 4

// The labels that say where the problem is, the most important one first.
private val PLACES = listOf("instance", "host", "service", "job", "namespace", "pod", "device", "mountpoint")

/** The part of an alert that fits on a watch. */
@Serializable
public data class WatchAlert(
    val fingerprint: Fingerprint,
    /** Null if the alert has no name, which Alertmanager permits. */
    val name: String?,
    val severity: AlertSeverity,
    val summary: String?,
    @Serializable(InstantSerializer::class) val startedAt: Instant,
    /** Also true for an alert that somebody acknowledged. */
    val isSilenced: Boolean,
    val labels: Map<String, String>,
)

internal fun Alert.forWatch(): WatchAlert =
    WatchAlert(
        fingerprint = fingerprint,
        name = name?.cutTo(NAME_LENGTH),
        severity = severity,
        summary = summary?.cutTo(SUMMARY_LENGTH),
        startedAt = startedAt,
        isSilenced = state == AlertState.SILENCED,
        labels = placesIn(labels),
    )

// A URL can be the address of the server, which does not leave the phone.
private fun placesIn(labels: Map<String, String>): Map<String, String> =
    PLACES
        .filterNot { labels[it].isNullOrBlank() || "://" in labels.getValue(it) }
        .take(MAX_LABELS)
        .associateWith { labels.getValue(it).cutTo(LABEL_LENGTH) }
