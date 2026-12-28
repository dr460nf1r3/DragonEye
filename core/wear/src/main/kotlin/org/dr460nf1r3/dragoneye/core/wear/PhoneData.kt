package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

/** What the phone wrote for the watch. The watch keeps it, so it needs no connection. */
public sealed interface PhoneData {
    /** The phone wrote nothing, for example because it has no profile or no app. */
    public data object Missing : PhoneData

    public data object UpdateWatch : PhoneData

    public data object UpdatePhone : PhoneData

    /** The watch could not read what it has, and knows nothing from before. */
    public data object Unreadable : PhoneData

    public data class Alerts(
        /** Empty if the watch understands no item. */
        val profiles: List<WatchAlerts>,
        /** False if there is an item that the watch does not understand, for example of the active profile. */
        val isComplete: Boolean = true,
        /** False if a later read of the watch failed. The [profiles] are then the ones from before it. */
        val isReadable: Boolean = true,
    ) : PhoneData {
        /** If not, a surface needs the name of the profile. */
        val isOnlyProfile: Boolean get() = isComplete && profiles.singleOrNull()?.isActive == true
    }

    public companion object {
        /** A watch that knew another phone before can have an old item of the same profile. */
        public fun from(items: List<ByteArray>): PhoneData {
            val decoded = items.map { WatchFormat.decode(WatchAlerts.serializer(), it) }
            val known = decoded.filterIsInstance<Decoded.Content<WatchAlerts>>().map { it.value }
            return when {
                Decoded.FromNewerApp in decoded -> UpdateWatch
                known.isEmpty() && Decoded.FromOlderApp in decoded -> UpdatePhone
                decoded.isEmpty() -> Missing
                else -> Alerts(known.newestOfEach(), isComplete = known.size == decoded.size)
            }
        }
    }
}

/** What the watch still knows after a read that failed. */
public fun PhoneData.afterFailedRead(): PhoneData =
    when (this) {
        is PhoneData.Alerts -> copy(isReadable = false)
        PhoneData.Missing, PhoneData.Unreadable, PhoneData.UpdatePhone, PhoneData.UpdateWatch -> PhoneData.Unreadable
    }

/** The one with this ID, or the active one if the user chose none or it does not exist now. Never a guess. */
public fun PhoneData.Alerts.shown(choice: ProfileId?): WatchAlerts? =
    profiles.find { it.profile == choice } ?: profiles.find { it.isActive }

/** When the phone read the alerts of the [profile]. */
public fun PhoneData.readAt(profile: ProfileId): Instant? = itemOf(profile)?.run { reading.last?.readAt }

private fun PhoneData.itemOf(profile: ProfileId): WatchAlerts? =
    (this as? PhoneData.Alerts)?.run { profiles.find { it.profile == profile } }

/** Null if the item of its profile does not have the alert. */
public fun PhoneData.find(target: PhoneTarget): WatchAlert? {
    val details = itemOf(target.profile)?.run { content?.details }
    return details?.run { alerts.find { it.fingerprint == target.alert } }
}

private fun List<WatchAlerts>.newestOfEach(): List<WatchAlerts> =
    sortedByDescending { it.reading.last?.readAt }.distinctBy { it.profile }
