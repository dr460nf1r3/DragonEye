package org.dr460nf1r3.dragoneye.core.variableview

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipLabel
import org.dr460nf1r3.dragoneye.core.ui.layout.MaxChipWidth
import org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/**
 * The [variables] in the order of the dashboard. The [section] is null for the ones of the whole dashboard. They are
 * disabled in a snapshot, whose values cannot change.
 */
@Composable
public fun VariableBar(
    variables: StableList<ResolvedVariable>,
    onOpen: (VariablePage) -> Unit,
    onEvent: (VariableEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    section: SectionKey? = null,
    isEnabled: Boolean = true,
    isResettable: Boolean = false,
) {
    val change = { variable: ResolvedVariable, value: VariableValue ->
        onEvent(VariableEvent.Choose(VariableKey(variable.variable.name, section), value))
    }
    VariableChips(
        chips = StableList(chipsOf(variables, isResettable)),
        isEnabled = isEnabled,
        onOpen = { chip -> chip.page(section)?.let(onOpen) ?: onEvent(VariableEvent.Reset) },
        onChange = change,
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
private fun VariableChips(
    chips: StableList<VariableChip>,
    isEnabled: Boolean,
    onOpen: (VariableChip) -> Unit,
    onChange: (ResolvedVariable, VariableValue) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    ScrollingChipRow(modifier, contentPadding) {
        items(chips) { chip ->
            when (chip) {
                is VariableChip.Value -> {
                    ValueChip(
                        variable = chip.variable,
                        isEnabled = isEnabled,
                        onOpen = { onOpen(chip) },
                        onChange = onChange,
                    )
                }

                is VariableChip.Filter -> {
                    FilterValueChip(
                        chip = chip,
                        isEnabled = isEnabled,
                        onOpen = { onOpen(chip) },
                        onChange = onChange,
                    )
                }

                is VariableChip.Groups -> {
                    ChoiceChip(chip.variable.groupText(), isEnabled, onClick = { onOpen(chip) })
                }

                VariableChip.Overview,
                VariableChip.Reset,
                is VariableChip.More,
                is VariableChip.NewFilter,
                -> {
                    ActionChip(chip, isEnabled, onClick = { onOpen(chip) })
                }
            }
        }
    }
}

@Composable
private fun ValueChip(
    variable: ResolvedVariable,
    isEnabled: Boolean,
    onOpen: () -> Unit,
    onChange: (ResolvedVariable, VariableValue) -> Unit,
) {
    if (variable.variable is Variable.Switch) {
        FilterChip(
            selected = variable.isOn,
            onClick = { onChange(variable, variable.switched()) },
            enabled = isEnabled,
            label = { ChipLabel(variable.variable.title) },
            leadingIcon =
                if (variable.isOn) {
                    { SmallIcon(Icons.drawable.ui_done) }
                } else {
                    null
                },
            shape = CircleShape,
        )
    } else {
        ChoiceChip(
            text = variable.text(),
            isEnabled = isEnabled && variable.variable !is Variable.Unsupported,
            onClick = onOpen,
            spoken = variable.text(isSpoken = true),
            mark = variable.mark(),
        )
    }
}

private enum class Mark { LOADING, PROBLEM }

private fun ResolvedVariable.mark(): Mark? =
    when {
        problem != null -> Mark.PROBLEM
        isLoading -> Mark.LOADING
        else -> null
    }

@Composable
private fun ChoiceChip(
    text: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    spoken: String = text,
    mark: Mark? = null,
) {
    val colors = MaterialTheme.colorScheme
    val state =
        when (mark) {
            Mark.LOADING -> stringResource(Icons.string.ui_loading)
            Mark.PROBLEM -> stringResource(R.string.variableview_values_missing)
            null -> null
        }
    AssistChip(
        onClick = onClick,
        enabled = isEnabled,
        label = { ChipLabel(text) },
        leadingIcon =
            if (mark == Mark.PROBLEM) {
                { StatusMark(Severity.WARNING, contentDescription = null, size = AssistChipDefaults.IconSize) }
            } else {
                null
            },
        trailingIcon = {
            if (mark == Mark.LOADING) {
                LoadingIndicator(Modifier.size(AssistChipDefaults.IconSize))
            } else {
                SmallIcon(Icons.drawable.ui_drop_down)
            }
        },
        shape = CircleShape,
        colors =
            AssistChipDefaults.assistChipColors(
                containerColor = colors.secondaryContainer,
                labelColor = colors.onSecondaryContainer,
                trailingIconContentColor = colors.onSecondaryContainer,
            ),
        border = null,
        modifier =
            modifier.widthIn(max = MaxChipWidth).semantics {
                contentDescription = spoken
                state?.let { stateDescription = it }
            },
    )
}

@Composable
private fun FilterValueChip(
    chip: VariableChip.Filter,
    isEnabled: Boolean,
    onOpen: () -> Unit,
    onChange: (ResolvedVariable, VariableValue) -> Unit,
) {
    val text = chip.filter.text()
    RemovableChip(
        text = text,
        removal = stringResource(R.string.variableview_remove_this_filter, text),
        isEnabled = isEnabled,
        onOpen = onOpen,
        onRemove = { onChange(chip.variable, chip.variable.filtered.without(chip.filter)) },
    )
}

@Composable
private fun ActionChip(
    chip: VariableChip,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (text, icon) = chip.look() ?: return
    AssistChip(
        onClick = onClick,
        enabled = isEnabled,
        label = { ChipLabel(stringResource(text)) },
        leadingIcon = { SmallIcon(icon) },
        shape = CircleShape,
        modifier = modifier,
    )
}

private fun VariableChip.look(): Pair<Int, Int>? =
    when (this) {
        VariableChip.Overview -> R.string.variableview_all_variables to R.drawable.variableview_variables
        is VariableChip.More -> R.string.variableview_more_variables to Icons.drawable.ui_more
        is VariableChip.NewFilter -> R.string.variableview_add_filter to Icons.drawable.ui_add
        VariableChip.Reset -> R.string.variableview_reset to Icons.drawable.ui_clear
        is VariableChip.Value, is VariableChip.Filter, is VariableChip.Groups -> null
    }

@Composable
private fun SmallIcon(
    @DrawableRes icon: Int,
) {
    Icon(painterResource(icon), contentDescription = null, Modifier.size(AssistChipDefaults.IconSize))
}
