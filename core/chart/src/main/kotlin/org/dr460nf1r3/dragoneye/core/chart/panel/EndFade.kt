package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val FADE = 32.dp

/** The end of a panel gets transparent as long as there is more to see behind it. */
internal fun Modifier.endFade(
    scroll: ScrollableState,
    orientation: Orientation,
): Modifier =
    graphicsLayer {
        compositingStrategy =
            if (scroll.canScrollForward) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }.drawWithCache {
        val length = FADE.toPx()
        val colors = listOf(Color.Black, Color.Transparent)
        val fade =
            when {
                orientation == Orientation.Vertical -> {
                    Brush.verticalGradient(colors, startY = size.height - length, endY = size.height)
                }

                layoutDirection == LayoutDirection.Rtl -> {
                    Brush.horizontalGradient(colors, startX = length, endX = 0f)
                }

                else -> {
                    Brush.horizontalGradient(colors, startX = size.width - length, endX = size.width)
                }
            }
        onDrawWithContent {
            drawContent()
            if (scroll.canScrollForward) drawRect(fade, blendMode = BlendMode.DstIn)
        }
    }
