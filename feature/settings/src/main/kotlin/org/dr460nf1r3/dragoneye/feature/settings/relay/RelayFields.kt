package org.dr460nf1r3.dragoneye.feature.settings.relay

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.NoticeButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.form.ADDRESS
import org.dr460nf1r3.dragoneye.feature.settings.form.FormField
import org.dr460nf1r3.dragoneye.feature.settings.form.FormTextField
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.login.SecretField

/**
 * The field for the [token] only appears with an address, because a token without a relay has no use. The button of
 * the form is below this section, so the form scrolls back to it when the relay has a problem.
 */
@Composable
internal fun RelayFields(
    state: ProfileFormState.Editing,
    token: TextFieldState,
    onChangeUrl: (String) -> Unit,
    onSave: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val position = remember { BringIntoViewRequester() }
    val problem = state.relay as? RelayProblem
    val field = state.relay.tokenField(token)
    LaunchedEffect(problem) { if (problem != null) position.bringIntoView() }
    Section(
        title = stringResource(R.string.settings_relay),
        modifier = modifier.bringIntoViewRequester(position),
        itemGap = MaterialTheme.spacing.partGap,
    ) {
        FormTextField(
            value = state.form.relayUrl,
            onValueChange = onChangeUrl,
            label = R.string.settings_relay_url,
            hint = R.string.settings_relay_url_hint,
            problem = state.problems[FormField.RELAY_URL],
            keyboard = ADDRESS,
        )
        if (state.form.relayUrl.isNotBlank()) {
            val hint = state.relay.hint(field)
            SecretField(
                state = token,
                label = stringResource(R.string.settings_relay_token),
                isEnabled = true,
                onDone = onSave,
                hint = hint,
                problem = hint.takeIf { state.relay.isTokenWrong },
            )
        }
        problem?.let {
            RelayCard(problem = it, onRetry = onSave.takeIf { field != TokenField.ENTER_AGAIN }, onSkip = onSkip)
        }
    }
}

private val RelayState.isTokenWrong: Boolean
    get() = this is RelayProblem.NotSaved || this is RelayProblem.MissingToken || this is RelayProblem.RefusedToken

@Composable
@ReadOnlyComposable
private fun RelayState.hint(field: TokenField): String =
    if (field == TokenField.ENTER_AGAIN) {
        stringResource(R.string.settings_relay_token_again)
    } else {
        when (this) {
            is RelayState.Kept -> savedHint()
            is RelayProblem.Failed -> stringResource(R.string.settings_relay_token_saved)
            RelayState.NoToken, is RelayProblem.TokenNotDeleted -> stringResource(R.string.settings_relay_token_hint)
            RelayProblem.MissingToken -> stringResource(R.string.settings_relay_token_missing)
            RelayProblem.RefusedToken -> stringResource(R.string.settings_relay_token_refused)
            RelayProblem.NotAToken -> stringResource(R.string.settings_relay_token_wrong)
            is RelayProblem.TokenNotSaved -> stringResource(R.string.settings_relay_token_not_saved)
        }
    }

@Composable
@ReadOnlyComposable
private fun RelayState.Kept.savedHint(): String =
    when {
        account == null -> stringResource(R.string.settings_relay_token_saved)
        account.isShared -> stringResource(R.string.settings_relay_token_shared)
        else -> stringResource(R.string.settings_relay_token_of, account.name)
    }

@Composable
private fun RelayCard(
    problem: RelayProblem,
    onRetry: (() -> Unit)?,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (error, hint) =
        when (problem) {
            is RelayProblem.Failed -> {
                problem.error to R.string.settings_relay_failed_hint
            }

            is RelayProblem.TokenNotDeleted -> {
                problem.error to R.string.settings_relay_failed_hint
            }

            is RelayProblem.TokenNotSaved -> {
                problem.error to R.string.settings_relay_token_failed_hint
            }

            RelayProblem.MissingToken, RelayProblem.RefusedToken, RelayProblem.NotAToken -> {
                null to R.string.settings_relay_not_ready_hint
            }
        }
    val message = error?.message()
    NoticeCard(
        severity = Severity.WARNING,
        title = message?.title ?: stringResource(R.string.settings_relay_not_ready),
        explanation =
            message?.let { stringResource(hint, it.explanation) } ?: stringResource(hint),
        modifier = modifier,
    ) {
        ChipRow {
            if (error != null && onRetry != null) ErrorAction(error = error, onRetry = onRetry, onSignIn = onRetry)
            NoticeButton(stringResource(R.string.settings_relay_skip), onSkip)
        }
    }
}
