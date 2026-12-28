package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.AlertListing
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.dr460nf1r3.dragoneye.core.model.Outcome
import javax.inject.Inject

/** Reads the rows of the list panels, each type from its own source. */
internal class PanelLists
    @Inject
    constructor(
        private val alerts: AlertListing,
    ) {
        /** Null for a type that has no rows. */
        suspend fun itemsOf(
            content: PanelContent,
            view: DashboardView,
            values: Interpolation,
        ): Outcome<PanelItems>? =
            if (content is AlertListContent) {
                alerts.read(
                    profile = view.profile,
                    content =
                        content.copy(
                            name = values.plain(content.name),
                            matchers = values.plain(content.matchers),
                        ),
                    dashboard = view.resolved.dashboard.uid,
                )
            } else {
                null
            }
    }
