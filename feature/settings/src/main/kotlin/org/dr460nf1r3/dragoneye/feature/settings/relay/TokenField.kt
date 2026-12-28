package org.dr460nf1r3.dragoneye.feature.settings.relay

import androidx.compose.foundation.text.input.TextFieldState

/** The field for the token. Its hint and the save of the form both use this, so they cannot disagree. */
internal enum class TokenField {
    /** A save stores the text. */
    PASTED,

    /** A save uses the token that the app has. */
    KEPT,

    /** The app has no token. */
    EMPTY,

    /** No save is possible, because the app must not use an older token without a question. */
    ENTER_AGAIN,
}

internal fun RelayState.tokenField(token: TextFieldState): TokenField =
    when {
        token.text.isNotBlank() -> TokenField.PASTED
        this is RelayProblem.NotSaved -> TokenField.ENTER_AGAIN
        this is RelayState.Kept || this is RelayProblem.Failed -> TokenField.KEPT
        else -> TokenField.EMPTY
    }
