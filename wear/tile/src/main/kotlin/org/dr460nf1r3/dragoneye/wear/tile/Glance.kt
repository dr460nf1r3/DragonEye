package org.dr460nf1r3.dragoneye.wear.tile

import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.wear.changesAfter
import org.dr460nf1r3.dragoneye.core.wear.overviewAt
import java.time.Instant

/** What the user can read in a second. The tile and the complication show the same. */
internal data class Glance(
    val now: WatchOverview,
    /** The system changes to them by itself, because the app does not run then. */
    val later: List<Change> = emptyList(),
) {
    data class Change(
        val from: Instant,
        val overview: WatchOverview,
    )
}

internal fun PhoneData.toGlance(now: Instant): Glance =
    Glance(now = overviewAt(now), later = changesAfter(now).map { Glance.Change(it, overviewAt(it)) })
