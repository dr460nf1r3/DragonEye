package org.dr460nf1r3.dragoneye.feature.silences

import kotlinx.coroutines.channels.Channel
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The [server] does each write at once, but its answer comes only with [answer]. */
internal class SlowControl(
    private val server: SilenceControl,
) : SilenceControl by server {
    private val answers = Channel<Unit>(Channel.UNLIMITED)

    fun answer() {
        answers.trySend(Unit)
    }

    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> = server.save(profile, draft).also { answers.receive() }

    override suspend fun expire(
        profile: Profile,
        id: SilenceId,
    ): Outcome<Unit> = server.expire(profile, id).also { answers.receive() }
}
