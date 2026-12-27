package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.ProblemCard
import java.time.ZoneId

private val READABLE_WIDTH = 640.dp

@Composable
internal fun SilenceFields(
    state: SilenceFormState.Editing,
    zone: ZoneId,
    actions: SilenceFormActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.widthIn(max = READABLE_WIDTH).padding(16.dp),
        ) {
            MatcherFields(state, onChange = { actions.onChange(form.copy(matchers = it)) })
            MatchedAlertsCard(state.matched, actions)
            EndFields(
                end = form.end,
                start = state.start,
                zone = zone,
                isTooEarly = SilenceProblem.ENDS_TOO_EARLY in state.problems,
                onChange = { actions.onChange(form.copy(end = it)) },
                onEndAfter = actions.onEndAfter,
            )
            TextInput(
                text = form.comment,
                label = R.string.silences_comment,
                hint = R.string.silences_comment_hint,
                problem = R.string.silences_no_comment.takeIf { SilenceProblem.NO_COMMENT in state.problems },
                onChange = { actions.onChange(form.copy(comment = it)) },
            )
            TextInput(
                text = form.creator,
                label = R.string.silences_creator,
                hint = null,
                problem = R.string.silences_no_creator.takeIf { SilenceProblem.NO_CREATOR in state.problems },
                onChange = { actions.onChange(form.copy(creator = it)) },
            )
            state.error?.let { ProblemCard(it, actions.onSignIn) }
            SaveButton(state, actions.onSave)
        }
    }
}

@Composable
internal fun SectionHeading(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(text),
        modifier = modifier.semantics { heading() },
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.titleMediumEmphasized,
    )
}

@Composable
internal fun ProblemText(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(text),
        modifier = modifier,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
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
) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        isError = problem != null,
        supportingText = (problem ?: hint)?.let { { Text(stringResource(it)) } },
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
    Button(
        onClick = onSave,
        enabled = !state.isSaving,
        modifier = modifier.heightIn(min = ButtonDefaults.MediumContainerHeight).fillMaxWidth(),
    ) {
        Text(stringResource(text), style = MaterialTheme.typography.titleMediumEmphasized)
    }
}
