package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems

internal data class AnnotationLine(
    val row: AnnotationItems.Row,
) : ListingLine {
    override val role: ListingLine.Role get() = ListingLine.Role.ENTRY
}
