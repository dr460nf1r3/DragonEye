package org.dr460nf1r3.dragoneye.feature.silences

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl

/** As in Alertmanager, a silence with other matchers ends the old one and gets a new ID. */
internal class ReplacingControl(
    private val silences: FakeSilenceControl,
) : SilenceControl by silences {
    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> {
        val old: Silence? = silences.silences.find { it.id == draft.id }
        return if (old == null || old.matchers == draft.matchers) {
            silences.save(profile, draft)
        } else {
            silences.expire(profile, old.id).then { silences.save(profile, draft.copy(id = null)) }
        }
    }
}
