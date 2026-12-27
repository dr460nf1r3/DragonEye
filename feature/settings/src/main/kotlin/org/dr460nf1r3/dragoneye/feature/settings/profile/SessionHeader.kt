package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.login.Credentials
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginStep
import org.dr460nf1r3.dragoneye.feature.settings.login.PasswordForm
import org.dr460nf1r3.dragoneye.feature.settings.login.TokenForm

private val MARK = 96.dp

/** The hero element of the screen: whether the app has access to the stack. The mark changes its shape on a login. */
@Composable
internal fun SessionHeader(
    state: ProfileState.Content,
    login: LoginState,
    onSignIn: () -> Unit,
    onSubmit: (Credentials) -> Unit,
    modifier: Modifier = Modifier,
) {
    val running = login as? LoginState.Running
    val method = state.profile.login
    val isSignedOut = state.session is SessionState.SignedOut
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        StatusMark(state.session.severity, contentDescription = null, size = MARK)
        Text(
            text = state.profile.name,
            style = MaterialTheme.typography.headlineMediumEmphasized,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = if (running == null) state.session.description() else running.step.description(),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        when {
            running != null && running.step != LoginStep.BROWSER -> LinearWavyProgressIndicator()
            running != null -> SignInButton(R.string.settings_browser_again, onSignIn)
            isSignedOut && method is LoginMethod.Oidc -> SignInButton(R.string.settings_sign_in, onSignIn)
        }
        if (isSignedOut) CredentialForm(method, isEnabled = running == null, onSubmit = onSubmit)
    }
}

@Composable
private fun CredentialForm(
    method: LoginMethod,
    isEnabled: Boolean,
    onSubmit: (Credentials) -> Unit,
) {
    when (method) {
        is LoginMethod.Oidc -> Unit
        LoginMethod.Password -> PasswordForm(isEnabled, onSubmit)
        LoginMethod.ServiceAccount -> TokenForm(isEnabled, onSubmit)
    }
}

@Composable
private fun SignInButton(
    label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = ButtonDefaults.MediumContainerHeight)) {
        Text(text = stringResource(label), style = MaterialTheme.typography.labelLargeEmphasized)
    }
}

@Composable
@ReadOnlyComposable
private fun LoginStep.description(): String =
    when (this) {
        LoginStep.DISCOVERY -> stringResource(R.string.settings_login_discovery)
        LoginStep.BROWSER -> stringResource(R.string.settings_login_browser)
        LoginStep.COMPLETION -> stringResource(R.string.settings_login_completion)
        LoginStep.CREDENTIALS -> stringResource(R.string.settings_login_credentials)
    }
