package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Reads the rules for the alert list of a dashboard. */
public fun interface AlertListing {
    /** The texts of the [content] have the values of the variables. The [dashboard] is the UID of the open one. */
    public suspend fun read(
        profile: Profile,
        content: AlertListContent,
        dashboard: String,
    ): Outcome<AlertItems>
}
