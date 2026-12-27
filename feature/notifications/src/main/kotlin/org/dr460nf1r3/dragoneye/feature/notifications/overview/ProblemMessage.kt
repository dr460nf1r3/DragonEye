package org.dr460nf1r3.dragoneye.feature.notifications.overview

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.feature.notifications.R

/** Says why the last change was not saved. The control on the screen then still has the old value. */
@Composable
internal fun ProblemMessage(
    problem: StackError?,
    snackbars: SnackbarHostState,
    onForget: () -> Unit,
) {
    val currentOnForget by rememberUpdatedState(onForget)
    val text = problem?.let { stringResource(R.string.notifications_not_saved, it.message().explanation) }
    LaunchedEffect(text, snackbars) {
        if (text != null) {
            snackbars.showSnackbar(text, duration = SnackbarDuration.Long)
            currentOnForget()
        }
    }
}
