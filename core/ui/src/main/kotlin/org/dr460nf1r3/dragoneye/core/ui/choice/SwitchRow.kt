package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter

/** A setting that is on or off. The whole row is the switch. */
@Composable
public fun SwitchRow(
    name: String,
    hint: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    shapes: ListItemShapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
    icon: Painter? = null,
) {
    SegmentedListItem(
        checked = isOn,
        onCheckedChange = onChange,
        shapes = shapes,
        modifier = modifier,
        enabled = isEnabled,
        colors = rowColors(),
        leadingContent = icon?.let { { Icon(it, contentDescription = null) } },
        trailingContent = { Switch(checked = isOn, onCheckedChange = null, enabled = isEnabled) },
        supportingContent = { Text(hint) },
    ) { Text(name) }
}
