package org.dr460nf1r3.dragoneye.feature.silences.action

import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Counts the writes of [silences] as [changes]. */
internal class CountedSilences(
    private val silences: SilenceControl,
    private val changes: SilenceChanges,
) : SilenceControl by silences {
    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> = silences.save(profile, draft).also(changes::add)

    override suspend fun expire(
        profile: Profile,
        id: SilenceId,
    ): Outcome<Unit> = silences.expire(profile, id).also(changes::add)
}
