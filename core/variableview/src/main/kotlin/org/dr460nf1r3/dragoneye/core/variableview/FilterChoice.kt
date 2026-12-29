package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipLabel
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** Asks for the label, the operator and the values of a filter, one after the other. A null [filter] is a new one. */
@Composable
internal fun FilterChoice(
    variable: ResolvedVariable,
    key: VariableKey,
    filter: LabelFilter?,
    lookup: VariableLookup,
    onDone: (LabelFilter?) -> Unit,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var path by rememberPath(filter)
    val go = { next: FilterDraft -> path += next }
    val title = if (filter == null) R.string.variableview_add_filter else R.string.variableview_change_filter
    ChoicePage(
        title = stringResource(title),
        onClose = onClose,
        modifier = modifier,
        explanation = variable.variable.traits.description,
    ) {
        ChosenParts(path.last(), onChange = go)
        PageStack(
            pages = StableList(path),
            onBack = { path = path.dropLast(1) },
            key = { it.step },
            modifier = Modifier.weight(1f, fill = false),
        ) { draft ->
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
                when (draft.step) {
                    FilterDraft.Step.LABEL -> {
                        SuggestionAnswer(key, ask = { lookup.labels(key) }, onSignIn = onSignIn) { labels ->
                            Texts(
                                labels,
                                chosen = StableList(emptyList()),
                                onChoose = { go(draft.withLabel(it)) },
                            )
                        }
                    }

                    FilterDraft.Step.OPERATOR -> {
                        Answer(key, ask = { lookup.operators(key) }, onSignIn = onSignIn) { operators ->
                            Operators(StableList(operators), onChoose = { go(draft.copy(operator = it)) })
                        }
                    }

                    FilterDraft.Step.VALUES -> {
                        val label = draft.label.orEmpty()
                        SuggestionAnswer(
                            subject = key to label,
                            ask = { lookup.values(key, label) },
                            onSignIn = onSignIn,
                        ) { values ->
                            Values(values, draft, onChoose = { onDone(draft.toFilter(it)) })
                        }
                    }
                }
            }
        }
        if (filter != null) RemoveButton(onClick = { onDone(null) })
    }
}

// Back leads to the step before, and not to the one that comes first in a filter, so the path has all of them.
@Composable
private fun rememberPath(filter: LabelFilter?): MutableState<List<FilterDraft>> =
    rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(listOf(filter?.toDraft() ?: FilterDraft())) }

// A tap on a part goes back to its step.
@Composable
private fun ChosenParts(
    draft: FilterDraft,
    onChange: (FilterDraft) -> Unit,
) {
    if (draft.label == null) return
    ChipRow {
        InputChip(
            selected = true,
            onClick = { onChange(draft.copy(label = null)) },
            label = { ChipLabel(draft.label) },
        )
        draft.operator?.let { operator ->
            InputChip(
                selected = true,
                onClick = { onChange(draft.copy(operator = null)) },
                label = { ChipLabel(operator.words()) },
            )
        }
    }
}

@Composable
private fun Texts(
    texts: StableList<String>,
    chosen: StableList<String>,
    onChoose: (String) -> Unit,
) {
    OptionList(
        options = remember(texts) { texts.toOptions() },
        kind = ListKind(isOpenForText = true),
        search = rememberTextFieldState(),
        isChosen = { it?.value in chosen },
        onToggle = { it?.let { option -> onChoose(option.value) } },
    )
}

@Composable
private fun Operators(
    operators: StableList<Operator>,
    onChoose: (Operator) -> Unit,
) {
    val options = operators.map { VariableOption(text = it.words(), value = it.name) }
    OptionList(
        options = StableList(options),
        kind = ListKind(),
        search = rememberTextFieldState(),
        isChosen = { false },
        onToggle = { chosen -> operators.find { it.name == chosen?.value }?.let(onChoose) },
    )
}

@Composable
private fun ColumnScope.Values(
    values: StableList<String>,
    draft: FilterDraft,
    onChoose: (List<String>) -> Unit,
) {
    if (draft.operator?.hasManyValues == true) {
        SeveralOptions(
            options = remember(values) { values.toOptions() },
            kind = ListKind(isMulti = true, isOpenForText = true),
            start = SeveralChosen(draft.values.toOptions()),
            isEmptyAllowed = false,
            onApply = { chosen -> onChoose(chosen.options.map { it.value }) },
        )
    } else {
        Texts(
            texts = StableList((draft.values + values).distinct()),
            chosen = StableList(draft.values),
            onChoose = { onChoose(listOf(it)) },
        )
    }
}

@Composable
private fun RemoveButton(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(Icons.drawable.ui_delete), contentDescription = null)
        Text(stringResource(R.string.variableview_remove_filter))
    }
}
