package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A dashboard with the options and the value of each variable, and with one copy of a panel or row for each repeat. */
@Serializable
public data class ResolvedDashboard(
    val dashboard: Dashboard,
    val variables: List<ResolvedVariable>,
    val rows: List<Row>,
    /** Without the links that lead to neither a dashboard nor a web page. */
    val links: List<ResolvedLink> = emptyList(),
)
