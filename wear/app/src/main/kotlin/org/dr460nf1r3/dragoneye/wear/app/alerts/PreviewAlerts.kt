package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import java.time.Instant

private val PREVIEW_ALERT =
    WatchAlert(
        fingerprint = Fingerprint("00000000000000a1"),
        name = "DiskFull",
        severity = AlertSeverity.CRITICAL,
        summary = "The disk of db-1 is full",
        startedAt = Instant.EPOCH,
        isSilenced = false,
        labels = mapOf("instance" to "db-1"),
    )

private val CONTENT = WatchContent(mapOf(AlertSeverity.CRITICAL to 1), WatchContent.Details(listOf(PREVIEW_ALERT), 1))
private val HOME =
    WatchAlerts(
        profile = ProfileId("home"),
        name = "Home",
        isActive = true,
        reading = Reading(Dated(CONTENT, Instant.EPOCH)),
    )

internal val PREVIEW_ALERTS = AlertsState.Shown(PhoneData.Alerts(listOf(HOME)), now = Instant.EPOCH)
internal val PREVIEW_TARGET = PhoneTarget(HOME.profile, PREVIEW_ALERT.fingerprint)
