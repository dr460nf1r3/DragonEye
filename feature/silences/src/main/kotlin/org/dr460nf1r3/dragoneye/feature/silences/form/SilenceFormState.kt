package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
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
        /** Asks the user, because the silence matches this number of alerts. */
        val question: Int? = null,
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
    ) : SilenceFormState

    data object Undone : SilenceFormState
}
