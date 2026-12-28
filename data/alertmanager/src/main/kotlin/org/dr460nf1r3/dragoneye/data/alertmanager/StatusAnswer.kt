package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.Peer
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.State
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** Without the configuration, which Alertmanager also sends. It can have secrets, and the app does not show it. */
@Serializable
internal data class StatusAnswer(
    private val cluster: Cluster,
    private val versionInfo: Version,
    /** The time of the start, although the name says otherwise. */
    @Serializable(InstantSerializer::class)
    private val uptime: Instant,
) {
    fun toStatus(): AlertmanagerStatus =
        AlertmanagerStatus(
            version = versionInfo.version,
            startedAt = uptime,
            cluster =
                AlertmanagerStatus.Cluster(
                    state = State.entries.find { it.name.equals(cluster.status, ignoreCase = true) } ?: State.DISABLED,
                    peers = cluster.peers.map { Peer(name = it.name, address = it.address) },
                ),
        )

    @Serializable
    data class Version(
        val version: String,
    )

    @Serializable
    data class Cluster(
        val status: String,
        val peers: List<PeerAnswer> = emptyList(),
    )

    @Serializable
    data class PeerAnswer(
        val name: String,
        val address: String,
    )
}
