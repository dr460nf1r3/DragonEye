package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId

internal data class SuggestionActions(
    val onConfirm: (SuggestionId) -> Unit = {},
    /** Checks an old suggestion again. It never writes, so a double tap on it confirms nothing. */
    val onCheck: (SuggestionId) -> Unit = {},
    /** The second confirmation for many alerts. It is not the first one again, so a double tap has no effect. */
    val onConfirmMany: (SuggestionId) -> Unit = {},
    val onCancelMany: (SuggestionId) -> Unit = {},
    val onDismiss: (SuggestionId) -> Unit = {},
    /** Opens the usual form. */
    val onChange: (Suggestion) -> Unit = {},
    val onUndo: (SuggestionId) -> Unit = {},
    val onSignIn: () -> Unit = {},
)
