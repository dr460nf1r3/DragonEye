package org.dr460nf1r3.dragoneye.data.alertmanager

import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceListener
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/**
 * Tells the [listener] each change that the server accepted, from whichever screen it comes. Without an answer the
 * server can have the change too, and the listener reads the silences again.
 */
internal class AnnouncedSilenceControl(
    private val control: SilenceControl,
    private val listener: SilenceListener,
) : SilenceControl by control {
    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> = control.save(profile, draft).announced(profile)

    override suspend fun expire(
        profile: Profile,
        id: SilenceId,
    ): Outcome<Unit> = control.expire(profile, id).announced(profile)

    private suspend fun <T> Outcome<T>.announced(profile: Profile): Outcome<T> {
        val isRefused = this is Outcome.Failure && error != StackError.AnswerLost
        if (!isRefused) listener.onChanged(profile.id)
        return this
    }
}
