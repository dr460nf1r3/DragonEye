package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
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
    onClose: () -> Unit,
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
        title = visibleName(first.name),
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
        onClose = onClose,
        modifier = modifier,
    ) {
        ConnectedChoice(
            options = LabelMatcher.Operation.entries,
            chosen = operation,
            onChoose = { operation = it },
            isFilled = true,
        ) { stringResource(it.meaning) }
        LiteralField(
            text = text,
            label = R.string.logs_value,
            onDone = done,
            problem = R.string.logs_wrong_regex.takeIf { !matcher.isValid },
        )
        ChipRow(Modifier.fillMaxWidth()) {
            FirstButton(stringResource(R.string.logs_apply), done, isEnabled = matcher.isValid)
            SecondButton(stringResource(R.string.logs_other_label), onRename)
            onRemove?.let { OtherButton(stringResource(R.string.logs_remove), it) }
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
