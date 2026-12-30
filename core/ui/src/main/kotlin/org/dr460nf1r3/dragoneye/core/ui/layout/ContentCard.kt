package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.input.RaisedInputs
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** A neutral card on a screen or a sheet, with the colour and the corners of a row. The [gap] is as in [CardColumn]. */
@Composable
public fun ContentCard(
    modifier: Modifier = Modifier,
    gap: Dp = MaterialTheme.spacing.partGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = rowColors().containerColor,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        RaisedInputs { CardColumn(gap = gap, content = content) }
    }
}

/**
 * A [ContentCard] that opens something on a tap. One that is not active, for example a silence after its end, is
 * quieter. It has the colour of a sheet, so it is only for a screen.
 */
@Composable
public fun ContentCard(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    gap: Dp = MaterialTheme.spacing.partGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        color = if (isActive) rowColors().containerColor else colors.surfaceContainerLow,
        contentColor = if (isActive) colors.onSurface else colors.onSurfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        RaisedInputs { CardColumn(gap = gap, content = content) }
    }
}
