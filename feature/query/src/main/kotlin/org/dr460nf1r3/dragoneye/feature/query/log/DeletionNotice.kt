package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.query.R

/** Offers the undo of the last [deletion]. The message of a newer one replaces it. */
@Composable
internal fun DeletionNotice(
    deletion: Deletion?,
    snackbars: SnackbarHostState,
    actions: QueryLogActions,
) {
    val message = stringResource(R.string.query_log_deleted)
    val undo = stringResource(R.string.query_log_undo)
    val currentActions by rememberUpdatedState(actions)
    LaunchedEffect(deletion, snackbars) {
        if (deletion != null) {
            when (snackbars.showSnackbar(message, undo, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> currentActions.onUndo(deletion)
                SnackbarResult.Dismissed -> currentActions.onForget(deletion)
            }
        }
    }
}
