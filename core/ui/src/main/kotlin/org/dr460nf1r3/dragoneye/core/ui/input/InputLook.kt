package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

private val BORDER = 2.dp

/** What all fields have in common. A field that is not an [InputField] takes its look from here. */
public object InputLook {
    public val containerColor: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.inputContainer(LocalInputBackground.current)

    /** The corners of one line make a round end at the usual height. With a large font they stay clear of the label. */
    @Composable
    @ReadOnlyComposable
    public fun shape(lineLimits: TextFieldLineLimits): Shape =
        if (lineLimits == TextFieldLineLimits.SingleLine) {
            MaterialTheme.shapes.extraLarge
        } else {
            MaterialTheme.shapes.large
        }

    /** Has no colour without the focus and without an error. */
    @Composable
    public fun border(
        isFocused: Boolean,
        isError: Boolean = false,
    ): BorderStroke {
        val color by animateColorAsState(
            targetValue = MaterialTheme.colorScheme.inputBorder(isFocused, isError),
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        )
        return BorderStroke(BORDER, color)
    }
}

@Composable
internal fun inputColors(): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    val placeholder = scheme.inputPlaceholder()
    return TextFieldDefaults.colors(
        focusedPlaceholderColor = placeholder,
        unfocusedPlaceholderColor = placeholder,
        errorPlaceholderColor = placeholder,
        errorTrailingIconColor = scheme.onSurfaceVariant,
    )
}

// The highest container is too close to a dialog in the light theme, so a field there has the colour of the screen.
internal fun ColorScheme.inputContainer(background: InputBackground): Color =
    when (background) {
        InputBackground.SCREEN -> surfaceContainerHigh
        InputBackground.RAISED -> surfaceContainerHighest
        InputBackground.DIALOG -> surface
    }

internal fun ColorScheme.inputPlaceholder(): Color = onSurfaceVariant

internal fun ColorScheme.inputBorder(
    isFocused: Boolean,
    isError: Boolean,
): Color =
    when {
        isError -> error
        isFocused -> primary
        else -> primary.copy(alpha = 0f)
    }
