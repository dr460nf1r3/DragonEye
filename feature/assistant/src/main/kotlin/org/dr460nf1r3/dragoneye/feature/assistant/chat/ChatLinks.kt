package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget

/** The screens of the app that the chat opens. */
@Immutable
data class ChatLinks(
    val onOpen: (StepTarget) -> Unit,
    /** Opens the usual form with the values of the action. The write of the form changes the suggestion. */
    val onChange: (SuggestionForm, SuggestedAction) -> Unit,
    val onSettings: () -> Unit,
    val onSignIn: () -> Unit,
)
