package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** One time that an alert fired, as the relay stored it. */
@Serializable
public data class AlertOccurrence(
    val id: Long,
    val fingerprint: Fingerprint,
    override val labels: Map<String, String>,
    override val annotations: Map<String, String>,
    @Serializable(InstantSerializer::class)
    val startedAt: Instant,
    /**
     * Null while the alert fires. Without access to Alertmanager the relay does not know the end of a silenced alert,
     * and this stays null. Compare with the alerts of [AlertSource] before you show it as firing.
     */
    @Serializable(InstantSerializer::class)
    val resolvedAt: Instant?,
    /** The last time that the relay knew about this occurrence from Alertmanager. */
    @Serializable(InstantSerializer::class)
    val notifiedAt: Instant,
    val generatorUrl: String?,
) : DescribedAlert
