package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** What a link gives to the dashboard that it opens. The dashboard itself decides about everything that is missing. */
@Serializable
public data class DashboardStart(
    val window: TimeWindow? = null,
    val selection: VariableSelection = VariableSelection(),
    val timeZone: DashboardZone? = null,
)
