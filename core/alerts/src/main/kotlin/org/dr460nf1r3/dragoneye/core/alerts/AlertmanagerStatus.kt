package org.dr460nf1r3.dragoneye.core.alerts

import java.time.Instant

public data class AlertmanagerStatus(
    val version: String,
    val startedAt: Instant,
    val cluster: Cluster,
) {
    public data class Cluster(
        val state: State,
        val peers: List<Peer>,
    )

    /** A single Alertmanager without a cluster is [DISABLED]. */
    public enum class State { READY, SETTLING, DISABLED }

    public data class Peer(
        val name: String,
        val address: String,
    )
}
