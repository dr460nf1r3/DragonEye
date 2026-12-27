package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import org.dr460nf1r3.dragoneye.feature.alerts.R

@Composable
internal fun FilterSheet(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) { FilterForm(state, onChoose) }
}

/** What the sheet shows. Each change is visible in the list at once, so there is no button to apply it. */
@Composable
internal fun FilterForm(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val choice = state.choice
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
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
        Title(R.string.alerts_label)
        MatcherField(onAdd = { onChoose(choice.withMatcher(it)) })
        MatcherChips(choice, onChoose)
        TextButton(onClick = { onChoose(choice.withoutFilters()) }) {
            Text(stringResource(R.string.alerts_clear_filters))
        }
    }
}

@Composable
private fun Title(
    @StringRes text: Int,
) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMediumEmphasized,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Chips(
    @StringRes title: Int,
    options: Options,
    onToggle: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title(title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    OutlinedTextField(
        state = text,
        isError = isWrong,
        supportingText = {
            Text(stringResource(if (isWrong) R.string.alerts_label_wrong else R.string.alerts_label_hint))
        },
        trailingIcon = {
            IconButton(onClick = add) {
                Icon(
                    painter = painterResource(R.drawable.alerts_add),
                    contentDescription = stringResource(R.string.alerts_add_filter),
                )
            }
        },
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        onKeyboardAction = { add() },
        lineLimits = TextFieldLineLimits.SingleLine,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The filters for labels and receivers that hide alerts. A tap removes one. */
@Composable
internal fun MatcherChips(
    choice: ListChoice,
    onChoose: (ListChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val receiver = stringResource(R.string.alerts_receiver)
    val filters =
        choice.filter.receivers.map { "$receiver: $it" to choice.withReceiver(it) } +
            choice.filter.matchers.map { it.toString() to choice.withoutMatcher(it) }
    if (filters.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
            filters.forEach { (text, without) ->
                val description = stringResource(R.string.alerts_remove_filter, text)
                InputChip(
                    selected = true,
                    onClick = { onChoose(without) },
                    label = { Text(text) },
                    trailingIcon = { Icon(painterResource(R.drawable.alerts_clear), contentDescription = null) },
                    shape = CircleShape,
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }
        }
    }
}
