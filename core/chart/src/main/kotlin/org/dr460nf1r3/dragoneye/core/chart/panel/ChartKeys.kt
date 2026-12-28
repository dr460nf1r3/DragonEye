package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.unit.dp

// The ring is in the margin around the chart, so it covers no label.
private val RING_DISTANCE = 4.dp
private val RING_WIDTH = 2.dp
private val RING_CORNER = 8.dp

/** A chart that can have the focus of the keyboard, with a ring while it has it. */
@Composable
internal fun Modifier.chartKeys(control: ChartControl): Modifier {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val color = MaterialTheme.colorScheme.secondary
    return focusRing(isFocused, color)
        .onKeyEvent { event -> event.chartCommand()?.let(control::perform) ?: false }
        .focusable(interactionSource = interactions)
}

private fun Modifier.focusRing(
    isVisible: Boolean,
    color: Color,
): Modifier =
    drawWithCache {
        val distance = RING_DISTANCE.toPx()
        val stroke = Stroke(RING_WIDTH.toPx())
        onDrawWithContent {
            drawContent()
            if (isVisible) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x = -distance, y = -distance),
                    size = Size(width = size.width + 2 * distance, height = size.height + 2 * distance),
                    cornerRadius = CornerRadius(RING_CORNER.toPx()),
                    style = stroke,
                )
            }
        }
    }
