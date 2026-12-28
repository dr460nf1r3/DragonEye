package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import java.time.Instant

@Immutable
internal sealed interface SilenceFormState {
    data object Loading : SilenceFormState

    /** The alert or the silence for the form does not exist any more. */
    data object Gone : SilenceFormState

    data class Failed(
        val error: StackError,
    ) : SilenceFormState

    data class Editing(
        val form: SilenceForm,
        val isNew: Boolean,
        /** Null if the silence starts immediately or is active. */
        val start: Instant? = null,
        val matched: MatchedAlerts = MatchedAlerts.Loading,
        /** Empty until the user tries to save. */
        val problems: Set<SilenceProblem> = emptySet(),
        val question: Submission.NeedsConfirmation? = null,
        val isSaving: Boolean = false,
        /** Why the last attempt to save did not work. */
        val error: StackError? = null,
    ) : SilenceFormState

    data class Saved(
        val end: Instant,
        val change: SilenceChange,
        val isUndoing: Boolean = false,
        /** Why the undo did not work. */
        val error: StackError? = null,
    ) : SilenceFormState {
        /** An undo can create the earlier silence again. A repeat of one whose answer was lost could make a copy. */
        val isUndoPossible: Boolean get() = !isUndoing && error != StackError.AnswerLost
    }

    data object Undone : SilenceFormState
}
