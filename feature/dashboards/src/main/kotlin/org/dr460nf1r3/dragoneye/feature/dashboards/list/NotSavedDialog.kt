package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** Says how a star keeps a dashboard. The connection can be back, so the user can still open it. */
@Composable
internal fun NotSavedDialog(
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    QuestionDialog(
        title = stringResource(R.string.dashboards_not_saved),
        text = stringResource(R.string.dashboards_not_saved_hint),
        confirmLabel = stringResource(R.string.dashboards_open_anyway),
        onConfirm = onOpen,
        onDismiss = onDismiss,
        dismissLabel = stringResource(R.string.dashboards_close),
    )
}
