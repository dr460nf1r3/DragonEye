package org.dr460nf1r3.dragoneye.core.ui.dialog

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.button.ButtonLook
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.RankButton
import org.dr460nf1r3.dragoneye.core.ui.input.DialogInputs
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark

/** Asks before the app does something that deletes nothing. A deletion asks with [DeletionDialog]. */
@Composable
public fun QuestionDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = stringResource(R.string.ui_cancel),
) {
    DialogFrame(
        title = title,
        dismissLabel = dismissLabel,
        onDismiss = onDismiss,
        confirmButton = { FirstButton(confirmLabel, onConfirm) },
        modifier = modifier,
    ) { Text(text) }
}

/**
 * A [QuestionDialog] whose [content] is more than a text, for example a field. The [mark] is above the title if the
 * answer can do harm. While [isConfirmEnabled] is false, the user can only dismiss the dialog.
 */
@Composable
public fun QuestionDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    mark: Severity? = null,
    isConfirmEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    DialogFrame(
        title = title,
        dismissLabel = stringResource(R.string.ui_cancel),
        onDismiss = onDismiss,
        confirmButton = { FirstButton(confirmLabel, onConfirm, isEnabled = isConfirmEnabled) },
        modifier = modifier,
        mark = mark,
        content = content,
    )
}

/** Asks before the app deletes something. The button that deletes has the colour of an error. */
@Composable
public fun DeletionDialog(
    title: String,
    text: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = stringResource(R.string.ui_cancel),
) {
    val scheme = MaterialTheme.colorScheme
    val colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError)
    DialogFrame(
        title = title,
        dismissLabel = dismissLabel,
        onDismiss = onDismiss,
        confirmButton = {
            RankButton(
                look = ButtonLook(colors),
                text = stringResource(R.string.ui_delete),
                onClick = onDelete,
                isEnabled = true,
            )
        },
        modifier = modifier,
    ) { Text(text) }
}

@Composable
private fun DialogFrame(
    title: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    mark: Severity? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = { TextButton(onDismiss) { Text(dismissLabel) } },
        icon = mark?.let { { StatusMark(it, contentDescription = null) } },
        title = { Text(title) },
        text = { DialogInputs(content) },
    )
}
