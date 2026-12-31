package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Immutable
internal data class ActionState(
    val running: Set<Running> = emptySet(),
    val question: Question? = null,
    /** The open sheet for a silence. */
    val choice: SilenceChoice? = null,
    val notice: ActionNotice? = null,
    /** Differs between two equal notices. */
    val count: Int = 0,
) {
    /** The same alert can be in another profile, so an action alone does not say what it is about. */
    data class Running(
        val profile: ProfileId,
        val action: AlertAction,
    )

    /** The silence matches more alerts than the user possibly expects, so nothing is saved yet. */
    data class Question(
        val attempt: Attempt,
        val submission: Submission.NeedsConfirmation,
    )
}

internal fun ActionState.isRunning(
    profile: ProfileId,
    alert: Alert,
): Boolean = running.any { it.profile == profile && alert.fingerprint in it.action.fingerprints }

internal fun ActionState.isRunning(silence: SilenceId): Boolean = running.any { it.action.silenceId == silence }

/** A second tap must not make a second silence. */
internal fun ActionState.isRunning(next: ActionState.Running): Boolean =
    running.filter { it.profile == next.profile }.any { other ->
        val isSameSilence = other.action.silenceId != null && other.action.silenceId == next.action.silenceId
        isSameSilence || other.action.fingerprints.any(next.action.fingerprints::contains)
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
