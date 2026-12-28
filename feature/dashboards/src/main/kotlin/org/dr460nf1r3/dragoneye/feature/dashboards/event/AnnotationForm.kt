package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.time.MomentField
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import java.time.ZoneId

private const val MAX_LINES = 6

/** Has the text, the tags and the time until the user saves them. */
@Composable
internal fun AnnotationForm(
    form: EventSheet.Form,
    zone: ZoneId,
    onSignIn: () -> Unit,
    onAction: (AnnotationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The app does not save the sheet itself, so after a restart the saved input can be the one of another annotation.
    val input = key(form.id, form.draft) { rememberAnnotationInput(form.draft) }
    SheetColumn(modifier) {
        Text(
            text =
                stringResource(
                    if (form.id == null) R.string.dashboards_annotation_new else R.string.dashboards_annotation_edit,
                ),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        OutlinedTextField(
            state = input.text,
            label = { Text(stringResource(R.string.dashboards_annotation_text)) },
            isError = input.isTextMissing,
            supportingText = if (input.isTextMissing) problem(R.string.dashboards_annotation_no_text) else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = MAX_LINES),
            modifier = Modifier.fillMaxWidth(),
        )
        TagFields(input.tags, StableList(form.knownTags))
        TimeFields(input, zone)
        form.error?.let { error ->
            val lost = stringResource(R.string.dashboards_annotation_answer_lost)
            ErrorCard(
                error = error,
                onRetry = null,
                onSignIn = onSignIn,
                explanation = if (form.isAnswerLost) lost else error.message().explanation,
            )
        }
        SaveButton(form, onSave = { input.complete()?.let { onAction(AnnotationAction.Save(it)) } })
    }
}

@Composable
private fun TimeFields(
    input: AnnotationInput,
    zone: ZoneId,
) {
    MomentField(
        label = stringResource(R.string.dashboards_annotation_start),
        moment = input.start.atZone(zone),
        onChange = { input.start = it.toInstant() },
    )
    SwitchRow(
        name = stringResource(R.string.dashboards_annotation_has_end),
        hint = stringResource(R.string.dashboards_annotation_has_end_hint),
        isOn = input.end != null,
        onChange = input::setRange,
    )
    input.end?.let { end ->
        MomentField(
            label = stringResource(R.string.dashboards_annotation_end),
            moment = end.atZone(zone),
            onChange = { input.end = it.toInstant() },
        )
    }
    if (input.isWrongOrder) {
        Text(
            text = stringResource(R.string.dashboards_annotation_wrong_order),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private fun problem(
    @StringRes text: Int,
): @Composable () -> Unit = { Text(stringResource(text)) }

@Composable
private fun SaveButton(
    form: EventSheet.Form,
    onSave: () -> Unit,
) {
    Button(
        onClick = onSave,
        enabled = form.isSaveable,
        modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight).fillMaxWidth(),
    ) {
        Text(
            text = stringResource(if (form.isBusy) R.string.dashboards_saving else R.string.dashboards_save),
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
    }
}
