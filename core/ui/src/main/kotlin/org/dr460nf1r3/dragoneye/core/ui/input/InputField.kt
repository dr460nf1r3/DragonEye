package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * A field of a form. The [hint] is below it, and the [problem] takes its place. The [placeholder] is only visible in an
 * empty field that has the focus.
 */
@Composable
public fun InputField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    placeholder: String? = null,
    hint: String? = null,
    problem: String? = null,
    action: InputAction? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    StateInput(
        state = state,
        parts =
            InputParts(
                lineLimits = lineLimits,
                isEnabled = isEnabled,
                label = label,
                placeholder = placeholder,
                hint = hint,
                problem = problem,
                action = action,
            ),
        modifier = modifier,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
    )
}

/**
 * An [InputField] for a form whose view model has the text. Without [hasRoomForProblem], only the border and TalkBack
 * tell the [problem], and the caller shows it below the row of the field.
 */
@Composable
public fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    problem: String? = null,
    hasRoomForProblem: Boolean = true,
    action: InputAction? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    StateInput(
        state = rememberSyncedState(value, onValueChange),
        parts =
            InputParts(
                lineLimits = lineLimits,
                label = label,
                hint = hint,
                problem = problem,
                hasRoomForProblem = hasRoomForProblem,
                action = action,
            ),
        modifier = modifier,
        keyboardOptions = keyboardOptions,
    )
}

/** An [InputField] that hides its text, apart from the last character, until it [isVisible]. */
@Composable
public fun SecretInputField(
    state: TextFieldState,
    label: String,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    hint: String? = null,
    problem: String? = null,
    action: InputAction? = null,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val parts =
        InputParts(
            lineLimits = TextFieldLineLimits.SingleLine,
            isEnabled = isEnabled,
            label = label,
            hint = hint,
            problem = problem,
            action = action,
        )
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    BasicSecureTextField(
        state = state,
        modifier = modifier.inputField(parts),
        enabled = isEnabled,
        textStyle = inputText(parts, isFocused),
        onKeyboardAction = onKeyboardAction,
        interactionSource = interaction,
        cursorBrush = inputCursor(parts),
        decorator = inputDecorator(state, parts, interaction),
        textObfuscationMode = if (isVisible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
    )
}

@Composable
internal fun StateInput(
    state: TextFieldState,
    parts: InputParts,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    BasicTextField(
        state = state,
        modifier = modifier.inputField(parts),
        enabled = parts.isEnabled,
        textStyle = inputText(parts, isFocused),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = parts.lineLimits,
        interactionSource = interaction,
        cursorBrush = inputCursor(parts),
        decorator = inputDecorator(state, parts, interaction),
    )
}
