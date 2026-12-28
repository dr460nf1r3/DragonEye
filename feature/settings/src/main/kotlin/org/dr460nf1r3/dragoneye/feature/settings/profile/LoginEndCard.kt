package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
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
        NoticeCard(severity = notice.severity, title = notice.title, explanation = notice.text, modifier = modifier)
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
