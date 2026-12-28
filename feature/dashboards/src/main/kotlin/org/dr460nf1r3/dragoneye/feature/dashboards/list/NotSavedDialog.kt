package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** Says how a star keeps a dashboard. The connection can be back, so the user can still open it. */
@Composable
internal fun NotSavedDialog(
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dashboards_not_saved)) },
        text = { Text(stringResource(R.string.dashboards_not_saved_hint)) },
        confirmButton = { TextButton(onOpen) { Text(stringResource(R.string.dashboards_open_anyway)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.dashboards_close)) } },
    )
}
