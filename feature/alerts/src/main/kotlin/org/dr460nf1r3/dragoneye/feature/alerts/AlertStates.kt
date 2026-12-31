package org.dr460nf1r3.dragoneye.feature.alerts

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

/** The states of the alerts of each profile, by the [rowKey] of the alert. */
internal data class AlertStates(
    val byProfile: Map<ProfileId, Map<String, AlertState>>,
) {
    constructor(loaded: List<AlertFeed.State.Loaded>) :
        this(loaded.associate { it.profile.id to it.alerts.associate { alert -> it.rowKey(alert) to alert.state } })
}

internal fun AlertFeed.State.Loaded.rowKey(alert: Alert): String = profile.id.rowKey(alert.fingerprint)

/** The key of the row of an alert. Two profiles can have an alert with the same fingerprint. */
internal fun ProfileId.rowKey(alert: Fingerprint): String = rowPrefix + alert.value

/** The start of the [rowKey] of each alert of the profile. */
internal val ProfileId.rowPrefix: String get() = "$value/"

/** The keys of the alerts that changed, started or ended after the [old] states. A new profile has no change. */
internal fun AlertStates.changesFrom(old: AlertStates): Set<String> =
    byProfile.keys.intersect(old.byProfile.keys).flatMapTo(mutableSetOf()) { profile ->
        val before = old.byProfile.getValue(profile)
        val now = byProfile.getValue(profile)
        (before.keys + now.keys).filter { before[it] != now[it] }
    }
