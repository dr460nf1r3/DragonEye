package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import org.dr460nf1r3.dragoneye.core.ui.R

/**
 * A row that opens something, until a long touch starts a selection. Then a tap adds the row or removes it.
 *
 * [isSelected] is null while the list has no selection. During a selection, a checkbox replaces the [trailingContent].
 * The row stays the same component in both states, so it keeps the focus of a keyboard.
 */
@Composable
public fun SelectableRow(
    isSelected: Boolean?,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    shapes: ListItemShapes,
    supportingContent: @Composable () -> Unit,
    trailingContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    overlineContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val isMarked = isSelected == true
    val mark: (@Composable () -> Unit)? = isSelected?.let { { SelectionMark(ToggleableState(it)) } }
    SegmentedListItem(
        onClick = if (isSelected == null) onOpen else onToggle,
        shapes = if (isMarked) shapes.copy(shape = shapes.selectedShape) else shapes,
        modifier = if (isSelected == null) modifier else modifier.checkbox(isSelected),
        leadingContent = leadingContent,
        trailingContent = mark ?: trailingContent,
        overlineContent = overlineContent,
        supportingContent = supportingContent,
        verticalAlignment = Alignment.CenterVertically,
        onLongClick = onToggle,
        onLongClickLabel = stringResource(R.string.ui_select).takeIf { isSelected == null },
        colors = if (isMarked) selectedColors() else rowColors(),
        content = content,
    )
}

/** Shows how much of a row or a group is selected. The row around it reacts to the touch. */
@Composable
@NonRestartableComposable
public fun SelectionMark(
    state: ToggleableState,
    modifier: Modifier = Modifier,
) {
    TriStateCheckbox(state = state, onClick = null, modifier = modifier)
}

private fun Modifier.checkbox(isChecked: Boolean): Modifier =
    semantics {
        role = Role.Checkbox
        toggleableState = ToggleableState(isChecked)
    }

@Composable
private fun selectedColors(): ListItemColors {
    val colors = MaterialTheme.colorScheme
    return rowColors().copy(
        containerColor = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
        overlineContentColor = colors.onSecondaryContainer,
        supportingContentColor = colors.onSecondaryContainer,
    )
}
