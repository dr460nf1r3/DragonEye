package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The name by which the phone finds a watch that has the app. The resources of `wear:watch` repeat it. */
public const val WATCH_CAPABILITY: String = "dragoneye_watch"

/** Where the phone and the watch find each other's data. */
public object WatchPaths {
    /** The path of each [WatchRequest]. The manifest of `wear:phone` repeats it. */
    public const val REQUEST: String = "/request"

    /** The start of the path of each [WatchAlerts]. The manifest of `wear:watch` repeats it. */
    public const val ITEMS: String = "/alerts/"

    public fun itemOf(profile: ProfileId): String = ITEMS + profile.value

    /** Null for the path of something else. */
    public fun profileOf(path: String): ProfileId? =
        path.takeIf { it.startsWith(ITEMS) && it.length > ITEMS.length }?.let { ProfileId(it.removePrefix(ITEMS)) }
}
