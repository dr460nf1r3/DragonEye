package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.feature.query.R

/**
 * Offers the undo of the last [deletion], or says why nothing was deleted.
 * The newer message replaces the older one.
 */
@Composable
internal fun DeletionNotice(
    deletion: Deletion?,
    refusal: Refusal?,
    snackbars: SnackbarHostState,
    actions: QueryLogActions,
) {
    val deleted =
        deletion?.problem?.let { stringResource(R.string.query_log_not_undone, it.message().explanation) }
            ?: stringResource(R.string.query_log_deleted)
    val refused = refusal?.let { stringResource(R.string.query_log_not_deleted, it.error.message().explanation) }
    val undo = stringResource(R.string.query_log_undo)
    val currentActions by rememberUpdatedState(actions)
    LaunchedEffect(deletion, refusal, snackbars) {
        if (refused != null) {
            snackbars.showSnackbar(refused, duration = SnackbarDuration.Long)
            currentActions.onForgetRefusal()
        } else if (deletion != null) {
            when (snackbars.showSnackbar(message = deleted, actionLabel = undo, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> currentActions.onUndo(deletion)
                SnackbarResult.Dismissed -> currentActions.onForget(deletion)
            }
        }
    }
}
