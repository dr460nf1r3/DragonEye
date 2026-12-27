package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val TOUCH_TARGET = 48.dp
private val narrow = PaddingValues(horizontal = 14.dp, vertical = 8.dp)

/** Connected buttons of which one is chosen, or none if [chosen] is null. They wrap if the font is large. */
@Composable
internal fun <T> ConnectedChoice(
    options: Iterable<T>,
    chosen: T?,
    label: (T) -> Int,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    FlowRow(horizontalArrangement = gap, verticalArrangement = gap, modifier = modifier.selectableGroup()) {
        options.forEach { option ->
            val shapes =
                when (option) {
                    options.first() -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.last() -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
            ToggleButton(
                checked = option == chosen,
                onCheckedChange = { onChoose(option) },
                shapes = shapes,
                contentPadding = narrow,
                modifier = Modifier.heightIn(min = TOUCH_TARGET).semantics { role = Role.RadioButton },
            ) {
                Text(stringResource(label(option)))
            }
        }
    }
}
