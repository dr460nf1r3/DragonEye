package org.dr460nf1r3.dragoneye.feature.silences.action

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.takeBack
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The writes of the list and of the form, which are next to each other on a wide screen. Each one goes on after the end
 * of its caller.
 */
@Singleton
internal class SilenceActions
    @Inject
    constructor(
        private val remote: RemoteControl,
        silences: SilenceControl,
        private val writes: SilenceWrites,
        private val clock: Clock,
    ) {
        private val count = MutableStateFlow(0)

        private val counted =
            object : SilenceControl by silences {
                override suspend fun save(
                    profile: Profile,
                    draft: SilenceDraft,
                ): Outcome<SilenceId> = silences.save(profile, draft).counted()

                override suspend fun expire(
                    profile: Profile,
                    id: SilenceId,
                ): Outcome<Unit> = silences.expire(profile, id).counted()
            }

        /** Counts the writes that the server has or can have. The list loads again after each one. */
        val changes: StateFlow<Int> = count.asStateFlow()

        /** The [write] says for a late problem what the user wanted. */
        suspend fun submit(
            profile: Profile,
            draft: SilenceDraft,
            isConfirmed: Boolean,
            write: SilenceProblem.Write,
        ): Outcome<Submission> = writes.finish(profile, write) { remote.submit(profile, draft, isConfirmed).counted() }

        suspend fun expire(
            profile: Profile,
            silence: Silence,
        ): Outcome<SilenceChange> =
            writes.finish(profile, SilenceProblem.Write.END) {
                counted.expire(profile, silence.id).then {
                    Outcome.Success(SilenceChange(profile, saved = null, before = silence))
                }
            }

        suspend fun undo(change: SilenceChange): Outcome<Unit> =
            writes.finish(change.profile, SilenceProblem.Write.UNDO) {
                counted.takeBack(
                    profile = change.profile,
                    saved = change.saved,
                    before = change.before,
                    now = clock.instant(),
                )
            }

        private fun <T> Outcome<T>.counted(): Outcome<T> {
            val isPossible = this is Outcome.Success || this == Outcome.Failure(StackError.AnswerLost)
            if (isPossible) count.update { it + 1 }
            return this
        }
    }
