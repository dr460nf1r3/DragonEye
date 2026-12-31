package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The height that the content below a [FloatingBar] leaves free at its end. */
public val FLOATING_BAR_HEIGHT: Dp = 64.dp

/** The most important actions of a screen, above its content. The rows of a list have the usual colour of the bar. */
@Composable
public fun FloatingBar(
    modifier: Modifier = Modifier,
    isAboveRows: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = FloatingToolbarDefaults.standardFloatingToolbarColors()
    val highest = MaterialTheme.colorScheme.surfaceContainerHighest
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier.keepsTaps(),
        colors = if (isAboveRows) colors.copy(toolbarContainerColor = highest) else colors,
        content = content,
    )
}

// Without its own input, the toolbar gives a tap beside a button to the content behind it.
private fun Modifier.keepsTaps(): Modifier = pointerInput(Unit) {}
