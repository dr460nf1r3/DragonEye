package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.draw.PieFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.PieLook
import org.dr460nf1r3.dragoneye.core.chart.draw.STATE_SHARE
import org.dr460nf1r3.dragoneye.core.chart.draw.drawPie
import org.dr460nf1r3.dragoneye.core.chart.draw.itemAt
import org.dr460nf1r3.dragoneye.core.chart.draw.pieFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.pieSlices
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

private val THINNEST_RING = 20.dp

// The value and the name are two lines in a circle, so they are less wide than the hole.
private const val HOLE_WIDTH = 1.6f
private const val HOLE_HEIGHT = 0.6f

/** The slices of a pie or a donut. A touch gives the slice under the finger, or null beside the slices. */
@Composable
internal fun PiePlot(
    items: StableList<PieItem>,
    content: PieChartContent,
    modifier: Modifier = Modifier,
    selected: PieItem? = null,
    onSelect: ((PieItem?) -> Unit)? = null,
) {
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier) {
        val frame =
            pieFrame(
                size = Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat()),
                isDonut = content.isDonut,
                thinnestRing = with(LocalDensity.current) { THINNEST_RING.toPx() },
            )
        val colors = rememberChartColors()
        val text = rememberPlotText()
        val emphasis by animateFloatAsState(
            targetValue = if (selected == null) 0f else 1f,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "Slice",
        )
        val touch = if (onSelect == null) Modifier else Modifier.slicesTouched(frame, items, onSelect)
        val slices =
            rememberCalculated(items, frame, content.labels, text) {
                pieSlices(
                    items = items,
                    frame = frame,
                    labels = content.labels,
                    markSize = text.lineHeight * STATE_SHARE,
                    measure = text::measureLines,
                )
            }
        Canvas(
            Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.then(touch),
        ) {
            drawPie(
                slices = slices.orEmpty(),
                frame = frame,
                look = PieLook(selected?.key, emphasis),
                colors = colors,
            )
        }
        if (selected != null && frame.inner > 0) SelectedValue(selected, frame)
    }
}

@Composable
private fun Modifier.slicesTouched(
    frame: PieFrame,
    items: StableList<PieItem>,
    onSelect: (PieItem?) -> Unit,
): Modifier {
    val currentSelect by rememberUpdatedState(onSelect)
    return pointerInput(frame, items) { detectTapGestures { currentSelect(frame.itemAt(it, items)) } }
}

@Composable
private fun SelectedValue(
    item: PieItem,
    frame: PieFrame,
    modifier: Modifier = Modifier,
) {
    val radius = with(LocalDensity.current) { frame.inner.toDp() }
    val value = item.value.display.text
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.width(radius * HOLE_WIDTH)) {
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onSurface,
            style =
                rememberFittingStyle(
                    StableList(listOf(value)),
                    DpSize(width = radius * HOLE_WIDTH, height = radius * HOLE_HEIGHT),
                ),
            maxLines = 1,
        )
        LegendText(item.value.name, align = TextAlign.Center)
    }
}
