package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState

/** Says why a login did not succeed. After a successful one, the header shows the user, so there is no card. */
@Composable
internal fun LoginEndCard(
    login: LoginState,
    method: LoginMethod,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val failure = (login as? LoginState.Ended)?.result as? LoginResult.Failed
    val notice = login.notice(method)
    if (failure != null) {
        ErrorCard(error = failure.error, onRetry = onSignIn, onSignIn = onSignIn, modifier = modifier)
    } else if (notice != null) {
        NoticeCard(severity = notice.severity, title = notice.title, text = notice.text, modifier = modifier)
    }
}

private data class Notice(
    val severity: Severity,
    val title: String,
    val text: String,
)

@Composable
private fun LoginState.notice(method: LoginMethod): Notice? =
    when (this) {
        LoginState.Idle, is LoginState.Running -> {
            null
        }

        is LoginState.NoBrowser -> {
            Notice(
                severity = Severity.CRITICAL,
                title = stringResource(R.string.settings_no_browser),
                text = stringResource(R.string.settings_no_browser_hint),
            )
        }

        is LoginState.Ended -> {
            result.notice(method)
        }
    }

@Composable
private fun LoginResult.notice(method: LoginMethod): Notice? =
    when (this) {
        LoginResult.SignedIn, is LoginResult.Failed -> {
            null
        }

        LoginResult.Cancelled -> {
            Notice(
                severity = Severity.INFO,
                title = stringResource(R.string.settings_cancelled),
                text = stringResource(R.string.settings_cancelled_hint),
            )
        }

        is LoginResult.Denied -> {
            Notice(
                severity = Severity.CRITICAL,
                title = stringResource(R.string.settings_denied),
                text = stringResource(R.string.settings_denied_hint, code),
            )
        }

        LoginResult.WrongCredentials -> {
            method.wrongCredentials()
        }

        LoginResult.StateMismatch -> {
            Notice(
                severity = Severity.WARNING,
                title = stringResource(R.string.settings_mismatch),
                text = stringResource(R.string.settings_mismatch_hint),
            )
        }
    }

@Composable
private fun LoginMethod.wrongCredentials(): Notice =
    if (this is LoginMethod.ServiceAccount) {
        Notice(
            severity = Severity.CRITICAL,
            title = stringResource(R.string.settings_wrong_token),
            text = stringResource(R.string.settings_wrong_token_hint),
        )
    } else {
        Notice(
            severity = Severity.CRITICAL,
            title = stringResource(R.string.settings_wrong_password),
            text = stringResource(R.string.settings_wrong_password_hint),
        )
    }

@Composable
internal fun ErrorCard(
    error: StackError,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = error.message()
    NoticeCard(severity = error.severity, title = message.title, text = message.explanation, modifier = modifier) {
        ErrorAction(error = error, onRetry = onRetry, onSignIn = onSignIn)
    }
}

@Composable
internal fun NoticeCard(
    severity: Severity,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
            StatusMark(severity, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(text = text, style = MaterialTheme.typography.bodyMedium)
                content()
            }
        }
    }
}
