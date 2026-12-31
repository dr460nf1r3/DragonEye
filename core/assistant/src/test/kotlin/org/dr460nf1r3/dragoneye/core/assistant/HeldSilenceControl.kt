package org.dr460nf1r3.dragoneye.core.assistant

import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The server has each new silence at once, but its answer can take its time. */
internal class HeldSilenceControl(
    private val silences: SilenceControl,
) : SilenceControl by silences {
    var beforeAnswer: suspend () -> Unit = {}

    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> = silences.save(profile, draft).also { beforeAnswer() }
}
