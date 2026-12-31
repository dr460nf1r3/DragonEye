package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/** The end of an attempt to carry out an action. */
internal sealed interface ActionResult {
    data class Done(
        val undo: SuggestionUndo?,
    ) : ActionResult

    /** The app read again what the action is about, and the user must confirm with this number of [alerts]. */
    data class Renewed(
        /** Null for an action without a silence. */
        val alerts: Int?,
    ) : ActionResult

    data class NeedsConfirmation(
        val alerts: Int,
        val refusal: UnlockResult.Refused?,
    ) : ActionResult

    data object Outdated : ActionResult

    data class Failed(
        val error: StackError,
    ) : ActionResult
}
