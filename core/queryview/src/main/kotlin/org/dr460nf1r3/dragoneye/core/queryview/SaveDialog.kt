package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.core.ui.input.InputField

/** Asks for a name. If a query already has it, the same dialog asks again before it is replaced. */
@Composable
internal fun SaveDialog(
    firstName: String,
    isKnown: (name: String) -> Boolean,
    onSave: (name: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = rememberTextFieldState(firstName)
    var isReplacing by rememberSaveable { mutableStateOf(false) }
    val name = text.text.toString().trim()
    val confirm = { if (isKnown(name) && !isReplacing) isReplacing = true else onSave(name) }
    val title = if (isReplacing) R.string.queryview_replace else R.string.queryview_save
    val confirmation = if (isReplacing) R.string.queryview_replace_confirm else R.string.queryview_save_confirm
    QuestionDialog(
        title = stringResource(title),
        confirmLabel = stringResource(confirmation),
        onConfirm = confirm,
        onDismiss = onDismiss,
        modifier = modifier,
        isConfirmEnabled = name.isNotEmpty(),
    ) {
        if (isReplacing) {
            Text(stringResource(R.string.queryview_replace_hint, name))
        } else {
            InputField(
                state = text,
                label = stringResource(R.string.queryview_save_name),
                onKeyboardAction = { if (name.isNotEmpty()) confirm() },
            )
        }
    }
}
