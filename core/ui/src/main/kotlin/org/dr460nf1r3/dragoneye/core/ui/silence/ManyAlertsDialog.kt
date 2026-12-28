package org.dr460nf1r3.dragoneye.core.ui.silence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * Asks before a silence hides this number of [alerts]. The alerts and the silences show the same question. The [refusal]
 * says why the last confirmation did not count.
 */
@Composable
public fun ManyAlertsDialog(
    alerts: Int,
    refusal: UnlockResult.Refused?,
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
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
                refusal?.let { Refusal(it) }
                Text(stringResource(R.string.ui_many_alerts_hint))
            }
        },
    )
}

@Composable
private fun Refusal(refusal: UnlockResult.Refused) {
    Text(
        text = refusal.explanation(),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
@ReadOnlyComposable
private fun UnlockResult.Refused.explanation(): String =
    when (this) {
        UnlockResult.Dismissed -> stringResource(R.string.ui_unlock_dismissed)
        UnlockResult.NoScreenLock -> stringResource(R.string.ui_unlock_no_screen_lock)
        UnlockResult.NoPrompt -> stringResource(R.string.ui_unlock_no_prompt)
        is UnlockResult.Failed -> stringResource(R.string.ui_unlock_failed, message)
    }
