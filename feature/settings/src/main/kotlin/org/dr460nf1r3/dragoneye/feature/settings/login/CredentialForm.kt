package org.dr460nf1r3.dragoneye.feature.settings.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.feature.settings.R

private val USER_NAME =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next)

@Composable
internal fun PasswordForm(
    isEnabled: Boolean,
    onSubmit: (Credentials) -> Unit,
    modifier: Modifier = Modifier,
) {
    val userName = rememberTextFieldState()
    SecretForm(
        label = stringResource(R.string.settings_password),
        isEnabled = isEnabled,
        isComplete = userName.text.isNotBlank(),
        onSubmit = { password ->
            onSubmit(Credentials.UserPassword(userName = userName.text.trim().toString(), password = password))
        },
        modifier = modifier,
        secretType = ContentType.Password,
    ) {
        OutlinedTextField(
            state = userName,
            enabled = isEnabled,
            label = { Text(stringResource(R.string.settings_user_name)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = USER_NAME,
            modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.Username },
        )
    }
}

@Composable
internal fun TokenForm(
    isEnabled: Boolean,
    onSubmit: (Credentials) -> Unit,
    modifier: Modifier = Modifier,
) {
    SecretForm(
        label = stringResource(R.string.settings_token),
        isEnabled = isEnabled,
        isComplete = true,
        onSubmit = { onSubmit(Credentials.ServiceAccountToken(it.trim())) },
        modifier = modifier,
    )
}

// The content is above the field of the secret. The secret is not saveable, so Android never writes it to the saved
// state. It is lost when Android creates the activity again.
@Composable
private fun SecretForm(
    label: String,
    isEnabled: Boolean,
    isComplete: Boolean,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    secretType: ContentType? = null,
    content: @Composable () -> Unit = {},
) {
    val secret = remember { TextFieldState() }
    val autofill = LocalAutofillManager.current
    val isReady = isEnabled && isComplete && secret.text.isNotBlank()
    val submit = {
        val text = secret.text.toString()
        autofill?.commit()
        secret.clearText()
        secret.undoState.clearHistory()
        onSubmit(text)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        content()
        SecretField(
            state = secret,
            label = label,
            isEnabled = isEnabled,
            onDone = { if (isReady) submit() },
            modifier = Modifier.semantics { secretType?.let { contentType = it } },
        )
        Button(
            onClick = submit,
            enabled = isReady,
            modifier = Modifier.fillMaxWidth().heightIn(min = ButtonDefaults.MediumContainerHeight),
        ) {
            Text(stringResource(R.string.settings_sign_in), style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}

@Composable
private fun SecretField(
    state: TextFieldState,
    label: String,
    isEnabled: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isVisible by remember { mutableStateOf(false) }
    OutlinedSecureTextField(
        state = state,
        enabled = isEnabled,
        label = { Text(label) },
        textObfuscationMode = if (isVisible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        onKeyboardAction = { onDone() },
        trailingIcon = {
            IconButton(onClick = { isVisible = !isVisible }) {
                Icon(
                    painterResource(if (isVisible) R.drawable.settings_hide else R.drawable.settings_show),
                    stringResource(if (isVisible) R.string.settings_hide else R.string.settings_show),
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}
