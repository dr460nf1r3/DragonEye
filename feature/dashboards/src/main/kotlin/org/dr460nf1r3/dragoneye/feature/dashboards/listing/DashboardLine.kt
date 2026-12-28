package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingLine.Role

internal sealed interface DashboardLine : ListingLine {
    data class Title(
        val kind: DashboardItems.Kind,
    ) : DashboardLine {
        override val role: Role get() = Role.HEADING
    }

    /** Why a section has no entries. */
    data class Note(
        @param:StringRes val text: Int,
    ) : DashboardLine {
        override val role: Role get() = Role.NOTE
    }

    data class Link(
        val entry: DashboardItems.Entry,
    ) : DashboardLine {
        override val role: Role get() = Role.ENTRY
    }
}
