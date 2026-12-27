package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Instant

/** Keeps the silences in memory. As in Alertmanager, a new silence gets an ID and an expired one stays in the list. */
class FakeSilenceControl(
    /** Each call fails with this error while it is not null. */
    var error: StackError? = null,
) : SilenceControl {
    /** The server does each write, but its answer does not arrive. */
    var areAnswersLost = false
    val silences = mutableListOf<Silence>()

    /** Each draft that a call saved. */
    val saved = mutableListOf<SilenceDraft>()

    override suspend fun silences(profile: Profile): Outcome<List<Silence>> = error.orElse { silences.toList() }

    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> =
        error
            .orElse {
                saved += draft
                val silence = draft.toSilence(draft.id ?: SilenceId("silence-${saved.size}"))
                silences.removeAll { it.id == silence.id }
                silences += silence
                silence.id
            }.orLost()

    override suspend fun expire(
        profile: Profile,
        id: SilenceId,
    ): Outcome<Unit> {
        val isUnknown = silences.none { it.id == id }
        return (error ?: StackError.NotFound.takeIf { isUnknown })
            .orElse {
                silences.replaceAll { if (it.id == id) it.copy(state = SilenceState.EXPIRED) else it }
            }.orLost()
    }

    private fun <T> Outcome<T>.orLost(): Outcome<T> =
        if (areAnswersLost && this is Outcome.Success) Outcome.Failure(StackError.AnswerLost) else this

    private fun SilenceDraft.toSilence(id: SilenceId) =
        Silence(
            id = id,
            matchers = matchers,
            start = start ?: Instant.EPOCH,
            end = end,
            creator = creator,
            comment = comment,
            annotations = annotations,
            state = SilenceState.ACTIVE,
        )
}
