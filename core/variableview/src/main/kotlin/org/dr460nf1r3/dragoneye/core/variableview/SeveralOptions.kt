package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** Several options at once. They are only a choice with the button at the end, so the panels load one time. */
@Composable
internal fun ColumnScope.SeveralOptions(
    options: StableList<VariableOption>,
    kind: ListKind,
    start: SeveralChosen,
    isEmptyAllowed: Boolean,
    onApply: (SeveralChosen) -> Unit,
    search: TextFieldState = rememberTextFieldState(),
) {
    var chosen by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(start) }
    Text(
        text =
            if (chosen.isAll) {
                stringResource(R.string.variableview_all_selected)
            } else {
                pluralStringResource(
                    id = R.plurals.variableview_selected,
                    count = chosen.options.size,
                    chosen.options.size,
                )
            },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )
    OptionList(
        options = StableList(chosen.options.filterNot { own -> options.any { it.value == own.value } } + options),
        kind = kind,
        search = search,
        isChosen = { chosen.has(it) },
        onToggle = { chosen = chosen.toggled(it) },
        modifier = Modifier.weight(1f, fill = false),
    )
    Button(
        onClick = { onApply(chosen) },
        enabled = isEmptyAllowed || chosen.isAll || chosen.options.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.variableview_apply)) }
}

/** The options are in the order in which the user chose them. */
@Serializable
internal data class SeveralChosen(
    val options: List<VariableOption>,
    val isAll: Boolean = false,
)

/** Null stands for all options. */
internal fun SeveralChosen.has(option: VariableOption?): Boolean =
    if (option == null) isAll else options.any { it.value == option.value }

/** All options and single ones exclude each other. */
internal fun SeveralChosen.toggled(option: VariableOption?): SeveralChosen =
    when {
        option == null -> SeveralChosen(emptyList(), isAll = !isAll)
        has(option) -> SeveralChosen(options.filterNot { it.value == option.value })
        else -> SeveralChosen(options + option)
    }
