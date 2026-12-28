package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.message

/** The place for the message that tells if the phone kept a query. A newer [notice] replaces the message. */
@Composable
internal fun KeptMessage(
    notice: KeptNotice?,
    onForget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbars = remember { SnackbarHostState() }
    val currentOnForget by rememberUpdatedState(onForget)
    val text =
        when (notice) {
            null -> null
            is KeptNotice.Saved -> stringResource(R.string.queryview_saved, notice.name)
            is KeptNotice.NotKept -> stringResource(R.string.queryview_not_kept, notice.error.message().explanation)
        }
    LaunchedEffect(notice, snackbars) {
        if (text != null) {
            snackbars.showSnackbar(text)
            currentOnForget()
        }
    }
    SnackbarHost(snackbars, modifier)
}
