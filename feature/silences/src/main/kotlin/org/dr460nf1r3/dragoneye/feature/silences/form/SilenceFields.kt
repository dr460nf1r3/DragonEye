package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.matcher.MatcherFields
import org.dr460nf1r3.dragoneye.core.ui.matcher.Matchers
import org.dr460nf1r3.dragoneye.core.ui.state.RefusedWriteNotice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.ZoneId

@Composable
internal fun SilenceFields(
    state: SilenceFormState.Editing,
    zone: ZoneId,
    actions: SilenceFormActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    val partGap = MaterialTheme.spacing.partGap
    ScreenColumn(insets, modifier, gap = MaterialTheme.spacing.sectionGap) {
        Column(verticalArrangement = Arrangement.spacedBy(partGap)) {
            Section(stringResource(R.string.silences_matchers)) {
                MatcherFields(
                    matchers = Matchers(form.matchers),
                    hasInvalid = SilenceProblem.INVALID_MATCHER in state.problems,
                    onChange = { actions.onChange(form.copy(matchers = it)) },
                    problem =
                        R.string.silences_matches_everything
                            .takeIf { SilenceProblem.MATCHES_EVERYTHING in state.problems },
                )
            }
            MatchedAlertsCard(state.matched, actions)
        }
        TimeFields(state, zone, actions)
        Column(verticalArrangement = Arrangement.spacedBy(partGap)) {
            TextInput(
                text = form.comment,
                label = R.string.silences_comment,
                hint = R.string.silences_comment_hint,
                problem = R.string.silences_no_comment.takeIf { SilenceProblem.NO_COMMENT in state.problems },
                onChange = { actions.onChange(form.copy(comment = it)) },
                lineLimits = TextFieldLineLimits.Default,
            )
            TextInput(
                text = form.creator,
                label = R.string.silences_creator,
                hint = null,
                problem = R.string.silences_no_creator.takeIf { SilenceProblem.NO_CREATOR in state.problems },
                onChange = { actions.onChange(form.copy(creator = it)) },
            )
            state.error?.let { error ->
                RefusedWriteNotice(
                    title = stringResource(R.string.silences_not_saved),
                    error = error,
                    onRetry = null,
                    onSignIn = actions.onSignIn,
                )
            }
            SaveButton(state, actions.onSave)
        }
    }
}

@Composable
private fun TimeFields(
    state: SilenceFormState.Editing,
    zone: ZoneId,
    actions: SilenceFormActions,
) {
    val form = state.form
    if (!state.hasStarted) {
        StartFields(
            start = form.start,
            end = form.end,
            zone = zone,
            isTooEarly = SilenceProblem.STARTS_TOO_EARLY in state.problems,
            onChange = { actions.onChange(form.copy(start = it)) },
        )
    }
    EndFields(
        end = form.end,
        period = form.period,
        zone = zone,
        isTooEarly = SilenceProblem.ENDS_TOO_EARLY in state.problems,
        onChange = { actions.onChange(form.copy(end = it, period = null)) },
        onEndAfter = actions.onEndAfter,
    )
}

@Composable
private fun TextInput(
    text: String,
    @StringRes label: Int,
    @StringRes hint: Int?,
    @StringRes problem: Int?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
) {
    InputField(
        value = text,
        onValueChange = onChange,
        label = stringResource(label),
        modifier = modifier,
        hint = hint?.let { stringResource(it) },
        problem = problem?.let { stringResource(it) },
        lineLimits = lineLimits,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
    )
}

@Composable
private fun SaveButton(
    state: SilenceFormState.Editing,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text =
        when {
            state.isSaving -> R.string.silences_saving
            state.isNew -> R.string.silences_silence
            else -> R.string.silences_save
        }
    MainButton(text = stringResource(text), onClick = onSave, modifier = modifier, isEnabled = !state.isSaving)
}
