package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The least height of a [ConnectedChoice], also for another button in the same row. */
public val ConnectedButtonHeight: Dp = 48.dp

/**
 * Connected buttons of which one is chosen, or none if [chosen] is null. They wrap, because a menu for the last buttons
 * would hide the chosen one with a large font. With [isFilled] they share the width.
 */
@Composable
public fun <T> ConnectedChoice(
    options: Iterable<T>,
    chosen: T?,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
    isFilled: Boolean = false,
    isEnabled: (T) -> Boolean = { true },
    label: @Composable (T) -> String,
) {
    val spacing = MaterialTheme.spacing
    val gap = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    FlowRow(horizontalArrangement = gap, verticalArrangement = gap, modifier = modifier.selectableGroup()) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == chosen,
                onCheckedChange = { onChoose(option) },
                enabled = isEnabled(option),
                shapes = connectedShapes(index, options.count()),
                contentPadding = PaddingValues(horizontal = spacing.chipPadding, vertical = spacing.itemGap),
                modifier =
                    Modifier
                        .sizeIn(minWidth = ConnectedButtonHeight, minHeight = ConnectedButtonHeight)
                        .then(if (isFilled) Modifier.weight(1f) else Modifier)
                        .semantics { role = Role.RadioButton },
            ) {
                Text(label(option))
            }
        }
    }
}

@Composable
private fun connectedShapes(
    index: Int,
    count: Int,
): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }
