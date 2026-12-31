package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/** Where a suggestion is. An error is only known until the end of the process. */
@Serializable
public sealed interface SuggestionStatus {
    /** The card has its buttons. */
    @Serializable
    public data class Open(
        /** True if the app counted the alerts again after the suggestion was too old. The user must confirm again. */
        val isRenewed: Boolean = false,
        /** Why the last confirmation wrote nothing. */
        @Transient
        val error: StackError? = null,
    ) : SuggestionStatus

    /** The silence would match many [alerts], so the user must confirm a second time. Nothing is written. */
    @Serializable
    public data class NeedsConfirmation(
        val alerts: Int,
        /** Why the last second confirmation did not count. */
        @Transient
        val refusal: UnlockResult.Refused? = null,
    ) : SuggestionStatus

    /** The write or the undo runs. */
    @Serializable
    public data object Running : SuggestionStatus

    @Serializable
    public data class Done(
        /** Null if the app cannot take the action back, for example the deletion of an annotation. */
        val undo: SuggestionUndo?,
        /** Why the last undo failed. */
        @Transient
        val undoError: StackError? = null,
    ) : SuggestionStatus

    /** The write failed, or nobody knows its result. The user can look at the state of the stack. */
    @Serializable
    public data class Failed(
        @Transient
        val error: StackError? = null,
    ) : SuggestionStatus

    @Serializable
    public data class Refused(
        val reason: Reason,
    ) : SuggestionStatus

    @Serializable
    public data object Dismissed : SuggestionStatus

    /** The user opened the usual form and saved other values. */
    @Serializable
    public data object Changed : SuggestionStatus

    @Serializable
    public data object Undone : SuggestionStatus

    @Serializable
    public enum class Reason {
        /** The access of the assistant is _Read only_ now. */
        READ_ONLY,

        /** The chat belongs to another profile, or the user changed. */
        OTHER_PROFILE,

        /** Another person changed or removed what the suggestion is about. */
        OUTDATED,
    }
}
