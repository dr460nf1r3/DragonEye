package org.dr460nf1r3.dragoneye.feature.silences

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import java.time.Clock
import java.time.ZoneOffset

/**
 * As in Alertmanager, a silence with other matchers ends the old one and gets a new ID. An active silence with another
 * start and a pending one that starts now do the same.
 */
internal class ReplacingControl(
    private val silences: FakeSilenceControl,
    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC),
) : SilenceControl by silences {
    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> {
        val old: Silence? = silences.silences.find { it.id == draft.id }
        val saved =
            if (old == null || old.accepts(draft)) {
                silences.save(profile, draft)
            } else {
                silences.expire(profile, old.id).then { silences.save(profile, draft.copy(id = null)) }
            }
        return saved.also { markPending() }
    }

    private fun Silence.accepts(draft: SilenceDraft): Boolean {
        val start = draft.start
        val isStartPossible =
            when (state) {
                SilenceState.ACTIVE -> start == this.start
                SilenceState.PENDING -> start != null && start >= clock.instant()
                SilenceState.EXPIRED -> false
            }
        return matchers == draft.matchers && isStartPossible
    }

    private fun markPending() =
        silences.silences.replaceAll { silence ->
            val isPending = silence.state == SilenceState.ACTIVE && silence.start > clock.instant()
            if (isPending) silence.copy(state = SilenceState.PENDING) else silence
        }
}
