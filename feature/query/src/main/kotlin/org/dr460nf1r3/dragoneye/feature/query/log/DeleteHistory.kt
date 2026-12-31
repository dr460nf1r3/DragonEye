package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
import org.dr460nf1r3.dragoneye.core.ui.layout.BarAction
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The action of the top bar, before the [DeleteHistoryDialog]. */
@Composable
@ReadOnlyComposable
internal fun deleteHistoryAction(onAsk: () -> Unit) =
    BarAction.Button(stringResource(R.string.query_log_delete_past), Icons.drawable.ui_delete, onAsk)

@Composable
internal fun DeleteHistoryDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DeletionDialog(
        title = stringResource(R.string.query_log_delete_past_question),
        text = stringResource(R.string.query_log_delete_past_hint),
        onDelete = onConfirm,
        onDismiss = onCancel,
        modifier = modifier,
    )
}
