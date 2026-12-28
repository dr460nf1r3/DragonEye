package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public sealed interface DashboardZone {
    /** The zone of the phone. Grafana calls it `browser`. */
    @Serializable
    public data object Device : DashboardZone

    @Serializable
    public data class Fixed(
        val zoneId: String,
    ) : DashboardZone
}
