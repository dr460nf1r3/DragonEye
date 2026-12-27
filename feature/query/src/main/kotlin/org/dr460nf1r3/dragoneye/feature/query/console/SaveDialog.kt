package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.query.R

/** Asks for a name. If a query already has it, the same dialog asks again before it is replaced. */
@Composable
internal fun SaveDialog(
    isKnown: (name: String) -> Boolean,
    onSave: (name: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = rememberTextFieldState()
    var isReplacing by rememberSaveable { mutableStateOf(false) }
    val name = text.text.toString().trim()
    val confirm = { if (isKnown(name) && !isReplacing) isReplacing = true else onSave(name) }
    val title = if (isReplacing) R.string.console_replace else R.string.console_save
    val confirmation = if (isReplacing) R.string.console_replace_confirm else R.string.console_save_confirm
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            if (isReplacing) {
                Text(stringResource(R.string.console_replace_hint, name))
            } else {
                OutlinedTextField(
                    state = text,
                    label = { Text(stringResource(R.string.console_save_name)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    onKeyboardAction = { if (name.isNotEmpty()) confirm() },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = confirm, enabled = name.isNotEmpty()) { Text(stringResource(confirmation)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.console_cancel)) } },
        modifier = modifier,
    )
}
