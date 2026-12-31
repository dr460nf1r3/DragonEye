package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

/** What the user silences, before the end and the comment are known. */
internal sealed interface SilenceChoice {
    /** The alerts that fire now and match. It can be more than the user chose. */
    val matched: Int
    val openedAt: Instant

    /** One silence for all [alerts]. */
    data class Shared(
        val profile: ProfileId,
        val alerts: List<Alert>,
        /** The labels that all [alerts] share. The silence matches each alert that has them. */
        val labels: Map<String, String>,
        /** An alert that has one of these labels too gets no silence. */
        val leftOut: List<String>,
        override val matched: Int,
        override val openedAt: Instant,
    ) : SilenceChoice

    /** One silence for each alert that the user [selected]. */
    data class Each(
        val selected: List<AlertsOf>,
        override val matched: Int,
        override val openedAt: Instant,
    ) : SilenceChoice
}

internal fun SilenceChoice.start(
    end: SilenceEnd,
    comment: String,
): ActionEvent =
    when (this) {
        is SilenceChoice.Shared -> {
            ActionEvent.Start(profile, AlertAction.SilenceAlerts(alerts, end, comment))
        }

        is SilenceChoice.Each -> {
            ActionEvent.StartEach(
                selected.map { (profile, alerts) -> profile to AlertAction.SilenceAlerts(alerts, end, comment) },
            )
        }
    }
