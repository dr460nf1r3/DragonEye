package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.annotation.StringRes
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.button.EdgeTextButton
import org.dr460nf1r3.dragoneye.core.ui.input.InputAction
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.label.PillText
import org.dr460nf1r3.dragoneye.core.ui.label.RemovableChip
import org.dr460nf1r3.dragoneye.core.ui.label.toPillText
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun FilterSheet(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose -> FilterForm(state, onChoose, onClose) }
}

/** What the sheet shows. Each change is visible in the list at once, so there is no button to apply it. */
@Composable
internal fun FilterForm(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val choice = state.choice
    ChoiceForm(
        title = stringResource(R.string.alerts_filter),
        onClose = onClose,
        modifier = modifier,
        gap = MaterialTheme.spacing.sectionGap,
    ) {
        Chips(
            title = R.string.alerts_group_by,
            options = Options(all = (state.labelNames + choice.groupBy).distinct(), chosen = choice.groupBy),
            onToggle = { onChoose(choice.withLabel(it)) },
        )
        Chips(
            title = R.string.alerts_receiver,
            options =
                Options(
                    all = (state.receivers + choice.filter.receivers).distinct(),
                    chosen = choice.filter.receivers,
                ),
            onToggle = { onChoose(choice.withReceiver(it)) },
        )
        Section(stringResource(R.string.alerts_label)) {
            MatcherField(onAdd = { onChoose(choice.withMatcher(it)) })
            MatcherChips(choice, onChoose)
        }
        EdgeTextButton(
            text = stringResource(R.string.alerts_clear_filters),
            onClick = { onChoose(choice.withoutFilters()) },
        )
    }
}

@Composable
private fun Chips(
    @StringRes title: Int,
    options: Options,
    onToggle: (String) -> Unit,
) {
    Section(stringResource(title)) {
        ChipRow {
            options.all.forEach { option ->
                FilterChip(
                    selected = option in options.chosen,
                    onClick = { onToggle(option) },
                    label = { Text(option) },
                    shape = CircleShape,
                )
            }
        }
    }
}

@Immutable
private data class Options(
    val all: List<String>,
    val chosen: Collection<String>,
)

@Composable
private fun MatcherField(onAdd: (LabelMatcher) -> Unit) {
    val text = rememberTextFieldState()
    var isWrong by rememberSaveable { mutableStateOf(false) }
    val add = {
        val matcher = text.text.toString().toLabelMatcher()
        isWrong = matcher == null
        if (matcher != null) {
            onAdd(matcher)
            text.clearText()
        }
    }
    InputField(
        state = text,
        label = stringResource(R.string.alerts_label_filter),
        hint = stringResource(R.string.alerts_label_hint),
        problem = if (isWrong) stringResource(R.string.alerts_label_wrong) else null,
        action =
            InputAction(
                icon = Icons.drawable.ui_add,
                description = stringResource(R.string.alerts_add_filter),
                onClick = add,
            ),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        onKeyboardAction = { add() },
    )
}

/** The filters for labels and receivers that hide alerts. A tap removes one. */
@Composable
internal fun MatcherChips(
    choice: ListChoice,
    onChoose: (ListChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filter = choice.filter
    if (filter.receivers.isEmpty() && filter.matchers.isEmpty()) return
    val receiver = stringResource(R.string.alerts_receiver)
    ChipRow(modifier) {
        filter.receivers.forEach { name ->
            FilterPart(
                text = PillText(value = name, name = "$receiver: "),
                description = "$receiver: $name",
                onRemove = { onChoose(choice.withReceiver(name)) },
            )
        }
        filter.matchers.forEach { matcher ->
            FilterPart(
                text = matcher.toPillText(),
                description = matcher.toString(),
                onRemove = { onChoose(choice.withoutMatcher(matcher)) },
            )
        }
    }
}

@Composable
private fun FilterPart(
    text: PillText,
    description: String,
    onRemove: () -> Unit,
) = RemovableChip(text, stringResource(R.string.alerts_remove_filter, description), onRemove)
