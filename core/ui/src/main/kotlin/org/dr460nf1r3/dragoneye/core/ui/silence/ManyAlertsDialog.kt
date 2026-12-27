package org.dr460nf1r3.dragoneye.core.ui.silence

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark

/** Asks before a silence hides this number of [alerts]. The alerts and the silences show the same question. */
@Composable
public fun ManyAlertsDialog(
    alerts: Int,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        confirmButton = {
            Button(onConfirm) { Text(stringResource(R.string.ui_silence)) }
        },
        modifier = modifier,
        dismissButton = {
            TextButton(onCancel) { Text(stringResource(R.string.ui_cancel)) }
        },
        icon = { StatusMark(Severity.WARNING, contentDescription = null) },
        title = { Text(pluralStringResource(id = R.plurals.ui_many_alerts, count = alerts, alerts)) },
        text = { Text(stringResource(R.string.ui_many_alerts_hint)) },
    )
}
