package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

/** What the user silences, before the end and the comment are known. */
internal data class SilenceChoice(
    val profile: ProfileId,
    val alerts: List<Alert>,
    /** The labels that all [alerts] share. The silence matches each alert that has them. */
    val labels: Map<String, String>,
    val matched: Int,
    val openedAt: Instant,
)
