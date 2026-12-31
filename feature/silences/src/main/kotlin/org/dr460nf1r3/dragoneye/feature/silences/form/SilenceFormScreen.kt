package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.silence.ManyAlertsDialog
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.templateEntries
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
    val scroll = rememberBarScroll()
    val template = templateEntries(actions.onSaveTemplate)
    Scaffold(
        modifier = modifier.barScroll(scroll).imePadding(),
        topBar = {
            ScreenTopBar(
                title = stringResource(if (state.isChange) R.string.silences_edit else R.string.silences_new),
                scroll = scroll,
                onBack = actions.onDone.takeIf { hasBackButton },
                actions = BarActions(entries = if (state is SilenceFormState.Editing) template else emptyList()),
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
        ManyAlertsDialog(
            alerts = state.question.alerts,
            refusal = state.question.refusal,
            onConfirm = actions.onConfirm,
            onCancel = actions.onCancel,
        )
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
        explanation = state.times(zone),
        modifier = modifier,
        severity = Severity.OK,
    ) {
        state.error?.let { ErrorCard(error = it, onRetry = null, onSignIn = actions.onSignIn) }
        ChipRow {
            SecondButton(stringResource(R.string.silences_undo), actions.onUndo, isEnabled = state.isUndoPossible)
            FirstButton(stringResource(R.string.silences_done), actions.onDone)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun SilenceFormState.Saved.times(zone: ZoneId): String {
    val time = timeText(zone)
    val end = time.moment(end)
    return start?.let { stringResource(R.string.silences_from_until, time.moment(it), end) }
        ?: stringResource(R.string.silences_until, end)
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
