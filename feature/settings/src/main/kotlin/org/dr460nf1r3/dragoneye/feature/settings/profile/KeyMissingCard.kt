package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.settings.R

/**
 * The way out when Android lost the key of the encrypted data. A restart can bring the key back, so it comes first.
 * Shows nothing if the key is not [isMissing].
 */
@Composable
internal fun KeyMissingCard(
    isMissing: Boolean,
    onReplace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isMissing) return
    var isAsking by rememberSaveable { mutableStateOf(false) }
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(R.string.settings_key_title),
        explanation = stringResource(R.string.settings_key_text),
        modifier = modifier,
    ) {
        SecondButton(stringResource(R.string.settings_key_delete), onClick = { isAsking = true })
    }
    if (isAsking) {
        ReplaceKeyDialog(
            onConfirm = {
                isAsking = false
                onReplace()
            },
            onDismiss = { isAsking = false },
        )
    }
}

@Composable
internal fun ReplaceKeyDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DeletionDialog(
        title = stringResource(R.string.settings_key_delete_title),
        text = stringResource(R.string.settings_key_delete_text),
        onDelete = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
        dismissLabel = stringResource(R.string.settings_keep),
    )
}
