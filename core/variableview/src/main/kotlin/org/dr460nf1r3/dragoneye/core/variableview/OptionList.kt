package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.ui.choice.SearchField
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val LONG_LIST = 8

/** Null stands for all options, in [isChosen] and in [onToggle]. */
@Composable
internal fun OptionList(
    options: StableList<VariableOption>,
    kind: ListKind,
    search: TextFieldState,
    isChosen: (VariableOption?) -> Boolean,
    onToggle: (VariableOption?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isTyping by rememberSaveable { mutableStateOf(false) }
    val isSearchVisible = options.size > LONG_LIST || kind.isSearched || isTyping || search.text.isNotEmpty()
    val entries by remember(options, kind, isSearchVisible) {
        derivedStateOf {
            entriesOf(
                options = options,
                kind = kind,
                search = search.text.toString(),
                isSearchVisible = isSearchVisible,
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        if (isSearchVisible) {
            SearchField(search, stringResource(R.string.variableview_search_values), isFocused = isTyping)
        }
        if (entries.isEmpty()) Text(stringResource(R.string.variableview_no_values))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            itemsIndexed(entries) { index, entry ->
                EntryRow(
                    entry = entry,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = entries.size),
                    isMulti = kind.isMulti,
                    isChosen = isChosen,
                    onToggle = { option -> if (entry == OptionEntry.OtherValue) isTyping = true else onToggle(option) },
                )
            }
        }
    }
}

private fun entriesOf(
    options: List<VariableOption>,
    kind: ListKind,
    search: String,
    isSearchVisible: Boolean,
): List<OptionEntry> {
    val typed = if (kind.isOpenForText) options.newValue(search) else null
    val matching = if (kind.isSearched) options else options.matching(search)
    return listOfNotNull(typed?.let { OptionEntry.NewValue(VariableOption(text = it, value = it)) }) +
        listOfNotNull(OptionEntry.All.takeIf { kind.hasAll && search.isBlank() }) +
        matching.map(OptionEntry::Option) +
        listOfNotNull(OptionEntry.OtherValue.takeIf { kind.isOpenForText && !isSearchVisible })
}

@Composable
private fun EntryRow(
    entry: OptionEntry,
    shapes: ListItemShapes,
    isMulti: Boolean,
    isChosen: (VariableOption?) -> Boolean,
    onToggle: (VariableOption?) -> Unit,
) {
    when (entry) {
        OptionEntry.All -> {
            ValueRow(
                text = stringResource(R.string.variableview_all),
                shapes = shapes,
                isMulti = isMulti,
                isChosen = isChosen(null),
                onToggle = { onToggle(null) },
            )
        }

        is OptionEntry.Option -> {
            ValueRow(
                text = entry.option.text,
                shapes = shapes,
                isMulti = isMulti,
                isChosen = isChosen(entry.option),
                onToggle = { onToggle(entry.option) },
            )
        }

        is OptionEntry.NewValue -> {
            TextRow(stringResource(R.string.variableview_use_text, entry.option.text), shapes) {
                onToggle(entry.option)
            }
        }

        OptionEntry.OtherValue -> {
            TextRow(stringResource(R.string.variableview_other_value), shapes) { onToggle(null) }
        }
    }
}

@Composable
private fun TextRow(
    text: String,
    shapes: ListItemShapes,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors = rowColors(),
        leadingContent = { Icon(painterResource(Icons.drawable.ui_add), contentDescription = null) },
    ) { Text(text) }
}

@Composable
private fun ValueRow(
    text: String,
    shapes: ListItemShapes,
    isMulti: Boolean,
    isChosen: Boolean,
    onToggle: () -> Unit,
) {
    if (isMulti) {
        SegmentedListItem(
            checked = isChosen,
            onCheckedChange = { onToggle() },
            shapes = shapes,
            colors = rowColors(),
            leadingContent = { Checkbox(checked = isChosen, onCheckedChange = null) },
        ) { Text(text) }
    } else {
        SegmentedListItem(
            selected = isChosen,
            onClick = onToggle,
            shapes = shapes,
            colors = rowColors(),
            leadingContent = { RadioButton(selected = isChosen, onClick = null) },
        ) { Text(text) }
    }
}
