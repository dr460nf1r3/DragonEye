package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.Submission

@Immutable
internal data class ActionState(
    val running: Set<AlertAction> = emptySet(),
    val question: Question? = null,
    /** The open sheet for a silence. */
    val choice: SilenceChoice? = null,
    val notice: ActionNotice? = null,
    /** Differs between two equal notices. */
    val count: Int = 0,
) {
    /** The silence matches more alerts than the user possibly expects, so nothing is saved yet. */
    data class Question(
        val attempt: Attempt,
        val submission: Submission.NeedsConfirmation,
    )
}

internal fun ActionState.isRunning(alert: Alert): Boolean = running.any { alert.fingerprint in it.fingerprints }

internal fun ActionState.isRunning(silence: SilenceId): Boolean = running.any { it.silenceId == silence }

/** A second tap must not make a second silence. */
internal fun ActionState.isRunning(action: AlertAction): Boolean =
    running.any { other ->
        val isSameSilence = other.silenceId != null && other.silenceId == action.silenceId
        isSameSilence || other.fingerprints.any(action.fingerprints::contains)
    }

private val AlertAction.fingerprints: Set<Fingerprint>
    get() =
        when (this) {
            is AlertAction.Acknowledge -> alerts
            is AlertAction.SilenceAlerts -> alerts
            is AlertAction.Extend, is AlertAction.EndSilence -> emptyList()
        }.map(Alert::fingerprint).toSet()

private val AlertAction.silenceId: SilenceId?
    get() =
        when (this) {
            is AlertAction.Extend -> silence.id
            is AlertAction.EndSilence -> silence.id
            is AlertAction.Acknowledge, is AlertAction.SilenceAlerts -> null
        }
