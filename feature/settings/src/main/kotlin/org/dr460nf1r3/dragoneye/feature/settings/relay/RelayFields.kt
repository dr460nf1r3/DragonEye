package org.dr460nf1r3.dragoneye.feature.settings.relay

import androidx.annotation.StringRes
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.form.ADDRESS
import org.dr460nf1r3.dragoneye.feature.settings.form.FormField
import org.dr460nf1r3.dragoneye.feature.settings.form.FormTextField
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.login.SecretField

/** The field for the [token] only appears with an address, because a token without a relay has no use. */
@Composable
internal fun RelayFields(
    state: ProfileFormState.Editing,
    token: TextFieldState,
    onChangeUrl: (String) -> Unit,
    onSave: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Section(stringResource(R.string.settings_relay), modifier, itemGap = MaterialTheme.spacing.partGap) {
        FormTextField(
            value = state.form.relayUrl,
            onValueChange = onChangeUrl,
            label = R.string.settings_relay_url,
            hint = R.string.settings_relay_url_hint,
            problem = state.problems[FormField.RELAY_URL],
            keyboard = ADDRESS,
        )
        if (state.form.relayUrl.isNotBlank()) {
            val problem = state.relayProblem?.tokenMessage
            SecretField(
                state = token,
                label = stringResource(R.string.settings_relay_token),
                isEnabled = true,
                onDone = onSave,
                hint = problem?.let { stringResource(it) } ?: state.tokenHint(),
                isError = problem != null,
            )
        }
        state.relayProblem?.let { RelayCard(problem = it, onRetry = onSave, onSkip = onSkip) }
    }
}

@Composable
@ReadOnlyComposable
private fun ProfileFormState.Editing.tokenHint(): String {
    val account = relayAccount
    return when {
        !isRelayTokenSaved -> stringResource(R.string.settings_relay_token_hint)
        account == null -> stringResource(R.string.settings_relay_token_saved)
        account.isShared -> stringResource(R.string.settings_relay_token_shared)
        else -> stringResource(R.string.settings_relay_token_of, account.name)
    }
}

@get:StringRes
private val RelayProblem.tokenMessage: Int?
    get() =
        when (this) {
            RelayProblem.MissingToken -> R.string.settings_relay_token_missing
            RelayProblem.RefusedToken -> R.string.settings_relay_token_refused
            RelayProblem.NotAToken -> R.string.settings_relay_token_wrong
            is RelayProblem.Failed -> null
        }

// The card is at the end of a long form, so the form scrolls to it.
@Composable
private fun RelayCard(
    problem: RelayProblem,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val position = remember { BringIntoViewRequester() }
    LaunchedEffect(problem) { position.bringIntoView() }
    val error = (problem as? RelayProblem.Failed)?.error
    val message = error?.message()
    NoticeCard(
        severity = Severity.WARNING,
        title = message?.title ?: stringResource(R.string.settings_relay_not_ready),
        explanation =
            message?.let { stringResource(R.string.settings_relay_failed_hint, it.explanation) }
                ?: stringResource(R.string.settings_relay_not_ready_hint),
        modifier = modifier.bringIntoViewRequester(position),
    ) {
        ChipRow {
            error?.let { ErrorAction(error = it, onRetry = onRetry, onSignIn = onRetry) }
            OutlinedButton(onClick = onSkip) { Text(stringResource(R.string.settings_relay_skip)) }
        }
    }
}
