package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The dashboards and the data sources that the user can read in Grafana. */
public interface DashboardCatalog {
    /** An empty [text] gives all dashboards. */
    public suspend fun search(
        profile: Profile,
        text: String,
    ): Outcome<List<DashboardSummary>>

    public suspend fun load(
        profile: Profile,
        uid: String,
    ): Outcome<Dashboard>

    public suspend fun setStarred(
        profile: Profile,
        uid: String,
        isStarred: Boolean,
    ): Outcome<Unit>

    public suspend fun dataSources(profile: Profile): Outcome<List<DataSource>>
}
