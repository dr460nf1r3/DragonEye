package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.login.SecretField
import org.dr460nf1r3.dragoneye.feature.settings.login.clearSecret
import org.dr460nf1r3.dragoneye.feature.settings.login.takeSecret

@Composable
internal fun RestorePasswordForm(
    page: RestorePage.Password,
    onDecrypt: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val password = rememberUnsavedSecret()
    var isMissing by remember { mutableStateOf(false) }
    val submit = {
        isMissing = password.text.isEmpty()
        if (!isMissing) onDecrypt(password.takeSecret())
    }
    val problem =
        when {
            password.text.isNotEmpty() -> null
            isMissing -> R.string.settings_backup_password_missing
            page.isWrong -> R.string.settings_restore_not_decrypted
            else -> null
        }
    ChoiceForm(
        title = stringResource(R.string.settings_restore),
        onClose = onClose,
        modifier = modifier,
        explanation = stringResource(R.string.settings_restore_password),
    ) {
        SecretField(
            state = password,
            label = stringResource(R.string.settings_password),
            isEnabled = !page.isBusy,
            onDone = submit,
            modifier = Modifier.semantics { contentType = ContentType.Password },
            hint = problem?.let { stringResource(it) },
            isError = problem != null,
        )
        BackupButton(R.string.settings_restore_open, submit, isBusy = page.isBusy)
    }
}

@Composable
private fun rememberUnsavedSecret(): TextFieldState {
    val secret = remember { TextFieldState() }
    DisposableEffect(secret) { onDispose(secret::clearSecret) }
    return secret
}
