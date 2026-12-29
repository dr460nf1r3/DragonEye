package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * A row that opens or does something. The default [shapes] are those of a row that stands alone.
 *
 * All rows of the app are from this file, because it has the elements in the vertical middle of a row. Material moves
 * them to the top of a tall row.
 */
@Composable
public fun ListRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = singleRowShapes(),
    isEnabled: Boolean = true,
    colors: ListItemColors = rowColors(),
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    overlineContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier,
        enabled = isEnabled,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        overlineContent = overlineContent,
        supportingContent = supportingContent,
        verticalAlignment = Alignment.CenterVertically,
        colors = colors,
        content = content,
    )
}

/** A row of a list in which one row can be the chosen one, for example the alert whose detail is next to the list. */
@Composable
public fun ListRow(
    isChosen: Boolean,
    onChoose: () -> Unit,
    leadingContent: @Composable () -> Unit,
    supportingContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = singleRowShapes(),
    colors: ListItemColors = rowColors(),
    overlineContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    SegmentedListItem(
        selected = isChosen,
        onClick = onChoose,
        shapes = shapes,
        modifier = modifier,
        leadingContent = leadingContent,
        overlineContent = overlineContent,
        supportingContent = supportingContent,
        verticalAlignment = Alignment.CenterVertically,
        colors = colors,
        content = content,
    )
}

/** A row that is on or off. The caller draws the checkbox or the switch, and the whole row reacts to a touch. */
@Composable
internal fun ToggleRow(
    name: String,
    hint: String?,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    SegmentedListItem(
        checked = isOn,
        onCheckedChange = onChange,
        shapes = shapes,
        modifier = modifier,
        enabled = isEnabled,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        supportingContent = hint?.let { { Text(it) } },
        verticalAlignment = Alignment.CenterVertically,
        colors = rowColors(),
    ) { Text(name) }
}

@Composable
internal fun singleRowShapes(): ListItemShapes = ListItemDefaults.segmentedShapes(index = 0, count = 1)
