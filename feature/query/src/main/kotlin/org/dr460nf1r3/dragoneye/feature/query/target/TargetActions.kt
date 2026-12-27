package org.dr460nf1r3.dragoneye.feature.query.target

import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListingActions

internal data class TargetActions(
    val list: ListingActions = ListingActions(),
    val onToggle: (ScrapeTarget.Health) -> Unit = {},
    val onTogglePool: (String) -> Unit = {},
)
