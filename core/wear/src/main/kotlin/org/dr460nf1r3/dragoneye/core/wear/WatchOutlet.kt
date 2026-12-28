package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The way of the phone to the watch, which keeps what the phone wrote. */
public interface WatchOutlet {
    /** Whether a watch of this phone has the app, also while it is not connected. Null if nobody can say it. */
    public suspend fun hasWatch(): Boolean?

    /**
     * What this phone wrote, also before a restart. A content of null is the one of another version of the app. Null
     * for all means that nobody can say what there is.
     */
    public suspend fun items(): Map<ProfileId, WatchAlerts?>?

    /** Replaces the item of the profile. False if nothing took it, and the old item then stays. */
    public suspend fun write(alerts: WatchAlerts): Boolean

    /** Also true if there is no item. False if nothing took it. */
    public suspend fun delete(profile: ProfileId): Boolean
}
