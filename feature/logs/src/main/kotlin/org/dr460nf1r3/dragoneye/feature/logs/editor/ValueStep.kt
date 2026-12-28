package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.visibleStart
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.feature.logs.R

private val regexOperations = setOf(LabelMatcher.Operation.MATCHES, LabelMatcher.Operation.NOT_MATCHES)

/**
 * The comparison and the value. A value from the list is the whole answer for "is" and "is not". A regular expression
 * can have more than one, so only the button ends it.
 */
@Composable
internal fun ValueStep(
    first: LabelMatcher,
    choices: LabelChoices,
    onRename: () -> Unit,
    onDone: (LabelMatcher) -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val text = rememberTextFieldState(first.value)
    var taken by rememberSaveable { mutableStateOf(first.value) }
    var operation by rememberSaveable { mutableStateOf(first.operation) }
    val isRegex = operation in regexOperations
    val matcher = LabelMatcher(name = first.name, value = text.text.toString(), operation = operation)
    val search = searchIn(matcher.value, taken = taken, isRegex = isRegex)
    val done = { if (matcher.isValid) onDone(matcher) }
    ChoiceList(
        choices = choices,
        search = search,
        emptyHint = R.string.logs_no_values,
        onChoose = { value ->
            if (isRegex) {
                taken = alternativesWith(text = matcher.value, taken = taken, value = value)
                text.setTextAndPlaceCursorAtEnd(taken)
            } else {
                onDone(matcher.copy(value = value))
            }
        },
        modifier = modifier,
    ) {
        Text(
            text = visibleStart(first.name),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        ConnectedChoice(
            options = LabelMatcher.Operation.entries,
            chosen = operation,
            onChoose = { operation = it },
        ) { stringResource(it.meaning) }
        LiteralField(
            text = text,
            label = R.string.logs_value,
            onDone = done,
            problem = R.string.logs_wrong_regex.takeIf { !matcher.isValid },
        )
        ChipRow(Modifier.fillMaxWidth()) {
            Button(onClick = done, enabled = matcher.isValid) { Text(stringResource(R.string.logs_apply)) }
            TextButton(onRename) { Text(stringResource(R.string.logs_other_label)) }
            onRemove?.let { TextButton(it) { Text(stringResource(R.string.logs_remove)) } }
        }
    }
}

@get:StringRes
private val LabelMatcher.Operation.meaning: Int
    get() =
        when (this) {
            LabelMatcher.Operation.EQUALS -> R.string.logs_is
            LabelMatcher.Operation.NOT_EQUALS -> R.string.logs_is_not
            LabelMatcher.Operation.MATCHES -> R.string.logs_matches
            LabelMatcher.Operation.NOT_MATCHES -> R.string.logs_not_matches
        }
