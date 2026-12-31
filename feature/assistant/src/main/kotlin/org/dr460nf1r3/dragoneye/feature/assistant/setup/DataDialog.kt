package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** Names the [server] and the data that it gets. Nothing of the stack goes there before the user agrees. */
@Composable
internal fun DataDialog(
    server: String,
    isNew: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    QuestionDialog(
        title = stringResource(R.string.assistant_send_to, server),
        confirmLabel = stringResource(if (isNew) R.string.assistant_turn_on else R.string.assistant_save),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
        mark = Severity.WARNING,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
            Text(stringResource(R.string.assistant_send_what))
            Text(stringResource(R.string.assistant_send_secrets))
        }
    }
}

@PreviewLightDark
@Composable
private fun DataDialogPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        DataDialog(server = "models.example.org", isNew = true, onConfirm = {}, onDismiss = {})
    }
}
