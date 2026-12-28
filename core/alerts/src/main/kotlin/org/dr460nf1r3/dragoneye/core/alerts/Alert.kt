package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** An alert that fires now. Alertmanager does not give the alerts that are resolved. */
@Serializable
public data class Alert(
    val fingerprint: Fingerprint,
    override val labels: Map<String, String>,
    override val annotations: Map<String, String>,
    val state: AlertState,
    val receivers: List<String>,
    @Serializable(InstantSerializer::class)
    val startedAt: Instant,
    /** The silences that are active for the alert now. */
    val silencedBy: List<SilenceId>,
    /** The page of the rule in Prometheus. */
    val generatorUrl: String?,
) : DescribedAlert
