package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

/** Fills a screen or a pane that did not load. It offers the action that can solve the [error]. */
@Composable
public fun ErrorState(
    error: StackError,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = error.message()
    EmptyState(
        title = message.title,
        explanation = message.explanation,
        severity = error.severity,
        modifier = modifier,
    ) {
        ErrorAction(error = error, onRetry = onRetry, onSignIn = onSignIn)
    }
}

@PreviewLightDark
@Composable
private fun ErrorStatePreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        ErrorState(error = StackError.Unreachable, onRetry = {}, onSignIn = {})
    }
}
