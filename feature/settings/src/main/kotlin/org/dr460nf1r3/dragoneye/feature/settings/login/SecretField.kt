package org.dr460nf1r3.dragoneye.feature.settings.login

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.settings.R

/** A field for a password or a token. The user can show the text that they typed. */
@Composable
internal fun SecretField(
    state: TextFieldState,
    label: String,
    isEnabled: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    isError: Boolean = false,
) {
    var isVisible by remember { mutableStateOf(false) }
    OutlinedSecureTextField(
        state = state,
        enabled = isEnabled,
        label = { Text(label) },
        supportingText = hint?.let { { Text(it) } },
        isError = isError,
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

/** Gives the text and removes it from the field and from its history, so it is only used once. */
internal fun TextFieldState.takeSecret(): String {
    val secret = text.toString()
    clearSecret()
    return secret
}

/** Also removes the text from the history of the field. */
internal fun TextFieldState.clearSecret() {
    clearText()
    undoState.clearHistory()
}
