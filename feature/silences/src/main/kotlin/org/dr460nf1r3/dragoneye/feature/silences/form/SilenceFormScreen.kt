package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.silence.ManyAlertsDialog
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.ProblemCard
import org.dr460nf1r3.dragoneye.feature.silences.component.rememberMomentFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** There is no back button when the list of the silences is next to this screen. */
@Composable
internal fun SilenceFormScreen(
    state: SilenceFormState,
    zone: ZoneId,
    actions: SilenceFormActions,
    hasBackButton: Boolean,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(if (state.isChange) R.string.silences_edit else R.string.silences_new)) },
                navigationIcon = { if (hasBackButton) BackButton(actions.onDone) },
            )
        },
    ) { insets ->
        val inside = Modifier.padding(insets)
        when (state) {
            SilenceFormState.Loading, SilenceFormState.Undone -> {
                LoadingState(inside)
            }

            SilenceFormState.Gone -> {
                Gone(inside)
            }

            is SilenceFormState.Failed -> {
                ErrorState(
                    error = state.error,
                    onRetry = actions.onRetry,
                    onSignIn = actions.onSignIn,
                    modifier = inside,
                )
            }

            is SilenceFormState.Editing -> {
                SilenceFields(state = state, zone = zone, actions = actions, insets = insets)
            }

            is SilenceFormState.Saved -> {
                SavedSilence(state = state, zone = zone, actions = actions, modifier = inside)
            }
        }
    }
    if (state is SilenceFormState.Editing && state.question != null) {
        ManyAlertsDialog(state.question, onConfirm = actions.onConfirm, onCancel = actions.onCancel)
    }
}

private val SilenceFormState.isChange: Boolean
    get() {
        val isEdited = this is SilenceFormState.Editing && !isNew
        val isSavedChange = this is SilenceFormState.Saved && change.before != null
        return isEdited || isSavedChange
    }

@Composable
private fun Gone(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(R.string.silences_gone),
        explanation = stringResource(R.string.silences_gone_hint),
        modifier = modifier,
    )
}

@Composable
private fun SavedSilence(
    state: SilenceFormState.Saved,
    zone: ZoneId,
    actions: SilenceFormActions,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.silences_saved),
        explanation = stringResource(R.string.silences_until, rememberMomentFormat(zone).format(state.end)),
        modifier = modifier,
        severity = Severity.OK,
    ) {
        state.error?.let { ProblemCard(it, actions.onSignIn) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(actions.onUndo, enabled = !state.isUndoing) { Text(stringResource(R.string.silences_undo)) }
            Button(actions.onDone) { Text(stringResource(R.string.silences_done)) }
        }
    }
}

@PreviewLightDark
@Composable
private fun SilenceFormScreenPreview() {
    val form =
        SilenceForm(
            matchers = listOf(LabelMatcher(name = "alertname", value = "DiskFull")),
            end = Instant.EPOCH,
            creator = "Dragon",
            comment = "",
        )
    DragonEyeTheme(isMotionRemoved = false) {
        SilenceFormScreen(
            state = SilenceFormState.Editing(form, isNew = true),
            zone = ZoneOffset.UTC,
            actions = SilenceFormActions(),
            hasBackButton = true,
        )
    }
}
