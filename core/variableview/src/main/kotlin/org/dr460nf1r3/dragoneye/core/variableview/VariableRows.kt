package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val MARK = 24.dp

/**
 * One row for each value of the [variables], in a list. The [section] is null for the variables of the whole dashboard.
 */
public fun LazyListScope.variableRows(
    variables: List<ResolvedVariable>,
    onOpen: (VariablePage) -> Unit,
    onEvent: (VariableEvent) -> Unit,
    section: SectionKey? = null,
) {
    val entries = variables.flatMap { it.chips() }
    val change = { variable: ResolvedVariable, value: VariableValue ->
        onEvent(VariableEvent.Choose(VariableKey(variable.variable.name, section), value))
    }
    itemsIndexed(entries) { index, entry ->
        EntryRow(
            entry = entry,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = entries.size),
            onOpen = { entry.page(section)?.let(onOpen) },
            onChange = change,
            modifier = Modifier.gapAbove(index, ListItemDefaults.SegmentedGap),
        )
    }
}

@Composable
private fun EntryRow(
    entry: VariableChip,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    onChange: (ResolvedVariable, VariableValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        when (entry) {
            is VariableChip.Value -> {
                ValueRow(variable = entry.variable, shapes = shapes, onOpen = onOpen, onChange = onChange)
            }

            is VariableChip.Filter -> {
                FilterRow(entry = entry, shapes = shapes, onOpen = onOpen, onChange = onChange)
            }

            VariableChip.Overview,
            VariableChip.Reset,
            is VariableChip.More,
            is VariableChip.NewFilter,
            is VariableChip.Groups,
            -> {
                OtherRow(entry, shapes, onOpen)
            }
        }
    }
}

@Composable
private fun ValueRow(
    variable: ResolvedVariable,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    onChange: (ResolvedVariable, VariableValue) -> Unit,
) {
    if (variable.variable is Variable.Switch) {
        SegmentedListItem(
            checked = variable.isOn,
            onCheckedChange = { onChange(variable, variable.switched()) },
            shapes = shapes,
            colors = rowColors(),
            trailingContent = { Switch(checked = variable.isOn, onCheckedChange = null) },
        ) { Text(variable.variable.title) }
    } else {
        SegmentedListItem(
            onClick = onOpen,
            shapes = shapes,
            enabled = variable.variable !is Variable.Unsupported,
            colors = rowColors(),
            supportingContent = { Text(variable.valueText()) },
            trailingContent = { ValueMark(variable) },
        ) { Text(variable.variable.title) }
    }
}

@Composable
private fun ValueMark(variable: ResolvedVariable) {
    if (variable.problem != null) {
        StatusMark(Severity.WARNING, stringResource(R.string.variableview_values_missing), size = MARK)
    } else if (variable.isLoading) {
        val description = stringResource(Icons.string.ui_loading)
        LoadingIndicator(Modifier.size(MARK).semantics { contentDescription = description })
    }
}

@Composable
private fun FilterRow(
    entry: VariableChip.Filter,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    onChange: (ResolvedVariable, VariableValue) -> Unit,
) {
    val text = entry.filter.text()
    SegmentedListItem(
        onClick = onOpen,
        shapes = shapes,
        colors = rowColors(),
        trailingContent = {
            IconButton(onClick = { onChange(entry.variable, entry.variable.filtered.without(entry.filter)) }) {
                Icon(
                    painter = painterResource(Icons.drawable.ui_close),
                    contentDescription = stringResource(R.string.variableview_remove_this_filter, text),
                )
            }
        },
    ) { Text(text) }
}

@Composable
private fun OtherRow(
    entry: VariableChip,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
) {
    val isNew = entry is VariableChip.NewFilter
    SegmentedListItem(
        onClick = onOpen,
        shapes = shapes,
        colors = rowColors(),
        leadingContent =
            if (isNew) {
                { Icon(painterResource(Icons.drawable.ui_add), contentDescription = null) }
            } else {
                null
            },
    ) {
        Text(
            if (entry is VariableChip.Groups) {
                entry.variable.groupText()
            } else {
                stringResource(R.string.variableview_add_filter)
            },
        )
    }
}
