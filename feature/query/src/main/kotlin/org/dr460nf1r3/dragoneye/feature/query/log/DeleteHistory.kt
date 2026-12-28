package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The button of the top bar, with its question. */
@Composable
internal fun DeleteHistoryButton(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { isAsking = true }, modifier = modifier) {
        Icon(
            painter = painterResource(Icons.drawable.ui_delete),
            contentDescription = stringResource(R.string.query_log_delete_past),
        )
    }
    if (isAsking) {
        DeleteHistoryDialog(
            onConfirm = {
                isAsking = false
                onDelete()
            },
            onCancel = { isAsking = false },
        )
    }
}

@Composable
internal fun DeleteHistoryDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        title = { Text(stringResource(R.string.query_log_delete_past_question)) },
        text = { Text(stringResource(R.string.query_log_delete_past_hint)) },
        confirmButton = { Button(onConfirm) { Text(stringResource(R.string.query_log_delete)) } },
        dismissButton = { TextButton(onCancel) { Text(stringResource(R.string.query_cancel)) } },
    )
}
