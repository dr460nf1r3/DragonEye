package org.dr460nf1r3.dragoneye.feature.settings.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags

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
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag(SetupTags.LOGIN_USER_NAME)
                    .semantics { contentType = ContentType.Username },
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
        autofill?.commit()
        onSubmit(secret.takeSecret())
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        content()
        SecretField(
            state = secret,
            label = label,
            isEnabled = isEnabled,
            onDone = { if (isReady) submit() },
            modifier =
                Modifier
                    .testTag(SetupTags.LOGIN_PASSWORD)
                    .semantics { secretType?.let { contentType = it } },
        )
        Button(
            onClick = submit,
            enabled = isReady,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = ButtonDefaults.MediumContainerHeight)
                    .testTag(SetupTags.LOGIN_SUBMIT),
        ) {
            Text(stringResource(R.string.settings_sign_in), style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}
