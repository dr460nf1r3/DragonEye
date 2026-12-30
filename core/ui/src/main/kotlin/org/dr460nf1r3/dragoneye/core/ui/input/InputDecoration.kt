package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle

/** For the field itself, so TalkBack reads the problem with it. */
internal fun Modifier.inputField(parts: InputParts): Modifier =
    fillMaxWidth()
        .semantics { parts.problem?.let(::error) }
        .defaultMinSize(minWidth = TextFieldDefaults.MinWidth, minHeight = TextFieldDefaults.MinHeight)

// A dialog has a smaller text style for its content, and all fields have the same.
@Composable
internal fun inputText(
    parts: InputParts,
    isFocused: Boolean,
): TextStyle =
    MaterialTheme.typography.bodyLarge
        .copy(color = inputColors().textColor(enabled = parts.isEnabled, isError = parts.isError, focused = isFocused))

@Composable
internal fun inputCursor(parts: InputParts): Brush = SolidColor(inputColors().cursorColor(parts.isError))

/** The size of the icons also sets their distance to the edge, so a sheet with visible sizes does not change it. */
@Composable
internal fun inputDecorator(
    state: TextFieldState,
    parts: InputParts,
    interaction: InteractionSource,
): TextFieldDecorator {
    val decorator =
        TextFieldDefaults.decorator(
            state = state,
            enabled = parts.isEnabled,
            lineLimits = parts.lineLimits,
            outputTransformation = null,
            interactionSource = interaction,
            label = parts.label?.let { { Text(it) } },
            placeholder = parts.placeholder?.let { { Text(it) } },
            leadingIcon = parts.leadingIcon,
            trailingIcon = parts.action?.let { { ActionButton(it) } },
            supportingText = supportingText(parts),
            isError = parts.isError,
            colors = inputColors(),
            container = { Container(parts, interaction) },
        )
    val target = LocalViewConfiguration.current.minimumTouchTargetSize.width
    return TextFieldDecorator { field ->
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides target) { decorator.Decoration(field) }
    }
}

// The field already has the problem for TalkBack, which would otherwise read it two times.
private fun supportingText(parts: InputParts): (@Composable () -> Unit)? {
    val problem = parts.problem?.takeIf { parts.hasRoomForProblem }
    return when {
        problem != null -> {
            { Text(problem, Modifier.semantics { hideFromAccessibility() }) }
        }

        parts.hint != null -> {
            { Text(parts.hint) }
        }

        else -> {
            null
        }
    }
}

// Material draws it behind the field but not behind the text below, so the border is not around this text.
@Composable
private fun Container(
    parts: InputParts,
    interaction: InteractionSource,
) {
    val isFocused by interaction.collectIsFocusedAsState()
    val shape = InputLook.shape(parts.lineLimits)
    Box(Modifier.background(InputLook.containerColor, shape).border(InputLook.border(isFocused, parts.isError), shape))
}
