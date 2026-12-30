package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.input.InputAction
import org.dr460nf1r3.dragoneye.core.ui.input.InputParts
import org.dr460nf1r3.dragoneye.core.ui.input.StateInput

/** Its placeholder is all that says what it is for, so TalkBack also reads it when a text hides it. */
@Composable
public fun SearchField(
    text: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
) {
    val focus = remember { FocusRequester() }
    if (isFocused) SideEffect(Unit) { focus.requestFocus() }
    val clear = InputAction(R.drawable.ui_clear, stringResource(R.string.ui_clear_search), onClick = text::clearText)
    val hasText = text.text.isNotEmpty()
    StateInput(
        state = text,
        parts =
            InputParts(
                lineLimits = TextFieldLineLimits.SingleLine,
                placeholder = placeholder,
                leadingIcon = { Icon(painterResource(R.drawable.ui_search), contentDescription = null) },
                action = clear.takeIf { hasText },
            ),
        modifier =
            modifier.focusRequester(focus).semantics { if (hasText) contentDescription = placeholder },
    )
}
