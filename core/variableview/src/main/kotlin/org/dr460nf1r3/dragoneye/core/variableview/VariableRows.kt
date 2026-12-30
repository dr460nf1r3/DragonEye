package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val MARK = 24.dp

/**
 * One row for each value of the [variables], in a list. The [section] is null for the variables of the whole dashboard.
 * With [isReadOnly] the rows only show the values.
 */
public fun LazyListScope.variableRows(
    variables: List<ResolvedVariable>,
    onOpen: (VariablePage) -> Unit,
    onEvent: (VariableEvent) -> Unit,
    section: SectionKey? = null,
    isReadOnly: Boolean = false,
) {
    itemsIndexed(variables.flatMap { it.entries(isReadOnly) }) { index, entry ->
        Box(Modifier.gapAbove(index, MaterialTheme.spacing.itemGap)) {
            EntryRow(
                entry = entry,
                isReadOnly = isReadOnly,
                onOpen = { onOpen(entry.page(section)) },
                onChange = { onEvent(VariableEvent.Choose(VariableKey(entry.variable.variable.name, section), it)) },
            )
        }
    }
}

@Composable
private fun EntryRow(
    entry: VariableEntry,
    isReadOnly: Boolean,
    onOpen: () -> Unit,
    onChange: (VariableValue) -> Unit,
) {
    val variable = entry.variable
    when (entry) {
        is VariableEntry.Value -> {
            if (variable.variable is Variable.Switch && !isReadOnly) {
                SwitchRow(
                    name = variable.variable.title,
                    hint = null,
                    isOn = variable.isOn,
                    onChange = { onChange(variable.switched()) },
                )
            } else {
                ValueRow(variable, isReadOnly, onOpen)
            }
        }

        is VariableEntry.Filter -> {
            SelectRow(
                name = variable.variable.title,
                value = entry.filter.text(),
                onOpen = onOpen,
                isEnabled = !isReadOnly,
            ) {
                if (!isReadOnly) {
                    RemoveButton(entry.filter, onClick = { onChange(variable.filtered.without(entry.filter)) })
                }
            }
        }

        is VariableEntry.NewFilter -> {
            ListRow(
                onClick = onOpen,
                leadingContent = { Icon(painterResource(Icons.drawable.ui_add), contentDescription = null) },
            ) { Text(stringResource(R.string.variableview_add_filter)) }
        }

        is VariableEntry.Groups -> {
            SelectRow(
                name = stringResource(R.string.variableview_group_by),
                value = variable.groupsText(),
                onOpen = onOpen,
                isEnabled = !isReadOnly,
            ) { if (!isReadOnly) OpenArrow() }
        }
    }
}

@Composable
private fun ValueRow(
    variable: ResolvedVariable,
    isReadOnly: Boolean,
    onOpen: () -> Unit,
) {
    val unsupported = variable.variable as? Variable.Unsupported
    val isEnabled = !isReadOnly && unsupported == null
    SelectRow(
        name = variable.variable.title,
        value = variable.valueText(),
        onOpen = onOpen,
        isEnabled = isEnabled,
        explanation = unsupported?.let { stringResource(R.string.variableview_not_supported_hint, it.typeName) },
    ) {
        ValueMark(variable)
        if (isEnabled) OpenArrow()
    }
}

@Composable
private fun SelectRow(
    name: String,
    value: String,
    onOpen: () -> Unit,
    isEnabled: Boolean,
    explanation: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    ListRow(
        onClick = onOpen,
        isEnabled = isEnabled,
        colors = readableColors(),
        overlineContent = { Text(name) },
        supportingContent = explanation?.let { { Text(it) } },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        },
    ) { Text(value) }
}

// A disabled row stays readable, because the user opens the list of a snapshot to read it.
@Composable
private fun readableColors(): ListItemColors =
    rowColors().run {
        copy(
            disabledContentColor = contentColor,
            disabledOverlineContentColor = overlineContentColor,
            disabledSupportingContentColor = supportingContentColor,
            disabledTrailingContentColor = trailingContentColor,
        )
    }

@Composable
private fun OpenArrow() {
    Icon(painterResource(Icons.drawable.ui_drop_down), contentDescription = null)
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
private fun RemoveButton(
    filter: LabelFilter,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(Icons.drawable.ui_clear),
            contentDescription = stringResource(R.string.variableview_remove_this_filter, filter.text()),
        )
    }
}
