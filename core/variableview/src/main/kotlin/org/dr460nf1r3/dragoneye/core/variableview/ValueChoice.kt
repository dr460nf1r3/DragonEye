package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.isSearchedByServer
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionText
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val TYPING_REST_MILLIS = 300L

/**
 * A tap is the choice, unless the variable has several values. These are only a choice with the button at the end. The
 * data source finds the options for the text in the search field with [onSearch]. The [onReset] is null if there is
 * nothing to reset.
 */
@Composable
internal fun ValueChoice(
    variable: ResolvedVariable,
    onChoose: (VariableValue) -> Unit,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    onSearch: suspend (String) -> Outcome<List<VariableOption>>,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    val kind = variable.variable
    ChoicePage(
        title = kind.title,
        onClose = onClose,
        modifier = modifier,
        explanation = kind.traits.description,
        action = { onReset?.let { ResetAction(it) } },
    ) {
        variable.problem?.let { VariableProblemCard(it, onRetry, onSignIn) }
        if (kind is Variable.Textbox) TypedValue(variable, onChoose) else ListedValue(variable, onChoose, onSearch)
    }
}

@Composable
private fun TypedValue(
    variable: ResolvedVariable,
    onChoose: (VariableValue) -> Unit,
) {
    val text = rememberTextFieldState(variable.chosen.selectionText())
    val apply = {
        val typed = text.text.toString()
        onChoose(VariableValue.Chosen(listOf(VariableOption(text = typed, value = typed))))
    }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
        OutlinedTextField(
            state = text,
            label = { Text(stringResource(R.string.variableview_value)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = { apply() },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = apply, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.variableview_apply))
        }
    }
}

@Composable
private fun ColumnScope.ListedValue(
    variable: ResolvedVariable,
    onChoose: (VariableValue) -> Unit,
    onSearch: suspend (String) -> Outcome<List<VariableOption>>,
) {
    val search = rememberTextFieldState()
    val currentOnSearch by rememberUpdatedState(onSearch)
    var options by remember(variable) { mutableStateOf(variable.choices) }
    val choice = variable.variable.offeredChoice
    val kind =
        ListKind(
            isMulti = choice.isMulti,
            hasAll = choice.hasAll,
            isOpenForText = variable.variable.isOpenForText,
            isSearched = variable.variable.isSearchedByServer,
        )
    if (kind.isSearched) {
        LaunchedEffect(variable) {
            snapshotFlow { search.text.toString() }.drop(1).debounce(TYPING_REST_MILLIS).collectLatest { text ->
                (currentOnSearch(text) as? Outcome.Success)?.let { options = it.value }
            }
        }
    }
    if (kind.isMulti) {
        SeveralOptions(
            options = StableList(options),
            kind = kind,
            start = SeveralChosen(variable.chosen, isAll = variable.value == VariableValue.All),
            isEmptyAllowed = false,
            onApply = { onChoose(if (it.isAll) VariableValue.All else VariableValue.Chosen(it.options)) },
            search = search,
        )
    } else {
        val chosen = variable.chosen.map { it.value }
        OptionList(
            options = StableList(options),
            kind = kind,
            search = search,
            isChosen = { if (it == null) variable.value == VariableValue.All else it.value in chosen },
            onToggle = { onChoose(if (it == null) VariableValue.All else VariableValue.Chosen(listOf(it))) },
        )
    }
}

@PreviewLightDark
@Composable
private fun ValueChoicePreview() {
    val options = listOf("node", "mysql", "grafana").map { VariableOption(text = it, value = it) }
    val variable =
        Variable.Custom(
            name = "job",
            label = null,
            isHidden = false,
            saved = null,
            options = StableList(options),
            choice = Variable.Choice(isMulti = true, hasAll = true, allValue = null),
        )
    DragonEyeTheme(isMotionRemoved = false) {
        ValueChoice(
            variable = ResolvedVariable(variable, options, VariableValue.Chosen(options.take(2))),
            onChoose = {},
            onRetry = {},
            onSignIn = {},
            onClose = {},
            onSearch = { Outcome.Success(options) },
        )
    }
}
