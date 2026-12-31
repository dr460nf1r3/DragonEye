package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.button.mainButtonSize
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingPart
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.failure.FailureCard

/** The last failure is directly above the button, because the user is there after the check. */
@Composable
internal fun CheckArea(
    state: ConnectState.Editing,
    actions: ConnectActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        when (val failure = state.failure) {
            is ConnectFailure.OfServer -> {
                FailureCard(failure.failure)
            }

            is ConnectFailure.OfPhone -> {
                ErrorCard(error = failure.error, onRetry = actions.onCheck, onSignIn = {})
            }

            null -> {}
        }
        if (state.step == ConnectStep.Checking) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.mainButtonSize()) { LoadingPart() }
        } else {
            MainButton(
                text = stringResource(if (state.isNew) R.string.assistant_check else R.string.assistant_check_edit),
                onClick = actions.onCheck,
            )
        }
        Text(
            text = stringResource(R.string.assistant_check_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
