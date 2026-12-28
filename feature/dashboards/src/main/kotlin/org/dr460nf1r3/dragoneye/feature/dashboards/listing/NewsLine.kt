package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems

internal data class NewsLine(
    val entry: NewsItems.Entry,
) : ListingLine {
    override val role: ListingLine.Role get() = ListingLine.Role.ENTRY
}
