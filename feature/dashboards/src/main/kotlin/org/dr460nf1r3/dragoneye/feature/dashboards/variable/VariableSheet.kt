package org.dr460nf1r3.dragoneye.feature.dashboards.variable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionText
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.Choice
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SearchField

private const val LONG_LIST = 8

@Composable
internal fun VariableSheet(
    variable: ResolvedVariable,
    onChoose: (VariableValue) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) {
        VariableChoice(variable, onChoose)
    }
}

/** A tap is the choice, unless the variable has several values. These are only a choice with the button at the end. */
@Composable
internal fun VariableChoice(
    variable: ResolvedVariable,
    onChoose: (VariableValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    Choice(title = variable.variable.title, modifier = modifier) {
        variable.problem?.let { ProblemCard(it) }
        when {
            variable.variable is Variable.Textbox -> TypedValue(variable, onChoose)
            variable.variable.offeredChoice.isMulti -> SeveralValues(variable, onChoose)
            else -> OneValue(variable, onChoose)
        }
    }
}

@Composable
private fun ProblemCard(problem: VariableProblem) {
    when (problem) {
        is VariableProblem.Failed -> {
            val message = problem.error.message()
            NoticeCard(problem.error.severity, title = message.title, explanation = message.explanation)
        }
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
            label = { Text(stringResource(R.string.dashboards_value)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = { apply() },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = apply, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.dashboards_apply))
        }
    }
}

@Composable
private fun OneValue(
    variable: ResolvedVariable,
    onChoose: (VariableValue) -> Unit,
) {
    val chosen = variable.chosen.map { it.value }
    OptionList(
        variable = variable,
        isChosen = { option -> if (option == null) variable.value == VariableValue.All else option.value in chosen },
        onToggle = { option ->
            onChoose(if (option == null) VariableValue.All else VariableValue.Chosen(listOf(option)))
        },
    )
}

@Composable
private fun ColumnScope.SeveralValues(
    variable: ResolvedVariable,
    onChoose: (VariableValue) -> Unit,
) {
    var isAll by rememberSaveable { mutableStateOf(variable.value == VariableValue.All) }
    var chosen by rememberSaveable { mutableStateOf(variable.chosen.map { it.value }) }
    OptionList(
        variable = variable,
        isChosen = { option -> if (option == null) isAll else option.value in chosen },
        onToggle = { option ->
            isAll = option == null && !isAll
            chosen = if (option == null) emptyList() else chosen.toggled(option.value)
        },
        modifier = Modifier.weight(1f, fill = false),
    )
    Button(
        onClick = {
            val values = VariableValue.Chosen(variable.choices.filter { it.value in chosen })
            onChoose(if (isAll) VariableValue.All else values)
        },
        enabled = isAll || chosen.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.dashboards_apply))
    }
}

private fun List<String>.toggled(value: String): List<String> = if (value in this) this - value else this + value

// The option null is for all values.
@Composable
private fun OptionList(
    variable: ResolvedVariable,
    isChosen: (VariableOption?) -> Boolean,
    onToggle: (VariableOption?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val search = rememberTextFieldState()
    val options = variable.choices
    val matching = options.filter { it.text.contains(search.text.trim(), ignoreCase = true) }
    val rows =
        if (variable.variable.offeredChoice.hasAll &&
            search.text.isBlank()
        ) {
            listOf(null) + matching
        } else {
            matching
        }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        if (options.size > LONG_LIST) SearchField(search, stringResource(R.string.dashboards_search_values))
        if (rows.isEmpty()) Text(stringResource(R.string.dashboards_no_values))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            itemsIndexed(rows) { index, option ->
                OptionRow(
                    text = option?.text ?: stringResource(R.string.dashboards_all),
                    index = index,
                    count = rows.size,
                    isMulti = variable.variable.offeredChoice.isMulti,
                    isChosen = isChosen(option),
                    onToggle = { onToggle(option) },
                )
            }
        }
    }
}

@Composable
private fun OptionRow(
    text: String,
    index: Int,
    count: Int,
    isMulti: Boolean,
    isChosen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    val label: @Composable () -> Unit = { Text(text) }
    if (isMulti) {
        SegmentedListItem(
            checked = isChosen,
            onCheckedChange = { onToggle() },
            shapes = shapes,
            leadingContent = { Checkbox(checked = isChosen, onCheckedChange = null) },
            modifier = modifier,
            content = label,
        )
    } else {
        SegmentedListItem(
            selected = isChosen,
            onClick = onToggle,
            shapes = shapes,
            leadingContent = { RadioButton(selected = isChosen, onClick = null) },
            modifier = modifier,
            content = label,
        )
    }
}

@PreviewLightDark
@Composable
private fun VariableChoicePreview() {
    val options = listOf("node", "mysql", "grafana").map { VariableOption(text = it, value = it) }
    val variable =
        Variable.Custom(
            name = "job",
            label = null,
            isHidden = false,
            saved = null,
            options = options,
            choice = Variable.Choice(isMulti = true, hasAll = true, allValue = null),
        )
    DragonEyeTheme(isMotionRemoved = false) {
        VariableChoice(ResolvedVariable(variable, options, VariableValue.Chosen(options.take(2))), onChoose = {})
    }
}
