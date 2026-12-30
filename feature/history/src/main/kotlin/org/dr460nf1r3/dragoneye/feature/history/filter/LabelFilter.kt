package org.dr460nf1r3.dragoneye.feature.history.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.input.InputAction
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.label.RemovableChip
import org.dr460nf1r3.dragoneye.core.ui.label.toPillText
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
                filter.matchers.forEach { matcher ->
                    RemovableChip(
                        text = matcher.toPillText(),
                        description = stringResource(R.string.history_label_remove, matcher.toString()),
                        onRemove = { onRemove(matcher) },
                    )
                }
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
    InputField(
        state = text,
        label = stringResource(R.string.history_label),
        placeholder = stringResource(R.string.history_label_sample),
        problem = if (isWrong) stringResource(R.string.history_label_wrong) else null,
        action =
            InputAction(
                icon = Icons.drawable.ui_add,
                description = stringResource(R.string.history_label_add),
                isEnabled = text.text.isNotBlank(),
                onClick = add,
            ),
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
        onKeyboardAction = { add() },
        modifier = modifier,
    )
}
