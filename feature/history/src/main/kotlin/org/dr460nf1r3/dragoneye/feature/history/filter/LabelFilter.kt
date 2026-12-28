package org.dr460nf1r3.dragoneye.feature.history.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.history.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun LabelFilter(
    filter: HistoryFilter,
    onAdd: (LabelMatcher) -> Unit,
    onRemove: (LabelMatcher) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        MatcherField(onAdd)
        if (filter.matchers.isNotEmpty()) {
            ChipRow {
                filter.matchers.forEach { matcher -> MatcherChip(matcher, onRemove = { onRemove(matcher) }) }
            }
        }
    }
}

@Composable
private fun MatcherField(
    onAdd: (LabelMatcher) -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = rememberTextFieldState()
    var refused by rememberSaveable { mutableStateOf<String?>(null) }
    val isWrong = refused == text.text.toString()
    val add = {
        val matcher = text.text.toString().toLabelMatcher()
        if (matcher == null) {
            refused = text.text.toString()
        } else {
            onAdd(matcher)
            text.clearText()
        }
    }
    OutlinedTextField(
        state = text,
        label = { Text(stringResource(R.string.history_label)) },
        placeholder = { Text(stringResource(R.string.history_label_sample)) },
        supportingText =
            if (isWrong) {
                { Text(stringResource(R.string.history_label_wrong)) }
            } else {
                null
            },
        isError = isWrong,
        trailingIcon = {
            IconButton(onClick = add, enabled = text.text.isNotBlank()) {
                Icon(
                    painter = painterResource(R.drawable.history_add),
                    contentDescription = stringResource(R.string.history_label_add),
                )
            }
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
        onKeyboardAction = { add() },
        shape = CircleShape,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun MatcherChip(
    matcher: LabelMatcher,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(matcher.toString(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = {
            Icon(
                painter = painterResource(Icons.drawable.ui_clear),
                contentDescription = stringResource(R.string.history_label_remove, matcher.toString()),
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        },
        shape = CircleShape,
        modifier = modifier,
    )
}
