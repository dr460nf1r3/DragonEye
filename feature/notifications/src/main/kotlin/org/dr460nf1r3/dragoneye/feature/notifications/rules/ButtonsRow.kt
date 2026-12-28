package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** A segment of a list with buttons below its [name]. */
@Composable
internal fun ButtonsRow(
    name: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn(gap = MaterialTheme.spacing.itemGap) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            content()
        }
    }
}

/** A button that is not chosen has the color of the row by default, so nobody would see it. */
@Composable
internal fun buttonColors(): ToggleButtonColors =
    ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
