package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R

/** A field for a password or a token. The user can show the text that they typed. */
@Composable
public fun SecretField(
    state: TextFieldState,
    label: String,
    isEnabled: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    problem: String? = null,
) {
    var isVisible by remember { mutableStateOf(false) }
    SecretInputField(
        state = state,
        label = label,
        isVisible = isVisible,
        modifier = modifier,
        isEnabled = isEnabled,
        hint = hint,
        problem = problem,
        action =
            InputAction(
                icon = if (isVisible) R.drawable.ui_hide else R.drawable.ui_show,
                description = stringResource(if (isVisible) R.string.ui_hide else R.string.ui_show),
                onClick = { isVisible = !isVisible },
            ),
        onKeyboardAction = { onDone() },
    )
}

/** Gives the text and removes it from the field and from its history, so it is only used once. */
public fun TextFieldState.takeSecret(): String {
    val secret = text.toString()
    clearSecret()
    return secret
}

/** Also removes the text from the history of the field. */
public fun TextFieldState.clearSecret() {
    clearText()
    undoState.clearHistory()
}
