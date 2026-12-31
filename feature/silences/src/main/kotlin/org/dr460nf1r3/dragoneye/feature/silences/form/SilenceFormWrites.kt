package org.dr460nf1r3.dragoneye.feature.silences.form

import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PrefilledWrites
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceActions
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import javax.inject.Inject

/** The writes of the form, whose values can be from another place with the same change. */
internal class SilenceFormWrites
    @Inject
    constructor(
        private val actions: SilenceActions,
        private val prefilled: PrefilledWrites,
    ) {
        /** The [origin] is that of the values. */
        suspend fun save(
            origin: FormOrigin?,
            profile: Profile,
            draft: SilenceDraft,
            isConfirmed: Boolean,
        ): Outcome<Submission> =
            actions.submit(
                profile = profile,
                draft = draft,
                isConfirmed = isConfirmed,
                write = SilenceProblem.Write.SAVE,
                through = { request ->
                    prefilled.write(origin, isSaved = { it is Submission.Saved }, write = request)
                },
            )

        suspend fun undo(change: SilenceChange): Outcome<Unit> = actions.undo(change)
    }
