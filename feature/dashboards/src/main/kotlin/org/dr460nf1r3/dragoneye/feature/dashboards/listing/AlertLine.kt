package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingLine.Role

internal sealed interface AlertLine : ListingLine {
    /** The labels that the alerts below have in common. It is null for the alerts that are in no group. */
    data class Group(
        val labels: Map<String, String>?,
    ) : AlertLine {
        override val role: Role get() = Role.HEADING
    }

    data class Alert(
        val row: AlertItems.Row,
    ) : AlertLine {
        override val role: Role get() = Role.ENTRY
        override val state: Severity get() = row.state.mark
    }
}
