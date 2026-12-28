package org.dr460nf1r3.dragoneye.feature.silences.action

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** The writes of the list and of the form, which are next to each other on a wide screen. */
@Singleton
internal class SilenceActions
    @Inject
    constructor(
        private val remote: RemoteControl,
        private val silences: SilenceControl,
        private val clock: Clock,
    ) {
        private val count = MutableStateFlow(0)

        /** Counts the writes that the server has or can have. The list loads again after each one. */
        val changes: StateFlow<Int> = count.asStateFlow()

        suspend fun submit(
            profile: Profile,
            draft: SilenceDraft,
            isConfirmed: Boolean,
        ): Outcome<Submission> = remote.submit(profile, draft, isConfirmed).counted()

        suspend fun expire(
            profile: Profile,
            silence: Silence,
        ): Outcome<SilenceChange> =
            silences.expire(profile, silence.id).counted().then {
                Outcome.Success(SilenceChange(profile, saved = null, before = silence))
            }

        /** Restores the earlier silence before it ends the new one, so a failure leaves no alert without a silence. */
        suspend fun undo(change: SilenceChange): Outcome<Unit> {
            val before =
                change.before?.takeIf { silence ->
                    silence.state != SilenceState.EXPIRED && silence.end > clock.instant()
                }
            val isSameSilence = before != null && before.id == change.saved
            return restore(change.profile, before, isSameSilence).then {
                val added = change.saved.takeUnless { isSameSilence }
                added?.let { id -> silences.expire(change.profile, id).counted() } ?: Outcome.Success(Unit)
            }
        }

        // It covers what it covered before the action, so this does not count the alerts and needs no confirmation.
        private suspend fun restore(
            profile: Profile,
            before: Silence?,
            isSameSilence: Boolean,
        ): Outcome<Unit> {
            val draft = if (isSameSilence) before?.toDraft() else before?.toNewDraft()
            return draft?.let { silences.save(profile, it).counted().then { Outcome.Success(Unit) } }
                ?: Outcome.Success(Unit)
        }

        private fun <T> Outcome<T>.counted(): Outcome<T> {
            val isPossible = this is Outcome.Success || this == Outcome.Failure(StackError.AnswerLost)
            if (isPossible) count.update { it + 1 }
            return this
        }

        // Alertmanager does not start an ended silence again, so it needs a copy.
        private fun Silence.toNewDraft(): SilenceDraft =
            toDraft().copy(id = null, start = start.takeIf { state == SilenceState.PENDING })
    }
