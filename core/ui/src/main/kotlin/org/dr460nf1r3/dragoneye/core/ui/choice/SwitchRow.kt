package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter

/** A setting that is on or off. The whole row is the switch. */
@Composable
public fun SwitchRow(
    name: String,
    hint: String?,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    shapes: ListItemShapes = singleRowShapes(),
    icon: Painter? = null,
) {
    ToggleRow(
        name = name,
        hint = hint,
        isOn = isOn,
        onChange = onChange,
        shapes = shapes,
        modifier = modifier,
        isEnabled = isEnabled,
        leadingContent = icon?.let { { Icon(it, contentDescription = null) } },
        trailingContent = { Switch(checked = isOn, onCheckedChange = null, enabled = isEnabled) },
    )
}
