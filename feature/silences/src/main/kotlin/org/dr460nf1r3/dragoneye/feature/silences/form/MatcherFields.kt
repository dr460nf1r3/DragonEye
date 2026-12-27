package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.EdgeTextButton
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val LITERAL =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        imeAction = ImeAction.Next,
    )

@Composable
internal fun MatcherFields(
    state: SilenceFormState.Editing,
    onChange: (List<LabelMatcher>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val matchers = state.form.matchers
    val hasInvalid = SilenceProblem.INVALID_MATCHER in state.problems
    Section(stringResource(R.string.silences_matchers), modifier) {
        matchers.forEachIndexed { index, matcher ->
            MatcherCard(
                matcher = matcher,
                hasProblem = hasInvalid && !matcher.isValid,
                onChange = { changed -> onChange(matchers.mapIndexed { i, old -> if (i == index) changed else old }) },
                onRemove = { onChange(matchers.filterIndexed { i, _ -> i != index }) },
            )
        }
        if (SilenceProblem.MATCHES_EVERYTHING in state.problems) ProblemText(R.string.silences_matches_everything)
        EdgeTextButton(onClick = { onChange(matchers + LabelMatcher(name = "", value = "")) }) {
            Icon(painterResource(Icons.drawable.ui_add), contentDescription = null)
            Text(stringResource(R.string.silences_add_matcher), Modifier.padding(start = MaterialTheme.spacing.iconGap))
        }
    }
}

@Composable
private fun MatcherCard(
    matcher: LabelMatcher,
    hasProblem: Boolean,
    onChange: (LabelMatcher) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasName = matcher.name.isNotBlank()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn {
            NameRow(
                name = matcher.name,
                problem = R.string.silences_no_label.takeIf { hasProblem && !hasName },
                onChange = { onChange(matcher.copy(name = it)) },
                onRemove = onRemove,
            )
            OperationMenu(matcher.operation, onChoose = { onChange(matcher.copy(operation = it)) })
            LiteralField(
                text = matcher.value,
                label = R.string.silences_value,
                isWrong = hasProblem && hasName,
                onChange = { onChange(matcher.copy(value = it)) },
                modifier = Modifier.fillMaxWidth(),
                problem = R.string.silences_wrong_regex.takeIf { hasProblem && hasName },
            )
        }
    }
}

// In the field, the problem would move the button away from the field, so it is below the row.
@Composable
private fun NameRow(
    name: String,
    @StringRes problem: Int?,
    onChange: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val message = problem?.let { stringResource(it) }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.lineGap), modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiteralField(
                text = name,
                label = R.string.silences_label,
                isWrong = problem != null,
                onChange = onChange,
                modifier = Modifier.weight(1f).semantics { message?.let(::error) },
            )
            IconButton(onRemove, Modifier.iconAtEnd()) {
                Icon(
                    painter = painterResource(Icons.drawable.ui_delete),
                    contentDescription = stringResource(R.string.silences_remove_matcher, name).trim(),
                )
            }
        }
        problem?.let { ProblemText(it, Modifier.padding(start = spacing.cardPadding)) }
    }
}

@Composable
private fun LiteralField(
    text: String,
    @StringRes label: Int,
    isWrong: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes problem: Int? = null,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = modifier,
        singleLine = true,
        isError = isWrong,
        keyboardOptions = LITERAL,
        label = { Text(stringResource(label)) },
        supportingText = problem?.let { { Text(stringResource(it)) } },
    )
}

@Composable
private fun OperationMenu(
    operation: LabelMatcher.Operation,
    onChoose: (LabelMatcher.Operation) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.silences_operator, stringResource(operation.meaning))
    Box(modifier) {
        FilledTonalButton(
            onClick = { isOpen = true },
            modifier = Modifier.semantics { contentDescription = description },
        ) {
            Text(
                text = stringResource(R.string.silences_operation, operation.symbol, stringResource(operation.meaning)),
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(painterResource(Icons.drawable.ui_expand), contentDescription = null)
        }
        DropdownMenu(isOpen, onDismissRequest = { isOpen = false }) {
            LabelMatcher.Operation.entries.forEach { choice ->
                val text = stringResource(R.string.silences_operation, choice.symbol, stringResource(choice.meaning))
                DropdownMenuItem(
                    onClick = {
                        onChoose(choice)
                        isOpen = false
                    },
                    text = { Text(text) },
                )
            }
        }
    }
}

@get:StringRes
private val LabelMatcher.Operation.meaning: Int
    get() =
        when (this) {
            LabelMatcher.Operation.EQUALS -> R.string.silences_equals
            LabelMatcher.Operation.NOT_EQUALS -> R.string.silences_not_equals
            LabelMatcher.Operation.MATCHES -> R.string.silences_matches
            LabelMatcher.Operation.NOT_MATCHES -> R.string.silences_not_matches
        }
