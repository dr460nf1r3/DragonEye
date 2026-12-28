package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What the phone wrote for the watch. The watch keeps it, so it needs no connection. */
public sealed interface PhoneData {
    /** The phone wrote nothing, for example because it has no profile or no app. */
    public data object Missing : PhoneData

    public data object UpdateWatch : PhoneData

    public data object UpdatePhone : PhoneData

    public data class Alerts(
        /** Not empty. The active one is first. */
        val profiles: List<WatchAlerts>,
    ) : PhoneData

    public companion object {
        /** A watch that knew another phone before can have an old item of the same profile. */
        public fun from(items: List<ByteArray>): PhoneData {
            val decoded = items.map { WatchFormat.decode(WatchAlerts.serializer(), it) }
            val known = decoded.filterIsInstance<Decoded.Content<WatchAlerts>>().map { it.value }
            return when {
                Decoded.FromNewerApp in decoded -> UpdateWatch
                known.isNotEmpty() -> Alerts(known.newestOfEach().sortedByDescending { it.isActive })
                Decoded.FromOlderApp in decoded -> UpdatePhone
                else -> Missing
            }
        }
    }
}

/** The one with this ID, or the active one if the user chose none or it does not exist now. */
public fun PhoneData.Alerts.shown(choice: ProfileId?): WatchAlerts =
    profiles.find { it.profile == choice } ?: profiles.first()

private fun List<WatchAlerts>.newestOfEach(): List<WatchAlerts> =
    sortedByDescending { it.reading.last?.readAt }.distinctBy { it.profile }
