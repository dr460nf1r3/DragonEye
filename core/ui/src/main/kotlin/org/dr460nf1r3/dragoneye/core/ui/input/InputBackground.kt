package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalInputBackground = staticCompositionLocalOf { InputBackground.SCREEN }

/** What is behind a field. The container of the field must be visible on it. */
internal enum class InputBackground {
    SCREEN,

    /** A sheet or a card. */
    RAISED,
    DIALOG,
}

/** For the fields on a card, which sets it itself. The pages of a sheet do the same. */
@NonRestartableComposable
@Composable
internal fun RaisedInputs(content: @Composable () -> Unit) {
    InputsOn(InputBackground.RAISED, content)
}

/** For the fields in a dialog, which sets it itself. Its own colour is the usual container of a field. */
@NonRestartableComposable
@Composable
internal fun DialogInputs(content: @Composable () -> Unit) {
    InputsOn(InputBackground.DIALOG, content)
}

@Composable
internal fun InputsOn(
    background: InputBackground,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalInputBackground provides background, content = content)
}
