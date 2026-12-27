package org.dr460nf1r3.dragoneye.feature.notifications.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** A title and the rows that belong together. */
@Composable
internal fun Section(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.titleSmallEmphasized,
            modifier = Modifier.semantics { heading() }.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
    }
}

@Composable
internal fun rowShapes(
    index: Int,
    count: Int,
): ListItemShapes = ListItemDefaults.segmentedShapes(index = index, count = count)

/** A row stands out from the screen and from a dialog, so the gaps between the rows are visible. */
@Composable
internal fun rowColors(): ListItemColors {
    val colors = MaterialTheme.colorScheme
    return ListItemDefaults.segmentedColors(
        containerColor = colors.surfaceContainer,
        disabledContainerColor = colors.surfaceContainer,
    )
}

/** One of the [options] is always the chosen one, apart from a value that is not in the list. */
@Composable
internal fun <T> RadioRows(
    options: Options<T>,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.selectableGroup(), Arrangement.spacedBy(2.dp)) {
        options.all.forEachIndexed { index, option ->
            val isChosen = option.value == options.chosen
            SegmentedListItem(
                selected = isChosen,
                onClick = { onChoose(option.value) },
                shapes = rowShapes(index, options.all.size),
                colors = rowColors(),
                leadingContent = { RadioButton(isChosen, onClick = null) },
                supportingContent = option.hint?.let { hint -> { Text(hint) } },
            ) { Text(option.name) }
        }
    }
}

@Composable
internal fun SwitchRow(
    name: String,
    hint: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    shapes: ListItemShapes = rowShapes(index = 0, count = 1),
) {
    SegmentedListItem(
        checked = isOn,
        onCheckedChange = onChange,
        shapes = shapes,
        modifier = modifier,
        enabled = isEnabled,
        colors = rowColors(),
        trailingContent = { Switch(isOn, onCheckedChange = null, enabled = isEnabled) },
        supportingContent = { Text(hint) },
    ) { Text(name) }
}
