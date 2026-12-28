package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The Grafana and the dashboard that have a link. */
@Serializable
public data class LinkBase(
    val grafanaUrl: String,
    val uid: String,
)
