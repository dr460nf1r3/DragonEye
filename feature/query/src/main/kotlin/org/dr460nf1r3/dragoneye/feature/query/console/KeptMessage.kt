package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.feature.query.R

/** Tells if the phone kept a query. A newer [notice] replaces the message. */
@Composable
internal fun KeptMessage(
    notice: ConsoleNotice?,
    snackbars: SnackbarHostState,
    onForget: () -> Unit,
) {
    val currentOnForget by rememberUpdatedState(onForget)
    val text =
        when (notice) {
            null -> null
            is ConsoleNotice.Saved -> stringResource(R.string.console_saved, notice.name)
            is ConsoleNotice.NotKept -> stringResource(R.string.console_not_kept, notice.error.message().explanation)
        }
    LaunchedEffect(notice, snackbars) {
        if (text != null) {
            snackbars.showSnackbar(text)
            currentOnForget()
        }
    }
}
