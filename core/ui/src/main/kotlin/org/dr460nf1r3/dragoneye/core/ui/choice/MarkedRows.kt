package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** An entry of a list from which the user chooses exactly one. */
@Composable
public fun RadioRow(
    name: String,
    isChosen: Boolean,
    onChoose: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    ListRow(
        isChosen = isChosen,
        onChoose = onChoose,
        leadingContent = { RadioButton(selected = isChosen, onClick = null) },
        modifier = modifier,
        shapes = shapes,
        supportingContent = hint?.let { { Text(it) } },
    ) { Text(name) }
}

/** An entry of a list from which the user can choose several ones. */
@Composable
public fun CheckRow(
    name: String,
    isChosen: Boolean,
    onToggle: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    ToggleRow(
        name = name,
        hint = hint,
        isOn = isChosen,
        onChange = { onToggle() },
        shapes = shapes,
        modifier = modifier,
        leadingContent = { Checkbox(checked = isChosen, onCheckedChange = null) },
    )
}
